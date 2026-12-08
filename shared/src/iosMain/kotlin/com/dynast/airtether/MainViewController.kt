package com.dynast.airtether

import androidx.compose.ui.window.ComposeUIViewController
import com.dynast.airtether.di.initAirTetherKoin

fun MainViewController() = ComposeUIViewController {
    initAirTetherKoin()
    App()
}
