package com.choisto.player.ui.nowplaying

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts a dominant "mood" color from the current artwork so Now Playing can wash
 * the whole background in the colour of the track that's playing — the single biggest
 * thing that makes the screen feel alive instead of a fixed violet panel.
 *
 * Robust by design: the artwork is re-fetched from the shared Coil loader (so it's
 * already cached), decoded as a *software* bitmap (`allowHardware(false)` — Palette
 * can't read hardware bitmaps), and the heavy [Palette] pass runs off the main thread.
 * Anything missing or failing simply keeps [fallback], and the change is cross-faded
 * so track switches glide instead of snapping.
 */
@Composable
fun rememberArtworkAccent(model: Any?, fallback: Color): Color {
    val context = LocalContext.current
    var target by remember { mutableStateOf(fallback) }

    LaunchedEffect(model) {
        target = fallback
        if (model == null) return@LaunchedEffect

        val swatch = runCatching {
            val request = ImageRequest.Builder(context)
                .data(model)
                .allowHardware(false)
                .build()
            val bitmap = (context.imageLoader.execute(request) as? SuccessResult)
                ?.image
                ?.toBitmap()
                ?: return@runCatching null

            withContext(Dispatchers.IO) {
                // resizeBitmapArea keeps the quantiser fast; ~128×128 is plenty for a mood colour.
                val palette = Palette.from(bitmap).resizeBitmapArea(128 * 128).generate()
                palette.vibrantSwatch
                    ?: palette.lightVibrantSwatch
                    ?: palette.mutedSwatch
                    ?: palette.dominantSwatch
            }
        }.getOrNull()

        if (swatch != null) target = Color(swatch.rgb)
    }

    val animated by animateColorAsState(target, tween(600), label = "artworkAccent")
    return animated
}
