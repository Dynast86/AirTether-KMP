package com.dynast.airtether.ui.util

import androidx.compose.runtime.Composable

@Composable
actual fun KeepScreenOnEffect(enabled: Boolean) {
    // Desktop JVM 환경에서는 별도 화면 꺼짐 제어 불필요
}
