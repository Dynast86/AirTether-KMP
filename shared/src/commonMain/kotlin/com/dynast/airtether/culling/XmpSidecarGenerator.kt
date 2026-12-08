package com.dynast.airtether.culling

import com.dynast.airtether.model.ColorLabel
import com.dynast.airtether.model.CullingFlag
import com.dynast.airtether.model.ExifMetadata
import com.dynast.airtether.model.TetherMediaItem

/**
 * Generates Adobe Lightroom / Capture One compatible XMP sidecar XML (`*.xmp`)
 * containing star ratings (`xmp:Rating`), color labels (`xmp:Label`), pick/reject
 * flags (`xmpDM:good`), and basic EXIF metadata.
 */
object XmpSidecarGenerator {

    fun generate(item: TetherMediaItem): String {
        val rating = item.rating.coerceIn(0, 5)
        val fileName = escapeXml(item.fileName)
        val labelName = item.colorLabel.takeIf { it != ColorLabel.NONE }?.xmpName.orEmpty()
        val xmpDmGood = when (item.flag) {
            CullingFlag.PICK -> "true"
            CullingFlag.REJECT -> "false"
            CullingFlag.UNFLAGGED -> null
        }

        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<x:xmpmeta xmlns:x="adobe:ns:meta/" x:xmptk="AirTether-KMP">""")
        sb.appendLine(""" <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">""")
        sb.appendLine("""  <rdf:Description rdf:about="$fileName"""")
        sb.appendLine("""    xmlns:xmp="http://ns.adobe.com/xap/1.0/"""")
        if (xmpDmGood != null) {
            sb.appendLine("""    xmlns:xmpDM="http://ns.adobe.com/xmp/1.0/DynamicMedia/"""")
        }
        sb.appendLine("""    xmlns:tiff="http://ns.adobe.com/tiff/1.0/"""")
        sb.appendLine("""    xmlns:exif="http://ns.adobe.com/exif/1.0/"""")
        sb.appendLine("""    xmp:CreatorTool="AirTether-KMP"""")
        sb.appendLine("""    xmp:Rating="$rating"""")
        if (labelName.isNotEmpty()) {
            sb.appendLine("""    xmp:Label="${escapeXml(labelName)}"""")
        }
        if (xmpDmGood != null) {
            sb.appendLine("""    xmpDM:good="$xmpDmGood"""")
        }
        appendExifMetadata(sb, item.exifMetadata)
        sb.appendLine(""" </rdf:RDF>""")
        sb.appendLine("""</x:xmpmeta>""")
        return sb.toString()
    }

    private fun appendExifMetadata(sb: StringBuilder, exif: ExifMetadata?) {
        if (exif == null) {
            sb.appendLine("""  />""")
            return
        }

        val cameraModel = escapeXml(exif.cameraModel)
        val shutter = escapeXml(exif.shutterSpeed)
        val aperture = escapeXml(exif.aperture.removePrefix("f/"))
        val focal = escapeXml(exif.focalLength.removeSuffix("mm"))

        sb.appendLine("""    tiff:Model="$cameraModel"""")
        if (shutter.isNotEmpty()) sb.appendLine("""    exif:ExposureTime="$shutter"""")
        if (aperture.isNotEmpty()) sb.appendLine("""    exif:FNumber="$aperture"""")
        if (focal.isNotEmpty()) sb.appendLine("""    exif:FocalLength="$focal"""")

        if (exif.iso > 0) {
            sb.appendLine(""">""")
            sb.appendLine("""   <exif:ISOSpeedRatings>""")
            sb.appendLine("""    <rdf:Seq>""")
            sb.appendLine("""     <rdf:li>${exif.iso}</rdf:li>""")
            sb.appendLine("""    </rdf:Seq>""")
            sb.appendLine("""   </exif:ISOSpeedRatings>""")
            sb.appendLine("""  </rdf:Description>""")
        } else {
            sb.appendLine("""  />""")
        }
    }

    fun resolveSidecarFileName(originalFileName: String): String {
        val base = originalFileName.substringBeforeLast('.', originalFileName)
        return "$base.xmp"
    }

    private fun escapeXml(input: String): String {
        return buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> append(ch)
                }
            }
        }
    }
}
