package com.choisto.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.choisto.player.ui.ChoistoApp
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.theme.ChoistoTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ChoistoApplication).container

        setContent {
            ChoistoTheme {
                CompositionLocalProvider(LocalAppContainer provides container) {
                    ChoistoApp()
                }
            }
        }
    }
}
