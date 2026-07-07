package com.choisto.player.ui.theme

import androidx.compose.ui.graphics.Color

// Brand palette — un violet/indigo cohérent décliné en tons clairs et foncés.
// On définit ici TOUS les rôles Material 3 (pas seulement primary/secondary/tertiary)
// pour que l'identité violette teinte aussi les fonds, cartes, barre de navigation,
// pilules et placeholders — et pas uniquement les accents.

// --- Accents ---
val Violet80 = Color(0xFFCFBCFF)
val VioletGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8E6)

val Violet40 = Color(0xFF6A4FB0)
val VioletGrey40 = Color(0xFF625B71)
val Pink40 = Color(0xFF7D5278)

// --- Conteneurs clairs ---
val VioletContainerLight = Color(0xFFE9DDFF)
val OnVioletContainerLight = Color(0xFF23005C)
val VioletGreyContainerLight = Color(0xFFE9DEF8)
val OnVioletGreyContainerLight = Color(0xFF1E192B)
val PinkContainerLight = Color(0xFFFFD7F3)
val OnPinkContainerLight = Color(0xFF31111D)

// --- Conteneurs foncés ---
val VioletContainerDark = Color(0xFF513A99)
val OnVioletContainerDark = Color(0xFFE9DDFF)
val VioletGreyContainerDark = Color(0xFF4A4458)
val OnVioletGreyContainerDark = Color(0xFFE9DEF8)
val PinkContainerDark = Color(0xFF633B5C)
val OnPinkContainerDark = Color(0xFFFFD7F3)

// --- Surfaces & fonds clairs (légèrement teintés violet) ---
val BackgroundLight = Color(0xFFFEF7FF)
val OnBackgroundLight = Color(0xFF1C1B1F)
val SurfaceVariantLight = Color(0xFFE7E0EB)
val OnSurfaceVariantLight = Color(0xFF49454E)
val OutlineLight = Color(0xFF7A757F)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF8F1FA)
val SurfaceContainerLight = Color(0xFFF2EBF5)
val SurfaceContainerHighLight = Color(0xFFECE5EF)
val SurfaceContainerHighestLight = Color(0xFFE6DFE9)

// --- Surfaces & fonds foncés (violet profond, pas un gris neutre) ---
val BackgroundDark = Color(0xFF141218)
val OnBackgroundDark = Color(0xFFE7E0E8)
val SurfaceVariantDark = Color(0xFF49454E)
val OnSurfaceVariantDark = Color(0xFFCAC4CF)
val OutlineDark = Color(0xFF948F99)
val SurfaceContainerLowestDark = Color(0xFF0E0D12)
val SurfaceContainerLowDark = Color(0xFF1C1A20)
val SurfaceContainerDark = Color(0xFF201E24)
val SurfaceContainerHighDark = Color(0xFF2B292F)
val SurfaceContainerHighestDark = Color(0xFF36343A)

// ─────────────────────────────────────────────────────────────────────────────
//  Tokens « Nocturne » — source unique pour les couleurs hors rôles Material 3
//  (voir CLAUDE.md). Les écrans Compose doivent importer ces constantes plutôt
//  que de redéclarer leurs propres `private val` avec les mêmes valeurs hex.
// ─────────────────────────────────────────────────────────────────────────────
val NocturneScreenBg = Color(0xFF0D0B12)
val NocturneElevSurface = Color(0xFF191621)
val NocturneTextPrimary = Color(0xFFECE7F2)
val NocturneTextMuted = Color(0xFF9B91A8)
val NocturneTextFaint = Color(0xFF7E7589)
val NocturneViolet = Color(0xFFCFBCFF)
val NocturneVioletMid = Color(0xFF8A6AD8)
val NocturneVioletDeep = Color(0xFF6A4FB0)
val NocturnePink = Color(0xFFEFB8E6)

/** Encre posée sur les remplissages violets (boutons Lecture, pilules actives). */
val NocturneOnViolet = Color(0xFF1C0D3F)

/** Rouge doux pour les messages d'erreur — assez désaturé pour rester dans l'ambiance Nocturne. */
val NocturneError = Color(0xFFFF8A9B)
