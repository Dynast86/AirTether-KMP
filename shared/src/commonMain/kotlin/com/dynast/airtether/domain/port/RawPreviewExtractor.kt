package com.dynast.airtether.domain.port

import com.dynast.airtether.model.ExifMetadata

data class ExtractedPreview(
    val previewJpegBytes: ByteArray?,
    val exif: ExifMetadata?,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ExtractedPreview) return false

        if (exif != other.exif) return false
        return previewJpegBytes.contentEquals(other.previewJpegBytes)
    }

    override fun hashCode(): Int {
        var result = previewJpegBytes?.contentHashCode() ?: 0
        result = 31 * result + exif.hashCode()
        return result
    }
}

/**
 * Extracts embedded full-size Preview JPEG bytes and EXIF metadata directly
 * from TIFF/ISOBMFF byte offsets in <50ms without full RAW Bayer demosaicing.
 */
fun interface RawPreviewExtractor {
    suspend fun extract(
        filePath: String,
        isRaw: Boolean,
    ): ExtractedPreview
}
