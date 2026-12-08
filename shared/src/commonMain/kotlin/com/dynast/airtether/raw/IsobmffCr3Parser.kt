package com.dynast.airtether.raw

import com.dynast.airtether.model.ExifMetadata

/**
 * Parses Canon CR3 ISOBMFF box hierarchies to locate embedded preview JPEG streams
 * (`PRVW` / `THMB` boxes) and EXIF metadata (`CMT1` / `CMT2` TIFF blocks).
 */
internal object IsobmffCr3Parser {

    private val CONTAINER_BOXES = setOf("moov", "trak", "mdia", "minf", "stbl", "udta", "meta")
    private val EXIF_BOXES = setOf("CMT1", "CMT2", "CMT3", "CMT4")
    private val PREVIEW_BOXES = setOf("PRVW", "THMB")

    private const val MAX_EXIF_BOX_BYTES = 2 * 1024 * 1024
    private const val MAX_PREVIEW_BOX_BYTES = 16 * 1024 * 1024
    private const val MAX_WALK_DEPTH = 8
    private const val DEFAULT_EXIF_VALUE = "--"
    private const val DEFAULT_CAMERA_MODEL = "Unknown Camera"

    private data class BoxHeader(
        val type: String,
        val payloadOffset: Long,
        val payloadLength: Long,
        val boxEnd: Long,
    )

    private data class PreviewCandidate(
        val payloadOffset: Long,
        val payloadLength: Int,
    )

    fun isIsobmff(reader: BinaryByteReader): Boolean {
        return reader.length >= 12 && reader.ascii(4, 4) == "ftyp"
    }

    fun parse(reader: BinaryByteReader): TiffParseResult {
        reader.byteOrder = ByteOrder.BIG_ENDIAN
        val previews = mutableListOf<ByteArray>()
        val exifParts = mutableListOf<ExifMetadata>()

        walkBoxes(reader, 0, reader.length, previews, exifParts)

        val mergedExif = mergeExif(exifParts)
        val bestPreview = previews.maxByOrNull { it.size }
        return TiffParseResult(exif = mergedExif, previewJpegBytes = bestPreview)
    }

    private fun walkBoxes(
        reader: BinaryByteReader,
        start: Int,
        end: Int,
        previews: MutableList<ByteArray>,
        exifParts: MutableList<ExifMetadata>,
    ) {
        var cursor = start
        while (cursor + 8 <= end) {
            val box = readBoxHeader(reader, cursor, end) ?: break
            handleBox(reader, box, previews, exifParts)
            cursor = box.boxEnd.toInt()
        }
    }

    private fun readBoxHeader(reader: BinaryByteReader, cursor: Int, end: Int): BoxHeader? {
        val rawSize = reader.u32(cursor)
        val boxType = reader.ascii(cursor + 4, 4)
        val headerSize = if (rawSize == 1L) 16 else 8
        if (rawSize == 1L && cursor + 16 > end) return null

        val boxSize = when (rawSize) {
            0L -> (end - cursor).toLong()
            1L -> reader.u64(cursor + 8)
            else -> rawSize
        }
        if (boxSize < headerSize || cursor + boxSize > end) return null

        val payloadOffset = (cursor + headerSize).toLong()
        return BoxHeader(
            type = boxType,
            payloadOffset = payloadOffset,
            payloadLength = boxSize - headerSize,
            boxEnd = cursor + boxSize,
        )
    }

    private fun handleBox(
        reader: BinaryByteReader,
        box: BoxHeader,
        previews: MutableList<ByteArray>,
        exifParts: MutableList<ExifMetadata>,
    ) {
        val payloadOffset = box.payloadOffset.toInt()
        val payloadLength = box.payloadLength.toInt()
        when (box.type) {
            in EXIF_BOXES -> {
                reader.subReader(payloadOffset, payloadLength)?.let { sub ->
                    TiffExifParser.parse(sub, extractPreview = false).exif?.let(exifParts::add)
                }
            }
            in PREVIEW_BOXES -> {
                extractJpegFromBox(reader, payloadOffset, payloadLength)?.let(previews::add)
            }
            else -> resolveChildStart(box)?.let { childStart ->
                walkBoxes(reader, childStart.toInt(), box.boxEnd.toInt(), previews, exifParts)
            }
        }
    }

    fun parsePartial(
        totalLength: Long,
        readSlice: (offset: Long, maxBytes: Int) -> ByteArray?,
    ): TiffParseResult {
        if (totalLength < 12L) return TiffParseResult(exif = null, previewJpegBytes = null)
        val previewCandidates = mutableListOf<PreviewCandidate>()
        val exifParts = mutableListOf<ExifMetadata>()

        walkBoxesPartial(
            start = 0L,
            end = totalLength,
            depth = 0,
            readSlice = readSlice,
            previewCandidates = previewCandidates,
            exifParts = exifParts,
        )

        val mergedExif = mergeExif(exifParts)
        val bestCandidate = previewCandidates.maxByOrNull { it.payloadLength }
        val bestPreview = bestCandidate?.let { candidate ->
            val payload = readSlice(candidate.payloadOffset, candidate.payloadLength) ?: return@let null
            val reader = BinaryByteReader(payload).apply { byteOrder = ByteOrder.BIG_ENDIAN }
            extractJpegFromBox(reader, 0, payload.size)
        }

        return TiffParseResult(exif = mergedExif, previewJpegBytes = bestPreview)
    }

