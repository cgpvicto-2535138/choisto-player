package com.choisto.player.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.theme.NocturneElevSurface as ElevSurface
import com.choisto.player.ui.theme.NocturneOnViolet as OnViolet
import com.choisto.player.ui.theme.NocturneTextFaint as TextFaint
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneViolet as Violet

/**
 * Nocturne-restyled replacements for the plain-Material versions of these
 * composables. They're used by Search, Downloads, and Playlists — none of which
 * currently pick up the crafted look Library built privately for itself. Same
 * function signatures as before, so call sites don't need to change.
 */

@Composable
fun AlbumArt(
    coverArtId: String?,
    modifier: Modifier = Modifier,
    sizePx: Int = 256,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    val urlBuilder = LocalAppContainer.current.urlBuilder
    val url = urlBuilder.coverArtUrl(coverArtId, sizePx)
    Box(modifier = modifier.clip(shape), contentAlignment = Alignment.Center) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().clip(shape).background(ElevSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = TextFaint)
            }
        }
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator(color = Violet)
    }
}

@Composable
fun ErrorBox(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Text(text = message, color = TextMuted, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            if (onRetry != null) {
                Spacer(Modifier.size(14.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(Violet)
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Text("Réessayer", color = OnViolet, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun EmptyBox(message: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = message, color = TextFaint, fontSize = 14.sp, modifier = Modifier.padding(24.dp))
    }
}

@Composable
fun SongRow(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    coverArtId: String? = null,
    durationSeconds: Int? = null,
    liked: Boolean = false,
    onToggleLike: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    // Le clip précède le clickable passé via `modifier` : le ripple épouse ainsi la
    // carte arrondie, comme les lignes de la Bibliothèque, au lieu d'un flash
    // rectangulaire bord à bord. Les retraits cumulés (8+8 / 2+6) reproduisent
    // l'ancien padding 16/8.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(modifier)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(
            coverArtId = coverArtId,
            modifier = Modifier.size(48.dp).shadow(6.dp, RoundedCornerShape(10.dp), clip = false).clip(RoundedCornerShape(10.dp)),
            sizePx = 128,
            shape = RoundedCornerShape(10.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = TextMuted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (durationSeconds != null && durationSeconds > 0) {
            Spacer(Modifier.width(8.dp))
            Text(text = formatDuration(durationSeconds), color = TextFaint, fontSize = 12.sp)
        }
        if (onToggleLike != null) {
            LikeHeartIcon(
                liked = liked,
                onToggle = onToggleLike,
                modifier = Modifier.size(48.dp),
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(4.dp))
            trailing()
        }
    }
}

/**
 * Pop-scale + color-crossfade animation shared by [LikeHeartIcon] and [LikeCircleButton],
 * modeled after Spotify's heart bounce. Keyed on the external [liked] value rather than
 * the tap itself so it also animates when another screen's like state feeds back in.
 * The first composition is skipped so a screen that opens with `liked = true` doesn't
 * play the pop on load.
 */
@Composable
private fun animatedLikeScale(liked: Boolean): Float {
    val scale = remember { Animatable(1f) }
    var isFirstComposition by remember { mutableStateOf(true) }
    LaunchedEffect(liked) {
        if (isFirstComposition) {
            isFirstComposition = false
            return@LaunchedEffect
        }
        scale.snapTo(if (liked) 0.7f else 0.85f)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 380f))
    }
    return scale.value
}

/** Bare animated heart — tap target, haptic buzz, and pop are self-contained. */
@Composable
fun LikeHeartIcon(
    liked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    unlikedTint: Color = TextFaint,
) {
    val haptics = LocalHapticFeedback.current
    val scale = animatedLikeScale(liked)
    val tint by animateColorAsState(if (liked) Violet else unlikedTint, label = "likeTint")
    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = "J'aime",
            tint = tint,
            modifier = Modifier.size(iconSize).graphicsLayer { scaleX = scale; scaleY = scale },
        )
    }
}

/** Same animated heart, wrapped in the frosted circle chrome used by immersive heroes. */
@Composable
fun LikeCircleButton(
    liked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 19.dp,
    backgroundAlpha: Float = 0.12f,
    unlikedTint: Color = TextPrimary,
    contentDescription: String = "J'aime",
) {
    val haptics = LocalHapticFeedback.current
    val scale = animatedLikeScale(liked)
    val tint by animateColorAsState(if (liked) Violet else unlikedTint, label = "likeTint")
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = backgroundAlpha))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize).graphicsLayer { scaleX = scale; scaleY = scale },
        )
    }
}

/** Convenience: a whole-row click target. */
fun Modifier.clickableRow(onClick: () -> Unit): Modifier = clickable(onClick = onClick)

/** Formats seconds as m:ss or h:mm:ss. */
fun formatDuration(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
