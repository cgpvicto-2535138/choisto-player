package com.choisto.player.ui.nowplaying

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.choisto.player.ui.LocalAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Drives Now Playing as a single 0f (hidden below the dock) .. 1f (covers the whole
 * screen) fraction, so a finger drag on the mini-player can move it continuously —
 * like Spotify — instead of only jumping open/closed through a nav transition.
 */
class PlayerSheetState(private val scope: CoroutineScope) {
    val fraction = Animatable(0f)

    /** Set by [PlayerSheet] from its measured height ; used to turn drag pixels into a fraction. */
    var containerHeightPx = 1f

    fun expand() = animateTo(1f)
    fun collapse() = animateTo(0f)

    private fun animateTo(target: Float) {
        scope.launch { fraction.animateTo(target, tween(320)) }
    }

    /** [deltaPx] is the raw pointer delta from detectVerticalDragGestures — positive means the finger moved down. */
    fun onDrag(deltaPx: Float) {
        scope.launch {
            fraction.snapTo((fraction.value - deltaPx / containerHeightPx).coerceIn(0f, 1f))
        }
    }

    /** No fling velocity is tracked — the drag just snaps to whichever side it ended up closer to. */
    fun onDragEnd() {
        animateTo(if (fraction.value > 0.5f) 1f else 0f)
    }
}

@Composable
fun rememberPlayerSheetState(): PlayerSheetState {
    val scope = rememberCoroutineScope()
    return remember { PlayerSheetState(scope) }
}

/**
 * Full-screen overlay hosting Now Playing above the bottom dock. Always laid out at
 * full screen size so its height is known from the first drag frame, but translated
 * fully out of view (and out of hit-testing) below the screen while collapsed.
 */
@Composable
fun PlayerSheet(state: PlayerSheetState, modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val playerState by container.playerController.state.collectAsStateWithLifecycle()
    if (!playerState.hasCurrent) return

    BackHandler(enabled = state.fraction.value > 0f) { state.collapse() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
        state.containerHeightPx = heightPx

        NowPlayingScreen(
            onBack = { state.collapse() },
            modifier = Modifier
                .fillMaxSize()
                // Lu à chaque frame de dessin plutôt qu'en recomposition : le doigt peut
                // faire glisser l'écran sans relancer toute la hiérarchie de composables.
                .graphicsLayer { translationY = (1f - state.fraction.value) * heightPx }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            state.onDrag(dragAmount)
                        },
                        onDragEnd = { state.onDragEnd() },
                    )
                },
        )
    }
}
