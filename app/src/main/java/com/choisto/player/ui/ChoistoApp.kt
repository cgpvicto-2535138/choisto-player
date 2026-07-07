package com.choisto.player.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.choisto.player.ui.login.LoginScreen

/**
 * Root of the UI. Shows the login form until credentials exist, then the main app. The switch is
 * driven purely by the credentials flow, so login/logout need no explicit navigation.
 *
 * A branded splash plays over the top on cold start and cross-fades away once its intro finishes.
 */
@Composable
fun ChoistoApp() {
    val container = LocalAppContainer.current
    val credentials by container.authRepository.credentials.collectAsStateWithLifecycle()
    val loggedIn = credentials != null

    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(loggedIn) {
        if (loggedIn) container.playerController.connect()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Real content composes underneath immediately, so the splash hides loading, not dead time.
        if (loggedIn) {
            MainScaffold()
        } else {
            LoginScreen()
        }

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(animationSpec = tween(500)),
        ) {
            SplashScreen(onFinished = { showSplash = false })
        }
    }
}
