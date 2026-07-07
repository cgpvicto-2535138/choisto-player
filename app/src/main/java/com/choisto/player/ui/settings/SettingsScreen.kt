package com.choisto.player.ui.settings

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.choisto.player.R
import com.choisto.player.data.settings.CacheSettingsStore
import com.choisto.player.data.settings.StreamQuality
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.clickableRow
import com.choisto.player.ui.theme.NocturneElevSurface as ElevSurface
import com.choisto.player.ui.theme.NocturnePink as Pink
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextFaint as TextFaint
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneViolet as Violet
import com.choisto.player.ui.theme.NocturneVioletMid as VioletMid
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Slider granularity: the thumb snaps to multiples of 50 Mo. */
private const val CACHE_STEP_MB = 50

@Composable
fun SettingsScreen() {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val creds = container.credentialStore.current()
    val currentQuality by container.qualitySettingsStore.quality.collectAsState()
    var qualityMenuOpen by remember { mutableStateOf(false) }
    var usedCacheBytes by remember { mutableStateOf<Long?>(null) }
    // Nom de version lu via PackageManager (pas de dépendance à BuildConfig).
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }

    LaunchedEffect(Unit) {
        usedCacheBytes = withContext(Dispatchers.IO) { container.streamCacheSizeBytes() }
    }

    Scaffold(
        containerColor = ScreenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                "Réglages",
                color = TextPrimary,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 18.dp),
            )

            SectionLabel("Compte")
            SettingsCard {
                InfoRow(icon = Icons.Filled.Dns, label = "Serveur", value = creds?.serverUrl ?: "—")
                CardDivider()
                InfoRow(icon = Icons.Filled.Person, label = "Utilisateur", value = creds?.username ?: "—")
            }

            Spacer(Modifier.height(24.dp))

            SectionLabel("Lecture")
            SettingsCard {
                Box {
                    SettingsRow(
                        icon = Icons.Filled.HighQuality,
                        title = "Qualité audio",
                        subtitle = currentQuality.label,
                        showChevron = true,
                        onClick = { qualityMenuOpen = true },
                    )
                    DropdownMenu(expanded = qualityMenuOpen, onDismissRequest = { qualityMenuOpen = false }) {
                        for (option in StreamQuality.entries) {
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                leadingIcon = {
                                    RadioButton(
                                        selected = option == currentQuality,
                                        onClick = null,
                                        colors = RadioButtonDefaults.colors(selectedColor = Violet),
                                    )
                                },
                                onClick = {
                                    qualityMenuOpen = false
                                    scope.launch { container.qualitySettingsStore.set(option) }
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            SectionLabel("Stockage")
            SettingsCard {
                CacheSizeBlock(
                    currentBytes = container.cacheSettingsStore.sizeBytes.collectAsState().value,
                    onCommit = { bytes -> scope.launch { container.cacheSettingsStore.set(bytes) } },
                )
                CardDivider()
                SettingsRow(
                    icon = Icons.Filled.CleaningServices,
                    title = "Vider le cache de streaming",
                    subtitle = buildString {
                        append(usedCacheBytes?.let { formatCacheSize(it) } ?: "…")
                        append(" utilisés · n'affecte pas les téléchargements")
                    },
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { container.clearStreamCache() }
                            usedCacheBytes = 0L
                            Toast.makeText(context, "Cache vidé", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }

            Spacer(Modifier.height(24.dp))

            SettingsCard {
                SettingsRow(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    title = "Se déconnecter",
                    subtitle = null,
                    accent = Pink,
                    onClick = {
                        scope.launch {
                            container.playerController.stop()
                            container.authRepository.logout()
                        }
                    },
                )
            }

            // « À propos » : le logo en anneau (image dédiée, non masquée — contrairement à
            // l'icône launcher) sert ici de signature de marque, avec le nom et la version.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_ring),
                    contentDescription = "Choisto Player",
                    modifier = Modifier.size(112.dp),
                )
                Text("Choisto Player", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                if (versionName.isNotEmpty()) {
                    Text("Version $versionName", color = TextFaint, fontSize = 12.sp)
                }
            }
        }
    }
}

/** Réglage continu de la taille du cache : pastille de valeur en direct + slider snappé
 * par pas de [CACHE_STEP_MB] Mo. La valeur n'est persistée qu'au relâchement du pouce. */
@Composable
private fun CacheSizeBlock(
    currentBytes: Long,
    onCommit: (Long) -> Unit,
) {
    val minMb = (CacheSettingsStore.MIN_BYTES / (1024 * 1024)).toFloat()
    val maxMb = (CacheSettingsStore.MAX_BYTES / (1024 * 1024)).toFloat()
    var sliderMb by remember { mutableStateOf((currentBytes / (1024 * 1024)).toFloat()) }

    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(Icons.Filled.Storage, Violet)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Taille du cache de streaming", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text("Audio écouté en ligne, hors téléchargements", color = TextMuted, fontSize = 12.sp)
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Violet.copy(alpha = 0.14f)),
            ) {
                Text(
                    formatCacheSize(sliderMb.toLong() * 1024 * 1024),
                    color = Violet,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Slider(
            value = sliderMb,
            onValueChange = { sliderMb = (it / CACHE_STEP_MB).roundToInt() * CACHE_STEP_MB.toFloat() },
            onValueChangeFinished = { onCommit(sliderMb.toLong() * 1024 * 1024) },
            valueRange = minMb..maxMb,
            colors = SliderDefaults.colors(
                thumbColor = Violet,
                activeTrackColor = VioletMid,
                inactiveTrackColor = Color.White.copy(alpha = 0.10f),
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(formatCacheSize(CacheSettingsStore.MIN_BYTES), color = TextFaint, fontSize = 11.sp)
            Text(formatCacheSize(CacheSettingsStore.MAX_BYTES), color = TextFaint, fontSize = 11.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text("Appliquée au prochain démarrage de l'app", color = TextFaint, fontSize = 11.sp)
    }
}

/** Titre de section : petites capitales violettes au-dessus de chaque carte. */
@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = Violet,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(start = 26.dp, bottom = 8.dp),
    )
}

/** Carte de fond « Nocturne » : coins arrondis, surface élevée, ombre douce.
 * Les enfants sont empilés verticalement ; séparer les lignes avec [CardDivider]. */
@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(ElevSurface),
    ) {
        content()
    }
}

/** Séparateur fin entre deux lignes d'une carte, aligné sur le texte (après la bulle d'icône). */
@Composable
private fun CardDivider() {
    HorizontalDivider(
        color = Color.White.copy(alpha = 0.06f),
        thickness = 1.dp,
        modifier = Modifier.padding(start = 70.dp),
    )
}

@Composable
private fun IconBubble(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
    }
}

/** Ligne d'information non cliquable (serveur, utilisateur). */
@Composable
private fun InfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        IconBubble(icon, Violet)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(label.uppercase(), color = TextFaint, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(2.dp))
            Text(value, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/** Formats a byte count as "128 Mo" / "1,5 Go" / "2 Go" (no decimal when the Go value is whole). */
private fun formatCacheSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    if (mb < 1024) return "%.0f Mo".format(mb)
    val gb = mb / 1024.0
    return if (gb % 1.0 == 0.0) "%.0f Go".format(gb) else "%.1f Go".format(gb)
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    accent: Color = Violet,
    showChevron: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickableRow(onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        IconBubble(icon, accent)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = TextMuted, fontSize = 12.sp)
            }
        }
        if (showChevron) {
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = TextFaint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
