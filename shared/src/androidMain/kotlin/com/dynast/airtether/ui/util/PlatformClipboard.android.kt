package com.dynast.airtether.ui.util

import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry

actual fun createPlainTextClipEntry(text: String): ClipEntry =
    ClipEntry(ClipData.newPlainText("AirTether", text))
