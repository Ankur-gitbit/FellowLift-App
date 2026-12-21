package com.ankursingh.postdocfunding.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.data.ThemeMode

data class AppColorPalette(
    val bgObsidian: Color,
    val bgElevated: Color,
    val bgCard: Color,
    val bgHeader: Color,
    val border: Color,
    val borderBright: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val cyan: Color,
    val cyanDim: Color,
    val emerald: Color,
    val emeraldDim: Color,
    val amber: Color,
    val amberDim: Color,
    val coral: Color,
    val coralDim: Color,
    val violet: Color,
    val violetDim: Color,
    val sky: Color,
    val skyDim: Color,
    val isDark: Boolean,
)

private val DarkPalette = AppColorPalette(
    bgObsidian = Color(0xFF0B0F17),
    bgElevated = Color(0xFF121826),
    bgCard = Color(0xFF161E2E),
    bgHeader = Color(0xFF1A2438),
    border = Color(0xFF233047),
    borderBright = Color(0xFF334462),
    textPrimary = Color(0xFFE6ECF5),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B),
    cyan = Color(0xFF22D3EE),
    cyanDim = Color(0xFF133344),
    emerald = Color(0xFF34D399),
    emeraldDim = Color(0xFF0F2F26),
    amber = Color(0xFFFBBF24),
    amberDim = Color(0xFF36280E),
    coral = Color(0xFFFB7185),
    coralDim = Color(0xFF3B1520),
    violet = Color(0xFFA78BFA),
    violetDim = Color(0xFF261D42),
    sky = Color(0xFF60A5FA),
    skyDim = Color(0xFF142847),
    isDark = true,
)

private val LightPalette = AppColorPalette(
    bgObsidian = Color(0xFFF4F7FB),
    bgElevated = Color(0xFFFFFFFF),
    bgCard = Color(0xFFEDF2F9),
    bgHeader = Color(0xFFE2E9F3),
    border = Color(0xFFCBD5E1),
    borderBright = Color(0xFF94A3B8),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF334155),
    textMuted = Color(0xFF64748B),
    cyan = Color(0xFF0284C7),
    cyanDim = Color(0xFFE0F2FE),
    emerald = Color(0xFF059669),
    emeraldDim = Color(0xFFD1FAE5),
    amber = Color(0xFFD97706),
    amberDim = Color(0xFFFEF3C7),
    coral = Color(0xFFE11D48),
    coralDim = Color(0xFFFFE4E6),
    violet = Color(0xFF7C3AED),
    violetDim = Color(0xFFEDE9FE),
    sky = Color(0xFF2563EB),
    skyDim = Color(0xFFDBEAFE),
    isDark = false,
)

val LocalAppPalette = compositionLocalOf { DarkPalette }

/** Backwards-compatible dynamic accessor that resolves to active Dark or Light palette! */
object ScientificColors {
    var active: AppColorPalette = DarkPalette

    val BgObsidian: Color get() = active.bgObsidian
    val BgElevated: Color get() = active.bgElevated
    val BgCard: Color get() = active.bgCard
    val BgHeader: Color get() = active.bgHeader
    val Border: Color get() = active.border
    val BorderBright: Color get() = active.borderBright
    val TextPrimary: Color get() = active.textPrimary
    val TextSecondary: Color get() = active.textSecondary
    val TextMuted: Color get() = active.textMuted
    val Cyan: Color get() = active.cyan
    val CyanDim: Color get() = active.cyanDim
    val Emerald: Color get() = active.emerald
    val EmeraldDim: Color get() = active.emeraldDim
    val Amber: Color get() = active.amber
    val AmberDim: Color get() = active.amberDim
    val Coral: Color get() = active.coral
    val CoralDim: Color get() = active.coralDim
    val Violet: Color get() = active.violet
    val VioletDim: Color get() = active.violetDim
    val Sky: Color get() = active.sky
    val SkyDim: Color get() = active.skyDim
}

@Composable
fun GlobalPostdocFundingTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    fontScale: Float = 1.0f,
    isRtl: Boolean = false,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDark) DarkPalette else LightPalette
    ScientificColors.active = palette

    val scheme = if (useDark) {
        darkColorScheme(
            primary = palette.cyan,
            onPrimary = Color(0xFF062029),
            primaryContainer = palette.cyanDim,
            secondary = palette.emerald,
            tertiary = palette.violet,
            background = palette.bgObsidian,
            onBackground = palette.textPrimary,
            surface = palette.bgElevated,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgCard,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.coral,
        )
    } else {
        lightColorScheme(
            primary = palette.cyan,
            onPrimary = Color.White,
            primaryContainer = palette.cyanDim,
            secondary = palette.emerald,
            tertiary = palette.violet,
            background = palette.bgObsidian,
            onBackground = palette.textPrimary,
            surface = palette.bgElevated,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgCard,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.coral,
        )
    }

    val typo = Typography(
        headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, color = palette.textPrimary),
        titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = palette.textPrimary),
        bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp, color = palette.textPrimary),
        bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 15.sp, color = palette.textSecondary),
        labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 13.sp),
    )

    val curDensity = LocalDensity.current
    val scaledDensity = Density(density = curDensity.density, fontScale = (curDensity.fontScale * fontScale).coerceIn(0.8f, 1.45f))
    val layoutDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalAppPalette provides palette,
        LocalDensity provides scaledDensity,
        LocalLayoutDirection provides layoutDir,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typo,
            content = content,
        )
    }
}
