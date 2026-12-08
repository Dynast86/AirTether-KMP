package com.dynast.airtether.raw

import com.dynast.airtether.model.ExifMetadata
import kotlin.math.roundToInt

internal data class TiffParseResult(
    val exif: ExifMetadata?,
    val previewJpegBytes: ByteArray?,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TiffParseResult) return false
        return exif == other.exif && previewJpegBytes.contentEquals(other.previewJpegBytes)
    }

    override fun hashCode(): Int {
        var result = exif.hashCode()
        result = 31 * result + (previewJpegBytes?.contentHashCode() ?: 0)
        return result
    }
}

internal data class TiffLocatedResult(
    val exif: ExifMetadata?,
    val previewOffset: Long?,
    val previewLength: Int?,
    val previewJpegBytes: ByteArray?,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TiffLocatedResult) return false
        return exif == other.exif &&
            previewOffset == other.previewOffset &&
            previewLength == other.previewLength &&
            previewJpegBytes.contentEquals(other.previewJpegBytes)
    }

    override fun hashCode(): Int {
        var result = exif.hashCode()
        result = 31 * result + previewOffset.hashCode()
        result = 31 * result + (previewLength ?: 0)
        result = 31 * result + (previewJpegBytes?.contentHashCode() ?: 0)
        return result
    }
}

/**
 * Parses standard TIFF / EXIF IFD trees (NEF, ARW, CR2, DNG, ORF, RW2, and JPEG APP1 EXIF)
 * to extract [ExifMetadata] and the largest embedded Preview JPEG without Bayer demosaicing.
 */
internal object TiffExifParser {

    private const val TAG_IMAGE_MODEL = 0x0110
    private const val TAG_STRIP_OFFSETS = 0x0111
    private const val TAG_STRIP_BYTE_COUNTS = 0x0117
    private const val TAG_SUB_IFDS = 0x014A
    private const val TAG_JPEG_INTERCHANGE_FORMAT = 0x0201
    private const val TAG_JPEG_INTERCHANGE_FORMAT_LENGTH = 0x0202
    private const val TAG_EXPOSURE_TIME = 0x829A
    private const val TAG_F_NUMBER = 0x829D
    private const val TAG_EXIF_IFD_POINTER = 0x8769
    private const val TAG_ISO_SPEED_RATINGS = 0x8827
    private const val TAG_ISO_SPEED = 0x8833
    private const val TAG_FOCAL_LENGTH = 0x920A

    private const val TYPE_BYTE = 1
    private const val TYPE_ASCII = 2
    private const val TYPE_SHORT = 3
    private const val TYPE_LONG = 4
    private const val TYPE_RATIONAL = 5

    private data class JpegCandidate(val offset: Int, val length: Int)

    private class IfdScanState {
        val visited = HashSet<Int>()
        val queue = ArrayDeque<Int>()
        val candidates = mutableListOf<JpegCandidate>()
        var cameraModel: String? = null
        var shutterSpeed: String? = null
        var aperture: String? = null
        var iso: Int? = null
        var focalLength: String? = null

        fun enqueueIfPositive(offset: Int) {
            if (offset > 0) queue.add(offset)
        }

        fun toExifMetadata(): ExifMetadata? {
            val hasAnyExif = shutterSpeed != null || aperture != null || iso != null ||
                focalLength != null || !cameraModel.isNullOrBlank()
            if (!hasAnyExif) return null

            return ExifMetadata(
                shutterSpeed = shutterSpeed ?: "--",
                aperture = aperture ?: "--",
                iso = iso ?: 0,
                focalLength = focalLength ?: "--",
                cameraModel = cameraModel?.takeIf { it.isNotBlank() } ?: "Unknown Camera",
            )
        }
    }

    private class IfdPreviewOffsets {
        var jpegOffset: Int? = null
        var jpegLength: Int? = null
        var stripOffset: Int? = null
        var stripLength: Int? = null

        fun tryApplyTag(
            tag: Int,
            reader: BinaryByteReader,
            type: Int,
            count: Int,
            valueOffsetField: Int,
        ): Boolean {
            when (tag) {
                TAG_JPEG_INTERCHANGE_FORMAT -> jpegOffset = readScalarInt(reader, type, valueOffsetField)
                TAG_JPEG_INTERCHANGE_FORMAT_LENGTH -> jpegLength = readScalarInt(reader, type, valueOffsetField)
                TAG_STRIP_OFFSETS -> if (count == 1) stripOffset = readScalarInt(reader, type, valueOffsetField)
                TAG_STRIP_BYTE_COUNTS -> if (count == 1) stripLength = readScalarInt(reader, type, valueOffsetField)
                else -> return false
            }
            return true
        }

