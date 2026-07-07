package com.choisto.player.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.choisto.player.ui.common.AlbumArt
import com.choisto.player.ui.common.LikeCircleButton
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneVioletDeep as VioletDeep

/**
 * Shared immersive hero used by the Albums/Artists/Songs tabs. Extracted from three
 * near-identical private composables (HeroFeatured / HeroArtist / HeroSong) that had
 * drifted into copy-pasted magic numbers — this is now the single source of truth
 * for the "featured" block's layout, gradient, and typography.
 *
 * Each tab supplies only what actually differs: the cover art, title,
 * subtitle, and the two contextual action buttons (like/follow + optional shuffle).
 * `onShuffle` null means the tab has no meaningful shuffle target: the button is
 * hidden rather than rendered inert.
 */
@Composable
fun LibraryHero(
    coverArtId: String?,
    title: String,
    subtitle: String,
    liked: Boolean,
    likeDescription: String,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onShuffle: (() -> Unit)? = null,
    playLabel: String = "Lecture",
    playIcon: ImageVector = Icons.Filled.PlayArrow,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(392.dp)
            .clickable(onClick = onClick),
    ) {
        AlbumArt(
            coverArtId = coverArtId,
            modifier = Modifier.fillMaxSize(),
            sizePx = 900,
            shape = RoundedCornerShape(0.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.45f),
                        0.25f to Color.Transparent,
                        0.55f to Color.Transparent,
                        0.80f to VioletDeep.copy(alpha = 0.35f),
                        1.0f to ScreenBg,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 22.dp, end = 20.dp, top = 6.dp),
        ) {
            Text("CHOISTO", color = TextPrimary.copy(alpha = 0.66f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.4.sp)
            Text("Bibliothèque", color = TextPrimary, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, bottom = 18.dp),
        ) {
            Text(
                title,
                color = TextPrimary,
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.5).sp,
                lineHeight = 42.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(7.dp))
            Text(
                subtitle,
                color = TextPrimary.copy(alpha = 0.82f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayFab(onPlay, label = playLabel, icon = playIcon)
                Spacer(Modifier.width(12.dp))
                LikeCircleButton(
                    liked = liked,
                    onToggle = onToggleLike,
                    contentDescription = likeDescription,
                )
                if (onShuffle != null) {
                    Spacer(Modifier.width(12.dp))
                    CircleGhostButton(Icons.Filled.Shuffle, "Aléatoire", onClick = onShuffle)
                }
            }
        }
    }
}
