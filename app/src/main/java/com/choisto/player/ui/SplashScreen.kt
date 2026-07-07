package com.choisto.player.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.choisto.player.R
import com.choisto.player.ui.theme.Violet80
import kotlinx.coroutines.delay
import kotlin.math.sin

// Le splash Compose démarre EXACTEMENT comme le splash système — fond noir, monogramme centré —
// puis fait éclore un halo violet, les anneaux radar, l'égaliseur et le wordmark par-dessus. Le
// noir de départ doit rester aligné avec @color/splash_background (#000000) et le badge noir de
// ic_splash_icon (@color/ic_launcher_background = #000000) : ainsi le passage splash système →
// Compose est invisible, et le fond noir épouse le logo (lui-même dessiné sur noir).
private val SplashBackground = Color.Black

/**
 * Branded Compose splash shown over the app on cold start. It opens in the exact state of the
 * system splash — flat black background, centered logo — then blooms a soft violet glow, radar
 * rings, equalizer and wordmark on top so the static OS splash reads as the first beat of the
 * animation rather than a separate screen. Calls [onFinished] once the intro plays out.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    // Drives everything that did NOT exist on the system splash, so it all fades in together.
    val bloom = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    // 0 = monogramme pile au centre (état du splash système, handoff invisible) ;
    // 1 = monogramme remonté pour que le bloc logo+wordmark soit centré comme un tout.
    val settle = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        bloom.animateTo(1f, tween(700, easing = LinearEasing))
        wordmarkAlpha.animateTo(1f, tween(450))
    }

    // Le monogramme remonte doucement pendant que le wordmark apparaît, pour recentrer le bloc.
    LaunchedEffect(Unit) {
        delay(700)
        settle.animateTo(1f, tween(550))
    }

    // Total dwell, then hand off. Kept short so it never feels like dead time.
    LaunchedEffect(Unit) {
        delay(1900)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashBackground), // identical to the system splash colour (black)
    ) {
        // Monogramme centré sur l'écran — exactement la position de l'icône du splash système,
        // donc le handoff ne décale rien. Le wordmark se révèle juste en dessous (logo complet)
        // et l'égaliseur reste un indicateur de chargement discret en bas.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-40 * settle.value).dp),
            contentAlignment = Alignment.Center,
        ) {
            // Halo violet diffus qui éclot sur le noir, centré sur le logo. Reste sombre :
            // il met le monogramme en valeur sans "écran violet plein" qui jurerait.
            Box(
                modifier = Modifier
                    .size(360.dp)
                    .alpha(bloom.value)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF7A4DFF).copy(alpha = 0.30f),
                                Color(0xFF3A1E8A).copy(alpha = 0.12f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            RadarRings(alpha = bloom.value)
            // Logo présent dès la première frame (pas de fade/pop) pour épouser le badge système.
            LogoMark(mark = painterResource(R.drawable.ic_launcher_foreground))
        }

        // Wordmark stylisé qui se révèle juste sous le monogramme → forme le logo complet.
        Image(
            painter = painterResource(R.drawable.logo_wordmark),
            contentDescription = "Choisto Player",
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (104 - 40 * settle.value).dp)
                .width(208.dp)
                .alpha(wordmarkAlpha.value),
        )

        // Indicateur de chargement discret, ancré en bas.
        Equalizer(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 64.dp)
                .alpha(wordmarkAlpha.value)
                .height(34.dp),
        )
    }
}

/** Monogramme de la marque qui respire doucement. Posé directement sur le noir, sans badge :
 *  le monogramme est lui-même coloré et ressort sur le fond sombre. Taille calée pour matcher
 *  visuellement l'icône du splash système (≈ même diamètre apparent au handoff). */
@Composable
private fun LogoMark(mark: Painter) {
    val transition = rememberInfiniteTransition(label = "breathe")
    val breathe by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "breatheScale",
    )

    Image(
        painter = mark,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .scale(breathe)
            .size(162.dp),
    )
}

/** Three concentric rings that continuously expand and fade — a soft radar pulse behind the logo. */
@Composable
private fun RadarRings(alpha: Float) {
    val transition = rememberInfiniteTransition(label = "rings")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "ringProgress",
    )

    Canvas(modifier = Modifier.size(300.dp)) {
        val maxRadius = size.minDimension / 2f
        // Les anneaux démarrent AU-DELÀ du monogramme (rayon visuel ~55dp) : sinon ils naissent
        // sous le logo et ne dépassent que par l'ouverture du « C », donnant un faux décentrage.
        val baseRadius = maxRadius * 0.52f
        repeat(3) { i ->
            val phase = (progress + i / 3f) % 1f
            val radius = baseRadius + (maxRadius - baseRadius) * phase
            val ringAlpha = (1f - phase) * 0.35f * alpha
            drawCircle(
                color = Color.White.copy(alpha = ringAlpha),
                radius = radius,
                style = Stroke(width = 3f),
            )
        }
    }
}

/** Five rounded bars bouncing out of phase, like a music visualizer. */
@Composable
private fun Equalizer(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "eq")
    val phases = listOf(0f, 0.6f, 1.2f, 0.3f, 0.9f)
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "eqTime",
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        phases.forEach { phase ->
            val level = (sin(time + phase) + 1f) / 2f // 0..1
            val barHeight = 8.dp + (28.dp - 8.dp) * level
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .height(barHeight)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.verticalGradient(listOf(Violet80, Color.White))),
            )
        }
    }
}