    private fun walkBoxesPartial(
        start: Long,
        end: Long,
        depth: Int,
        readSlice: (offset: Long, maxBytes: Int) -> ByteArray?,
        previewCandidates: MutableList<PreviewCandidate>,
        exifParts: MutableList<ExifMetadata>,
    ) {
        if (depth > MAX_WALK_DEPTH) return
        var cursor = start
        while (cursor + 8L <= end) {
            val box = readPartialBoxHeader(cursor, end, readSlice) ?: break
            handlePartialBox(box, depth, readSlice, previewCandidates, exifParts)
            cursor = box.boxEnd
        }
    }

    private fun readPartialBoxHeader(
        cursor: Long,
        end: Long,
        readSlice: (offset: Long, maxBytes: Int) -> ByteArray?,
    ): BoxHeader? {
        val headerLenToRead = minOf(16L, end - cursor).toInt()
        val headerBytes = readSlice(cursor, headerLenToRead) ?: return null
        if (headerBytes.size < 8) return null

        val headerReader = BinaryByteReader(headerBytes).apply { byteOrder = ByteOrder.BIG_ENDIAN }
        val rawSize = headerReader.u32(0)
        val boxType = headerReader.ascii(4, 4)
        val headerSize = if (rawSize == 1L) 16L else 8L
        if (rawSize == 1L && headerBytes.size < 16) return null

        val boxSize = when (rawSize) {
            0L -> end - cursor
            1L -> headerReader.u64(8)
            else -> rawSize
        }
        if (boxSize < headerSize || cursor + boxSize > end) return null

        val payloadOffset = cursor + headerSize
        return BoxHeader(
            type = boxType,
            payloadOffset = payloadOffset,
            payloadLength = boxSize - headerSize,
            boxEnd = cursor + boxSize,
        )
    }

    private fun handlePartialBox(
        box: BoxHeader,
        depth: Int,
        readSlice: (offset: Long, maxBytes: Int) -> ByteArray?,
        previewCandidates: MutableList<PreviewCandidate>,
        exifParts: MutableList<ExifMetadata>,
    ) {
        when (box.type) {
            in EXIF_BOXES -> parsePartialExifBox(box, readSlice)?.let(exifParts::add)
            in PREVIEW_BOXES -> {
                if (box.payloadLength in 4L..MAX_PREVIEW_BOX_BYTES.toLong()) {
                    previewCandidates += PreviewCandidate(
                        payloadOffset = box.payloadOffset,
                        payloadLength = box.payloadLength.toInt(),
                    )
                }
            }
            else -> resolveChildStart(box)?.let { childStart ->
                walkBoxesPartial(
                    start = childStart,
                    end = box.boxEnd,
                    depth = depth + 1,
                    readSlice = readSlice,
                    previewCandidates = previewCandidates,
                    exifParts = exifParts,
                )
            }
        }
    }

    private fun parsePartialExifBox(
        box: BoxHeader,
        readSlice: (offset: Long, maxBytes: Int) -> ByteArray?,
    ): ExifMetadata? {
        if (box.payloadLength !in 8L..MAX_EXIF_BOX_BYTES.toLong()) return null
        val slice = readSlice(box.payloadOffset, box.payloadLength.toInt()) ?: return null
        return TiffExifParser.parse(BinaryByteReader(slice), extractPreview = false).exif
    }

    private fun resolveChildStart(box: BoxHeader): Long? = when (box.type) {
        "uuid" -> (box.payloadOffset + 16L).takeIf { box.payloadLength > 16L }
        in CONTAINER_BOXES -> {
            val childStart = if (box.type == "meta") box.payloadOffset + 4L else box.payloadOffset
            childStart.takeIf { it < box.boxEnd }
        }
        else -> null
    }

    private fun extractJpegFromBox(
        reader: BinaryByteReader,
        payloadOffset: Int,
        payloadLength: Int,
    ): ByteArray? {
        val searchLimit = minOf(payloadLength, 64)
        for (rel in 0 until searchLimit - 1) {
            val abs = payloadOffset + rel
            if (reader.startsWithJpegSoi(abs)) {
                val remaining = payloadLength - rel
                return reader.slice(abs, remaining)
            }
        }
        return null
    }

    private fun mergeExif(parts: List<ExifMetadata>): ExifMetadata? {
        if (parts.isEmpty()) return null
        return ExifMetadata(
            shutterSpeed = parts.firstMeaningful(DEFAULT_EXIF_VALUE) { it.shutterSpeed },
            aperture = parts.firstMeaningful(DEFAULT_EXIF_VALUE) { it.aperture },
            iso = parts.firstOrNull { it.iso > 0 }?.iso ?: 0,
            focalLength = parts.firstMeaningful(DEFAULT_EXIF_VALUE) { it.focalLength },
            cameraModel = parts.firstMeaningful(DEFAULT_CAMERA_MODEL) { it.cameraModel },
        )
    }

    private inline fun List<ExifMetadata>.firstMeaningful(
        default: String,
        selector: (ExifMetadata) -> String,
    ): String = firstOrNull { selector(it) != default }?.let(selector) ?: default
}

