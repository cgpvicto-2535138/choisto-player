package com.choisto.player.ui.nowplaying

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.LikeCircleButton
import com.choisto.player.ui.common.formatDuration
import com.choisto.player.ui.theme.NocturneElevSurface as ElevSurface
import com.choisto.player.ui.theme.NocturneOnViolet as OnViolet
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextFaint as TextFaint
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneViolet as Violet
import com.choisto.player.ui.theme.NocturneVioletDeep as VioletDeep
import com.choisto.player.ui.theme.NocturneVioletMid as VioletMid
import kotlinx.coroutines.launch

/**
 * Now Playing, restyled to match the "Nocturne" system used everywhere else in the
 * app (Library, mini-player) instead of falling back to stock Material 3 light
 * defaults. Same screen-bg, violet gradient accents, and pill transport controls.
 */
@Composable
fun NowPlayingScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = LocalAppContainer.current
    val state by container.playerController.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // Ambient accent pulled from the current artwork — drives the background wash and
    // the aura behind the cover, so the whole screen takes on the mood of the track.
    val accent = rememberArtworkAccent(state.artworkUri, VioletDeep)

    var dragFraction by remember { mutableStateOf<Float?>(null) }

    var starred by remember { mutableStateOf(false) }
    var isAccurateRip by remember { mutableStateOf(false) }
    LaunchedEffect(state.mediaId) {
        val id = state.mediaId
        val song = if (id != null) container.libraryRepository.getSong(id).getOrNull() else null
        starred = song?.starred ?: false
        isAccurateRip = song?.isAccurateRip ?: false
    }

    Scaffold(modifier = modifier, containerColor = ScreenBg) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to accent.copy(alpha = 0.42f),
                        0.45f to ScreenBg,
                        1.0f to ScreenBg,
                    ),
                ),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                // ── Top bar ──
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Réduire", tint = TextPrimary)
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayingBars(isPlaying = state.isPlaying, color = Violet)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "LECTURE EN COURS",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                    LikeCircleButton(
                        liked = starred,
                        onToggle = {
                            val id = state.mediaId
                            if (id != null) {
                                val newStarred = !starred
                                starred = newStarred
                                scope.launch {
                                    if (newStarred) container.libraryRepository.starSong(id)
                                    else container.libraryRepository.unstarSong(id)
                                }
                            }
                        },
                        size = 36.dp,
                        backgroundAlpha = 0.1f,
                        unlikedTint = TextMuted,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    // Cover breathes to full size while playing and eases down when paused.
                    val breathe by animateFloatAsState(
                        targetValue = if (state.isPlaying) 1f else 0.86f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 120f),
                        label = "artBreathe",
                    )
                    val glowTransition = rememberInfiniteTransition(label = "artGlow")
                    val glowPulse by glowTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.08f,
                        animationSpec = infiniteRepeatable(
                            tween(2600, easing = FastOutSlowInEasing),
                            RepeatMode.Reverse,
                        ),
                        label = "glowPulse",
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Soft aura bleeding past the cover — brighter and breathing while playing.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = if (state.isPlaying) glowPulse * 1.12f else 1.04f
                                    scaleX = s
                                    scaleY = s
                                    alpha = if (state.isPlaying) 0.9f else 0.5f
                                }
                                .background(
                                    Brush.radialGradient(
                                        listOf(accent.copy(alpha = 0.55f), Color.Transparent),
                                    ),
                                ),
                        )
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(state.artworkUri)
                                .crossfade(320)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = breathe
                                    scaleY = breathe
                                }
                                .shadow(24.dp, RoundedCornerShape(22.dp), clip = false)
                                .clip(RoundedCornerShape(22.dp))
                                // Fond de secours : sans pochette, l'image est invisible et
                                // il ne resterait qu'une ombre orpheline au milieu de l'écran.
                                .background(ElevSurface),
                        )
                    }
                    Spacer(Modifier.height(30.dp))
                    Text(
                        state.title ?: "",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        state.artist ?: "",
                        color = TextMuted,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val qualityLabel = qualityLabel(state.audioCodec, state.audioBitrateKbps, state.audioSampleRateHz, state.audioChannels)
                    if (qualityLabel != null || isAccurateRip) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (qualityLabel != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(qualityLabel, color = TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (isAccurateRip) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(Violet.copy(alpha = 0.18f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text("AccurateRip", color = Violet, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(28.dp))

                    val duration = state.durationMs.coerceAtLeast(1L)
                    val liveFraction = (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
                    val fraction = dragFraction ?: liveFraction
                    SeekBar(
                        fraction = fraction,
                        dragging = dragFraction != null,
                        accent = accent,
                        onScrub = { dragFraction = it },
                        onScrubFinished = { f ->
                            container.playerController.seekTo((f * duration).toLong())
                            dragFraction = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            formatDuration((fraction * duration / 1000).toInt()),
                            color = TextFaint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            formatDuration((duration / 1000).toInt()),
                            color = TextFaint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Spacer(Modifier.height(24.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable(enabled = state.hasPrevious) { container.playerController.previous() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.SkipPrevious,
                                contentDescription = "Précédent",
                                tint = if (state.hasPrevious) TextMuted else TextFaint,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        val playInteraction = remember { MutableInteractionSource() }
                        val pressed by playInteraction.collectIsPressedAsState()
                        val playScale by animateFloatAsState(
                            targetValue = if (pressed) 0.88f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = 700f),
                            label = "playScale",
                        )
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .graphicsLayer {
                                    scaleX = playScale
                                    scaleY = playScale
                                }
                                .shadow(16.dp, CircleShape, clip = false)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Violet, VioletMid)))
                                .clickable(
                                    interactionSource = playInteraction,
                                    indication = null,
                                ) { container.playerController.togglePlayPause() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "Lecture/Pause",
                                tint = OnViolet,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable(enabled = state.hasNext) { container.playerController.next() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.SkipNext,
                                contentDescription = "Suivant",
                                tint = if (state.hasNext) TextMuted else TextFaint,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Formats the format ExoPlayer is actually decoding, e.g. "FLAC · 44.1 kHz · 954 kbps". */
private fun qualityLabel(codec: String?, bitrateKbps: Int?, sampleRateHz: Int?, channels: Int?): String? {
    if (codec == null && bitrateKbps == null && sampleRateHz == null) return null
    return buildList {
        codec?.let { add(it) }
        sampleRateHz?.let {
            val kHz = it / 1000.0
            add(if (kHz == kHz.toInt().toDouble()) "${kHz.toInt()} kHz" else "%.1f kHz".format(kHz))
        }
        channels?.let { add(if (it == 1) "mono" else if (it == 2) "stéréo" else "${it}ch") }
        bitrateKbps?.let { add("$it kbps") }
    }.joinToString(" · ").ifBlank { null }
}

/**
 * Custom scrubber replacing the stock Material slider: a thick rounded track with a
 * violet gradient fill, a white handle that swells while dragging, and a soft accent
 * glow behind it so the bar shares the artwork's mood colour. Supports both drag and
 * tap-to-seek; the final position is reported through [onScrubFinished].
 */
@Composable
private fun SeekBar(
    fraction: Float,
    dragging: Boolean,
    accent: Color,
    onScrub: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val thumbScale by animateFloatAsState(
        targetValue = if (dragging) 1.35f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 650f),
        label = "thumbScale",
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val thumbR = 8.dp.toPx()
                    val usable = (size.width - thumbR * 2).coerceAtLeast(1f)
                    val f = ((offset.x - thumbR) / usable).coerceIn(0f, 1f)
                    onScrub(f)
                    onScrubFinished(f)
                }
            }
            .pointerInput(Unit) {
                val thumbR = 8.dp.toPx()
                val usable = (size.width - thumbR * 2).coerceAtLeast(1f)
                fun toFraction(x: Float) = ((x - thumbR) / usable).coerceIn(0f, 1f)
                var latest = fraction
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        latest = toFraction(offset.x)
                        onScrub(latest)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        latest = toFraction(change.position.x)
                        onScrub(latest)
                    },
                    onDragEnd = { onScrubFinished(latest) },
                    onDragCancel = { onScrubFinished(latest) },
                )
            },
    ) {
        val trackH = 6.dp.toPx()
        val r = trackH / 2
        val thumbR = 8.dp.toPx()
        val cy = size.height / 2
        val usable = size.width - thumbR * 2
        val activeX = thumbR + usable * fraction.coerceIn(0f, 1f)

        drawRoundRect(
            color = Color.White.copy(alpha = 0.14f),
            topLeft = Offset(0f, cy - r),
            size = Size(size.width, trackH),
            cornerRadius = CornerRadius(r, r),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(VioletMid, Violet)),
            topLeft = Offset(0f, cy - r),
            size = Size(activeX, trackH),
            cornerRadius = CornerRadius(r, r),
        )
        // Reactive glow: picks up the artwork accent so the handle glows in the track's colour.
        drawCircle(color = accent.copy(alpha = 0.30f), radius = thumbR * 2.2f * thumbScale, center = Offset(activeX, cy))
        drawCircle(color = Color.White, radius = thumbR * thumbScale, center = Offset(activeX, cy))
    }
}

/**
 * Four little bars that jitter while audio plays and settle nearly flat when paused —
 * a cheap, legible "this is live" cue sitting next to the header.
 */
@Composable
private fun PlayingBars(isPlaying: Boolean, color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "equalizer")
    val bars = List(4) { index ->
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                // Staggered durations keep the four bars out of phase so it reads as motion.
                tween(durationMillis = 320 + index * 110, easing = FastOutSlowInEasing),
                RepeatMode.Reverse,
            ),
            label = "bar$index",
        )
    }
    Row(
        modifier = modifier.height(13.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { bar ->
            val fraction = if (isPlaying) bar.value else 0.32f
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}
