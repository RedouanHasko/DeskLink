package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Raw Dark palette (Obsidian Slate & Electric Cyan)
val CyanPrimary = Color(0xFF00E5FF)
val CyanPrimaryDark = Color(0xFF007C91)
val CyanContainer = Color(0xFF00323B)
val OnCyanContainer = Color(0xFF9BF6FF)

val SlateBackground = Color(0xFF080C14)
val SlateSurface = Color(0xFF101724)
val SlateSurfaceVariant = Color(0xFF182235)
val SlateCard = Color(0xFF141D2E)
val SlateBorder = Color(0xFF23324A)

val TechGreen = Color(0xFF00E676)
val TechGreenContainer = Color(0xFF00341A)
val TechAmber = Color(0xFFFFB300)
val TechRed = Color(0xFFFF4D6D)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextTertiary = Color(0xFF64748B)

// Raw Light palette (Crisp Porcelain & Deep Cyan)
val LightBackground = Color(0xFFF4F7FB)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE6EDF5)
val LightCard = Color(0xFFFFFFFF)
val LightBorder = Color(0xFFCFD9E6)
val LightCyanContainer = Color(0xFFCFF4FB)
val LightOnCyanContainer = Color(0xFF003640)
val LightGreen = Color(0xFF00874B)
val LightGreenContainer = Color(0xFFD1FAE5)
val LightAmber = Color(0xFFB45309)
val LightRed = Color(0xFFDC2626)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)
val LightTextTertiary = Color(0xFF64748B)

@Immutable
data class DeskLinkColors(
    val isDark: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val card: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val green: Color,
    val greenContainer: Color,
    val amber: Color,
    val red: Color,
    val dotRelaxed: Color,
    val codeBackground: Color,
    val codeText: Color
)

val DarkDeskLinkColors = DeskLinkColors(
    isDark = true,
    primary = CyanPrimary,
    onPrimary = SlateBackground,
    primaryContainer = CyanContainer,
    onPrimaryContainer = OnCyanContainer,
    background = SlateBackground,
    surface = SlateSurface,
    surfaceVariant = SlateSurfaceVariant,
    card = SlateCard,
    border = SlateBorder,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textTertiary = TextTertiary,
    green = TechGreen,
    greenContainer = TechGreenContainer,
    amber = TechAmber,
    red = TechRed,
    dotRelaxed = Color(0xFF1E2D4A),
    codeBackground = Color(0xFF05080E),
    codeText = Color(0xFFA5B4FC)
)

val LightDeskLinkColors = DeskLinkColors(
    isDark = false,
    primary = CyanPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = LightCyanContainer,
    onPrimaryContainer = LightOnCyanContainer,
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = LightSurfaceVariant,
    card = LightCard,
    border = LightBorder,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    green = LightGreen,
    greenContainer = LightGreenContainer,
    amber = LightAmber,
    red = LightRed,
    dotRelaxed = Color(0xFF94A3B8),
    codeBackground = Color(0xFF0F172A),
    codeText = Color(0xFFE2E8F0)
)