        fun collectValidCandidates(
            reader: BinaryByteReader,
            totalFileLength: Long,
            candidates: MutableList<JpegCandidate>,
        ) {
            addCandidateIfValid(jpegOffset, jpegLength, reader, totalFileLength, candidates)
            addCandidateIfValid(stripOffset, stripLength, reader, totalFileLength, candidates)
        }

        private fun addCandidateIfValid(
            offset: Int?,
            length: Int?,
            reader: BinaryByteReader,
            totalFileLength: Long,
            candidates: MutableList<JpegCandidate>,
        ) {
            if (offset == null || length == null || length <= 0) return
            if (offset.toLong() + length.toLong() > totalFileLength) return
            if (reader.inBounds(offset, 2) && !reader.startsWithJpegSoi(offset)) return
            candidates += JpegCandidate(offset, length)
        }
    }

    fun parse(reader: BinaryByteReader, extractPreview: Boolean = true): TiffParseResult {
        val located = parseWithLocation(reader, extractPreview, reader.length.toLong())
        return TiffParseResult(exif = located.exif, previewJpegBytes = located.previewJpegBytes)
    }

    fun parseWithLocation(
        reader: BinaryByteReader,
        extractPreview: Boolean = true,
        totalFileLength: Long = reader.length.toLong(),
    ): TiffLocatedResult {
        val ifd0Offset = readIfd0Offset(reader) ?: return TiffLocatedResult(null, null, null, null)
        val state = IfdScanState()
        state.enqueueIfPositive(ifd0Offset)

        while (state.queue.isNotEmpty()) {
            val ifdOffset = state.queue.removeFirst()
            scanSingleIfd(reader, ifdOffset, state, extractPreview, totalFileLength)
        }

        return buildLocatedResult(reader, state, extractPreview)
    }

    private fun readIfd0Offset(reader: BinaryByteReader): Int? {
        if (reader.length < 8) return null
        val order = resolveByteOrder(reader) ?: return null
        reader.byteOrder = order
        if (reader.u16(2) != 42) return null
        return reader.u32(4).toInt()
    }

    private fun resolveByteOrder(reader: BinaryByteReader): ByteOrder? {
        val b0 = reader.u8(0)
        if (b0 != reader.u8(1)) return null
        return when (b0) {
            0x49 -> ByteOrder.LITTLE_ENDIAN // "II"
            0x4D -> ByteOrder.BIG_ENDIAN    // "MM"
            else -> null
        }
    }

    private fun scanSingleIfd(
        reader: BinaryByteReader,
        ifdOffset: Int,
        state: IfdScanState,
        extractPreview: Boolean,
        totalFileLength: Long,
    ) {
        if (ifdOffset <= 0 || !state.visited.add(ifdOffset) || !reader.inBounds(ifdOffset, 2)) return

        val entryCount = reader.u16(ifdOffset)
        val entriesStart = ifdOffset + 2
        if (!reader.inBounds(entriesStart, entryCount * 12)) return

        val previewOffsets = IfdPreviewOffsets()
        for (i in 0 until entryCount) {
            processIfdEntry(reader, entriesStart + i * 12, state, previewOffsets)
        }

        if (extractPreview) {
            previewOffsets.collectValidCandidates(reader, totalFileLength, state.candidates)
        }

        val nextIfdPos = entriesStart + entryCount * 12
        if (reader.inBounds(nextIfdPos, 4)) {
            state.enqueueIfPositive(reader.u32(nextIfdPos).toInt())
        }
    }

    private fun processIfdEntry(
        reader: BinaryByteReader,
        entryOffset: Int,
        state: IfdScanState,
        previewOffsets: IfdPreviewOffsets,
    ) {
        val tag = reader.u16(entryOffset)
        val type = reader.u16(entryOffset + 2)
        val count = reader.u32(entryOffset + 4).toInt()
        val valueOffsetField = entryOffset + 8

        if (previewOffsets.tryApplyTag(tag, reader, type, count, valueOffsetField)) return
        applyMetadataOrPointerTag(tag, reader, type, count, valueOffsetField, state)
    }

