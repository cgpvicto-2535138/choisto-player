package com.choisto.player.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.choisto.player.AppContainer

/** Provides the app-wide [AppContainer] to composables (and, via them, to view-model factories). */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer not provided")
}
