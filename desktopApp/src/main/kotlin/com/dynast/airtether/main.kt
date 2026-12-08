package com.dynast.airtether

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.dynast.airtether.di.initAirTetherKoin

fun main() {
    initAirTetherKoin()

    // Compose Multiplatform 1.13.0: smoother window resizing on macOS (Metal) & Windows (DirectX)
    System.setProperty("skiko.rendering.macos.metalSynchronousLiveResize", "true")
    System.setProperty("skiko.rendering.windows.direct3DSynchronousLiveResize", "true")

    application {
        val windowState = rememberWindowState(width = 1280.dp, height = 820.dp)
        Window(
            onCloseRequest = ::exitApplication,
            state = windowState,
            title = "AirTether-KMP",
        ) {
            App()
        }
    }
}
