package com.dynast.airtether.raw

import com.dynast.airtether.domain.port.ExtractedPreview
import com.dynast.airtether.domain.port.RawPreviewExtractor
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray

/**
 * High-speed KMP [RawPreviewExtractor] that reads embedded full-size Preview JPEGs
 * and EXIF metadata directly from TIFF/ISOBMFF byte offsets without Bayer demosaicing.
 *
 * Uses header-first partial reads (256 KB) + targeted range seeks for 50MB+ RAW files
 * to avoid loading the entire sensor payload into memory.
 */
class FastRawPreviewExtractor : RawPreviewExtractor {

    override suspend fun extract(filePath: String, isRaw: Boolean): ExtractedPreview {
        val totalSize = fileByteSize(filePath)
        if (totalSize > 0L) {
            val partial = extractFromRandomAccess(
                totalSize = totalSize,
                isRaw = isRaw,
                readSlice = { offset, maxBytes -> readFileSlice(filePath, offset, maxBytes) },
            )
            if (partial != null) return partial
        }

        // Fallback for non-standard headers > 256KB
        val cleanPath = filePath.removePrefix("file://")
        if (cleanPath.startsWith("content://")) {
            if (totalSize in 1L..MAX_FALLBACK_FULL_READ_BYTES) {
                val bytes = readFileSlice(filePath, offset = 0L, maxBytes = totalSize.toInt())
                if (bytes != null) return extractFromBytes(bytes, isRaw = isRaw)
            }
            return ExtractedPreview(previewJpegBytes = null, exif = null)
        }

        val path = Path(cleanPath)
        if (!SystemFileSystem.exists(path)) {
            return ExtractedPreview(previewJpegBytes = null, exif = null)
        }
        val bytes = SystemFileSystem.source(path).buffered().use { it.readByteArray() }
        return extractFromBytes(bytes, isRaw = isRaw)
    }

    internal fun extractFromRandomAccess(
        totalSize: Long,
        isRaw: Boolean,
        readSlice: (offset: Long, maxBytes: Int) -> ByteArray?,
    ): ExtractedPreview? {
        if (totalSize <= 0L) return null
        val headerSlice = readSlice(0L, HEADER_SLICE_BYTES) ?: return null
        val headerReader = BinaryByteReader(headerSlice)

        if (!isRaw) {
            return extractFromJpeg(headerReader)
        }
        if (IsobmffCr3Parser.isIsobmff(headerReader)) {
            return extractCr3FromRandomAccess(totalSize, headerSlice, readSlice)
        }
        return extractTiffFromRandomAccess(totalSize, headerReader, readSlice)
    }

    private fun extractCr3FromRandomAccess(
        totalSize: Long,
        headerSlice: ByteArray,
        readSlice: (offset: Long, maxBytes: Int) -> ByteArray?,
    ): ExtractedPreview? {
        val cr3Result = IsobmffCr3Parser.parsePartial(
            totalLength = totalSize,
            readSlice = { offset, maxBytes ->
                if (offset >= 0L && offset + maxBytes <= headerSlice.size.toLong()) {
                    headerSlice.copyOfRange(offset.toInt(), (offset + maxBytes).toInt())
                } else {
                    readSlice(offset, maxBytes)
                }
            },
        )
        if (cr3Result.previewJpegBytes == null && cr3Result.exif == null) return null
        return ExtractedPreview(cr3Result.previewJpegBytes, cr3Result.exif)
    }

    private fun extractTiffFromRandomAccess(
        totalSize: Long,
        headerReader: BinaryByteReader,
        readSlice: (offset: Long, maxBytes: Int) -> ByteArray?,
    ): ExtractedPreview? {
        val located = TiffExifParser.parseWithLocation(
            reader = headerReader,
            extractPreview = true,
            totalFileLength = totalSize,
        )
        if (located.previewJpegBytes != null) {
            return ExtractedPreview(located.previewJpegBytes, located.exif)
        }
        val offset = located.previewOffset ?: return null
        val length = located.previewLength?.takeIf { it > 0 } ?: return null
        val rangeBytes = readSlice(offset, length) ?: return null
        return if (isJpegSoi(rangeBytes)) {
            ExtractedPreview(rangeBytes, located.exif)
        } else {
            null
        }
    }

    private fun isJpegSoi(bytes: ByteArray): Boolean {
        return bytes.size >= 2 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8
    }

    fun extractFromBytes(bytes: ByteArray, isRaw: Boolean): ExtractedPreview {
        val reader = BinaryByteReader(bytes)
        if (!isRaw) {
            return extractFromJpeg(reader)
        }
        val result = if (IsobmffCr3Parser.isIsobmff(reader)) {
            IsobmffCr3Parser.parse(reader)
        } else {
            TiffExifParser.parse(reader, extractPreview = true)
        }
        return ExtractedPreview(
            previewJpegBytes = result.previewJpegBytes,
            exif = result.exif,
        )
    }

    private fun extractFromJpeg(reader: BinaryByteReader): ExtractedPreview {
        reader.byteOrder = ByteOrder.BIG_ENDIAN
        if (!reader.startsWithJpegSoi(0)) {
            return ExtractedPreview(previewJpegBytes = null, exif = null)
        }

        var offset = 2
        while (reader.inBounds(offset, 4)) {
            val segmentLength = readJpegSegmentLength(reader, offset) ?: break
            if (reader.u8(offset + 1) == JPEG_MARKER_APP1) {
                parseApp1Exif(reader, offset, segmentLength)?.let { return it }
            }
            offset += 2 + segmentLength
        }

        return ExtractedPreview(previewJpegBytes = null, exif = null)
    }

    private fun readJpegSegmentLength(reader: BinaryByteReader, offset: Int): Int? {
        if (reader.u8(offset) != 0xFF) return null
        val marker = reader.u8(offset + 1)
        if (marker == JPEG_MARKER_SOS || marker == JPEG_MARKER_EOI) return null

        val segmentLength = reader.u16(offset + 2)
        if (segmentLength < 2 || !reader.inBounds(offset + 2, segmentLength)) return null
        return segmentLength
    }

    private fun parseApp1Exif(
        reader: BinaryByteReader,
        offset: Int,
        segmentLength: Int,
    ): ExtractedPreview? {
        if (segmentLength < 8) return null
        val isExifHeader = reader.ascii(offset + 4, 4) == "Exif" &&
            reader.u8(offset + 8) == 0 &&
            reader.u8(offset + 9) == 0
        if (!isExifHeader) return null

        val tiffReader = reader.subReader(offset + 10, segmentLength - 8) ?: return null
        val parsed = TiffExifParser.parse(tiffReader, extractPreview = false)
        return ExtractedPreview(previewJpegBytes = null, exif = parsed.exif)
    }

    companion object {
        private const val HEADER_SLICE_BYTES = 256 * 1024
        private const val MAX_FALLBACK_FULL_READ_BYTES = 64L * 1024L * 1024L
        private const val JPEG_MARKER_SOS = 0xDA
        private const val JPEG_MARKER_EOI = 0xD9
        private const val JPEG_MARKER_APP1 = 0xE1
    }
}