    private fun applyMetadataOrPointerTag(
        tag: Int,
        reader: BinaryByteReader,
        type: Int,
        count: Int,
        valueOffsetField: Int,
        state: IfdScanState,
    ) {
        when (tag) {
            TAG_IMAGE_MODEL -> {
                state.cameraModel = state.cameraModel ?: readAsciiTag(reader, type, count, valueOffsetField)
            }
            TAG_EXIF_IFD_POINTER -> {
                state.enqueueIfPositive(readScalarInt(reader, type, valueOffsetField))
            }
            TAG_SUB_IFDS -> {
                readLongArray(reader, type, count, valueOffsetField).forEach(state::enqueueIfPositive)
            }
            TAG_EXPOSURE_TIME -> {
                state.shutterSpeed = state.shutterSpeed ?: formatExposure(readRational(reader, type, valueOffsetField))
            }
            TAG_F_NUMBER -> {
                state.aperture = state.aperture ?: formatAperture(readRational(reader, type, valueOffsetField))
            }
            TAG_ISO_SPEED_RATINGS, TAG_ISO_SPEED -> {
                state.iso = state.iso ?: readScalarInt(reader, type, valueOffsetField).takeIf { it > 0 }
            }
            TAG_FOCAL_LENGTH -> {
                state.focalLength = state.focalLength ?: formatFocalLength(readRational(reader, type, valueOffsetField))
            }
        }
    }

    private fun buildLocatedResult(
        reader: BinaryByteReader,
        state: IfdScanState,
        extractPreview: Boolean,
    ): TiffLocatedResult {
        val bestCandidate = if (extractPreview) state.candidates.maxByOrNull { it.length } else null
        val bestPreview = bestCandidate?.takeIf { reader.inBounds(it.offset, it.length) }
            ?.let { reader.slice(it.offset, it.length) }

        return TiffLocatedResult(
            exif = state.toExifMetadata(),
            previewOffset = bestCandidate?.offset?.toLong(),
            previewLength = bestCandidate?.length,
            previewJpegBytes = bestPreview,
        )
    }

    private fun readScalarInt(reader: BinaryByteReader, type: Int, valueFieldOffset: Int): Int {
        return when (type) {
            TYPE_BYTE -> reader.u8(valueFieldOffset)
            TYPE_SHORT -> reader.u16(valueFieldOffset)
            TYPE_LONG -> reader.u32(valueFieldOffset).toInt()
            else -> reader.u32(valueFieldOffset).toInt()
        }
    }

    private fun readLongArray(reader: BinaryByteReader, type: Int, count: Int, valueFieldOffset: Int): List<Int> {
        if (count <= 0) return emptyList()
        if (count == 1) return listOf(readScalarInt(reader, type, valueFieldOffset))
        val ptr = reader.u32(valueFieldOffset).toInt()
        if (!reader.inBounds(ptr, count * 4)) return emptyList()
        return List(count) { idx -> reader.u32(ptr + idx * 4).toInt() }
    }

    private fun readAsciiTag(reader: BinaryByteReader, type: Int, count: Int, valueFieldOffset: Int): String? {
        if (type != TYPE_ASCII || count <= 0) return null
        val text = if (count <= 4) {
            reader.ascii(valueFieldOffset, count)
        } else {
            val ptr = reader.u32(valueFieldOffset).toInt()
            reader.ascii(ptr, count)
        }
        return text.ifBlank { null }
    }

    private fun readRational(reader: BinaryByteReader, type: Int, valueFieldOffset: Int): Pair<Long, Long>? {
        if (type != TYPE_RATIONAL) return null
        val ptr = reader.u32(valueFieldOffset).toInt()
        if (!reader.inBounds(ptr, 8)) return null
        val num = reader.u32(ptr)
        val den = reader.u32(ptr + 4)
        if (den == 0L) return null
        return num to den
    }

    private fun formatExposure(rational: Pair<Long, Long>?): String? {
        val [num, den] = rational ?: return null
        if (num == 0L) return null
        return if (num < den) {
            val recip = (den.toDouble() / num.toDouble()).roundToInt().coerceAtLeast(1)
            "1/${recip}s"
        } else {
            val sec = ((num.toDouble() / den.toDouble()) * 10.0).roundToInt() / 10.0
            "${sec}s"
        }
    }

    private fun formatAperture(rational: Pair<Long, Long>?): String? {
        val [num, den] = rational ?: return null
        val f = ((num.toDouble() / den.toDouble()) * 10.0).roundToInt() / 10.0
        return if (f > 0.0) "f/$f" else null
    }

    private fun formatFocalLength(rational: Pair<Long, Long>?): String? {
        val [num, den] = rational ?: return null
        val mm = (num.toDouble() / den.toDouble()).roundToInt()
        return if (mm > 0) "${mm}mm" else null
    }
}
