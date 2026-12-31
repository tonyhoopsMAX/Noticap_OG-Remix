package com.noticap_re.nipkilabs.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.noticap_re.nipkilabs.util.AppLanguage
import com.noticap_re.nipkilabs.util.LocalAppLanguage
import com.noticap_re.nipkilabs.util.LocalAppStrings
import com.noticap_re.nipkilabs.util.stringsForLanguage

val LocalSemanticColors = staticCompositionLocalOf {
    buildSemanticColors(isDark = true, theme = DesignTheme.TACTILE_SYNTH)
}

val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalIsAmoledTheme = staticCompositionLocalOf { false }
val LocalDesignTheme = staticCompositionLocalOf { DesignTheme.TACTILE_SYNTH }
val LocalThemeVisualSpec = staticCompositionLocalOf {
    buildVisualSpec(DesignTheme.TACTILE_SYNTH, isDark = true)
}

private fun buildVisualSpec(theme: DesignTheme, isDark: Boolean): ThemeVisualSpec = when (theme) {
    DesignTheme.TACTILE_SYNTH -> ThemeVisualSpec(
        theme = theme,
        cardRadius = 14.dp,
        compactRadius = 10.dp,
        buttonRadius = 10.dp,
        navCornerRadius = 18.dp,
        borderWidth = 1.dp,
        hasHardBottomLip = false,
        uppercaseEyebrows = true,
        usesTranslucentCards = false,
        meterStyle = ThemeMeterStyle.LED_SEGMENTS,
        backdropStyle = ThemeBackdropStyle.DOT_GRID,
        ledAccent = if (isDark) Color(0xFF34F5B8) else Color(0xFF059669),
    )
    DesignTheme.FROSTED_SANCTUARY -> ThemeVisualSpec(
        theme = theme,
        cardRadius = 24.dp,
        compactRadius = 16.dp,
        buttonRadius = 18.dp,
        navCornerRadius = 30.dp,
        borderWidth = 0.8.dp,
        hasHardBottomLip = false,
        uppercaseEyebrows = false,
        usesTranslucentCards = true,
        meterStyle = ThemeMeterStyle.LIQUID_SMOOTH,
        backdropStyle = ThemeBackdropStyle.AURORA_MIST,
        ledAccent = if (isDark) Color(0xFF5CE1FF) else Color(0xFF0284C7),
    )
    DesignTheme.COZY_PIXEL -> ThemeVisualSpec(
        theme = theme,
        cardRadius = 18.dp,
        compactRadius = 12.dp,
        buttonRadius = 14.dp,
        navCornerRadius = 22.dp,
        borderWidth = 1.5.dp,
        hasHardBottomLip = true,
        uppercaseEyebrows = false,
        usesTranslucentCards = false,
        meterStyle = ThemeMeterStyle.PIXEL_BLOCKS,
        backdropStyle = ThemeBackdropStyle.PAPER_GRAIN,
        ledAccent = if (isDark) Color(0xFF7EE081) else Color(0xFF357A46),
    )
    DesignTheme.NEO_EDITORIAL -> ThemeVisualSpec(
        theme = theme,
        cardRadius = 8.dp,
        compactRadius = 6.dp,
        buttonRadius = 6.dp,
        navCornerRadius = 10.dp,
        borderWidth = 1.dp,
        hasHardBottomLip = false,
        uppercaseEyebrows = true,
        usesTranslucentCards = false,
        meterStyle = ThemeMeterStyle.RAZOR_LINEAR,
        backdropStyle = ThemeBackdropStyle.EDITORIAL_FLAT,
        ledAccent = if (isDark) Color(0xFF4F8CFF) else Color(0xFF1D4ED8),
    )
    DesignTheme.OBSIDIAN_AMBER -> ThemeVisualSpec(
        theme = theme,
        cardRadius = 22.dp,
        compactRadius = 14.dp,
        buttonRadius = 16.dp,
        navCornerRadius = 26.dp,
        borderWidth = 1.dp,
        hasHardBottomLip = false,
        uppercaseEyebrows = false,
        usesTranslucentCards = true,
        meterStyle = ThemeMeterStyle.HALO_ARC,
        backdropStyle = ThemeBackdropStyle.CANDLE_GLOW,
        ledAccent = if (isDark) Color(0xFFF59E0B) else Color(0xFFB45309),
    )
    DesignTheme.CLASSIC_OG -> ThemeVisualSpec(
        theme = theme,
        cardRadius = 20.dp,
        compactRadius = 14.dp,
        buttonRadius = 14.dp,
        navCornerRadius = 32.dp,
        borderWidth = 1.dp,
        hasHardBottomLip = false,
        uppercaseEyebrows = false,
        usesTranslucentCards = false,
        meterStyle = ThemeMeterStyle.WAVY_CLASSIC,
        backdropStyle = ThemeBackdropStyle.CLEAN_SLATE,
        ledAccent = if (isDark) Color(0xFF5CC8FF) else Color(0xFF026AA7),
    )
}

private fun buildShapes(spec: ThemeVisualSpec): Shapes = Shapes(
    extraSmall = RoundedCornerShape((spec.compactRadius * 0.7f).coerceAtLeast(4.dp)),
    small = RoundedCornerShape(spec.compactRadius),
    medium = RoundedCornerShape(spec.cardRadius),
    large = RoundedCornerShape(spec.cardRadius + 4.dp),
    extraLarge = RoundedCornerShape(spec.navCornerRadius),
)

private fun buildColorScheme(
    isDark: Boolean,
    isAmoled: Boolean,
    theme: DesignTheme,
): ColorScheme {
    val bgOverride: Color
    val lowOverride: Color
    val surfOverride: Color
    val highOverride: Color
    val highestOverride: Color
    val outlineOverride: Color
    val outlineVarOverride: Color

    if (!isDark) {
        return when (theme) {
            DesignTheme.TACTILE_SYNTH -> lightColorScheme(
                primary = Color(0xFF058C60),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFCFFAEA),
                onPrimaryContainer = Color(0xFF023322),
                secondary = Color(0xFFD94E14),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFFFE5D9),
                onSecondaryContainer = Color(0xFF451400),
                tertiary = Color(0xFF2B303A),
                onTertiary = Color(0xFFF8F6F1),
                tertiaryContainer = Color(0xFFE3DFD6),
                onTertiaryContainer = Color(0xFF1A1D22),
                background = Color(0xFFEFECE6),
                onBackground = Color(0xFF181A1F),
                surface = Color(0xFFEFECE6),
                onSurface = Color(0xFF181A1F),
                surfaceVariant = Color(0xFFE2DDD3),
                onSurfaceVariant = Color(0xFF565A63),
                surfaceContainerLowest = Color(0xFFFCFBF8),
                surfaceContainerLow = Color(0xFFF8F6F1),
                surfaceContainer = Color(0xFFEAE6DE),
                surfaceContainerHigh = Color(0xFFE0DBD1),
                surfaceContainerHighest = Color(0xFFD4CEC2),
                outline = Color(0xFF8C867B),
                outlineVariant = Color(0xFFD0C9BD),
                error = Color(0xFFD93025),
                onError = Color.White,
                errorContainer = Color(0xFFFCE4E2),
                onErrorContainer = Color(0xFF4A0A06),
            )
            DesignTheme.FROSTED_SANCTUARY -> lightColorScheme(
                primary = Color(0xFF0284C7),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD8F1FF),
                onPrimaryContainer = Color(0xFF002741),
                secondary = Color(0xFF6D28D9),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFEDE9FE),
                onSecondaryContainer = Color(0xFF2D1066),
                tertiary = Color(0xFF0D9488),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFCCFBF1),
                onTertiaryContainer = Color(0xFF042F2E),
                background = Color(0xFFF0F5FC),
                onBackground = Color(0xFF101B2E),
                surface = Color(0xFFF0F5FC),
                onSurface = Color(0xFF101B2E),
                surfaceVariant = Color(0xFFE1EAF6),
                onSurfaceVariant = Color(0xFF4E607A),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFBFDFE),
                surfaceContainer = Color(0xFFEBF2FA),
                surfaceContainerHigh = Color(0xFFDEE9F6),
                surfaceContainerHighest = Color(0xFFD0DFEF),
                outline = Color(0xFF7B93B2),
                outlineVariant = Color(0xFFCBD8EA),
                error = Color(0xFFE11D48),
                onError = Color.White,
                errorContainer = Color(0xFFFFE4E6),
                onErrorContainer = Color(0xFF4C0519),
            )
            DesignTheme.COZY_PIXEL -> lightColorScheme(
                primary = Color(0xFF357A46),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD7F0DC),
                onPrimaryContainer = Color(0xFF0D3016),
                secondary = Color(0xFFC2710C),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFFFECC9),
                onSecondaryContainer = Color(0xFF442600),
                tertiary = Color(0xFF7C5A3D),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFF2E2D1),
                onTertiaryContainer = Color(0xFF332010),
                background = Color(0xFFFBF5E9),
                onBackground = Color(0xFF282018),
                surface = Color(0xFFFBF5E9),
                onSurface = Color(0xFF282018),
                surfaceVariant = Color(0xFFEFE4D0),
                onSurfaceVariant = Color(0xFF6A5B4B),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFFFDF7),
                surfaceContainer = Color(0xFFF4ECDC),
                surfaceContainerHigh = Color(0xFFEADFC9),
                surfaceContainerHighest = Color(0xFFDECFAF),
                outline = Color(0xFF99846B),
                outlineVariant = Color(0xFFDCCB9F),
                error = Color(0xFFCC3C2E),
                onError = Color.White,
                errorContainer = Color(0xFFFCE4DF),
                onErrorContainer = Color(0xFF4A110B),
            )
            DesignTheme.NEO_EDITORIAL -> lightColorScheme(
                primary = Color(0xFF1D4ED8),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFDBE7FF),
                onPrimaryContainer = Color(0xFF071D63),
                secondary = Color(0xFFDC2626),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFFEE2E2),
                onSecondaryContainer = Color(0xFF450A0A),
                tertiary = Color(0xFF111111),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFE5E5E0),
                onTertiaryContainer = Color(0xFF111111),
                background = Color(0xFFFAF9F6),
                onBackground = Color(0xFF111111),
                surface = Color(0xFFFAF9F6),
                onSurface = Color(0xFF111111),
                surfaceVariant = Color(0xFFECEBE6),
                onSurfaceVariant = Color(0xFF525252),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFFFFFF),
                surfaceContainer = Color(0xFFF2F1EC),
                surfaceContainerHigh = Color(0xFFE8E7E1),
                surfaceContainerHighest = Color(0xFFDBD9D2),
                outline = Color(0xFF737370),
                outlineVariant = Color(0xFFD4D2CB),
                error = Color(0xFFDC2626),
                onError = Color.White,
                errorContainer = Color(0xFFFEE2E2),
                onErrorContainer = Color(0xFF450A0A),
            )
            DesignTheme.OBSIDIAN_AMBER -> lightColorScheme(
                primary = Color(0xFFB45309),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFFFEBD0),
                onPrimaryContainer = Color(0xFF421C00),
                secondary = Color(0xFFC2410C),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFFFE6D5),
                onSecondaryContainer = Color(0xFF431407),
                tertiary = Color(0xFF6B5344),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFF1E4D8),
                onTertiaryContainer = Color(0xFF2B1F17),
                background = Color(0xFFF5F0E8),
                onBackground = Color(0xFF1E1915),
                surface = Color(0xFFF5F0E8),
                onSurface = Color(0xFF1E1915),
                surfaceVariant = Color(0xFFE8DFD3),
                onSurfaceVariant = Color(0xFF63564A),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFFFCF7),
                surfaceContainer = Color(0xFFEFE8DD),
                surfaceContainerHigh = Color(0xFFE4DBD0),
                surfaceContainerHighest = Color(0xFFD6CBBB),
                outline = Color(0xFF8E7F6E),
                outlineVariant = Color(0xFFD4C7B7),
                error = Color(0xFFDC2626),
                onError = Color.White,
                errorContainer = Color(0xFFFEE2E2),
                onErrorContainer = Color(0xFF450A0A),
            )
            DesignTheme.CLASSIC_OG -> lightColorScheme(
                primary = Color(0xFF026AA7),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD6EEFF),
                onPrimaryContainer = Color(0xFF00243E),
                secondary = Color(0xFF0F766E),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFCCFBF1),
                onSecondaryContainer = Color(0xFF042F2E),
                tertiary = Color(0xFF4F46E5),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFE0E7FF),
                onTertiaryContainer = Color(0xFF1E1B4B),
                background = Color(0xFFF6F8FC),
                onBackground = Color(0xFF0F172A),
                surface = Color(0xFFF6F8FC),
                onSurface = Color(0xFF0F172A),
                surfaceVariant = Color(0xFFE2E8F0),
                onSurfaceVariant = Color(0xFF475569),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFFFFFF),
                surfaceContainer = Color(0xFFEEF2F8),
                surfaceContainerHigh = Color(0xFFE4EBF5),
                surfaceContainerHighest = Color(0xFFD9E2EF),
                outline = Color(0xFF7B8BA5),
                outlineVariant = Color(0xFFCFD8E6),
                error = Color(0xFFDC2626),
                onError = Color.White,
                errorContainer = Color(0xFFFEE2E2),
                onErrorContainer = Color(0xFF450A0A),
            )
        }
    }

    // Dark & AMOLED tuned per DesignTheme
    when (theme) {
        DesignTheme.TACTILE_SYNTH -> {
            bgOverride = if (isAmoled) Color(0xFF000000) else Color(0xFF17181B)
            lowOverride = if (isAmoled) Color(0xFF0D0E10) else Color(0xFF212328)
            surfOverride = if (isAmoled) Color(0xFF141619) else Color(0xFF272A30)
            highOverride = if (isAmoled) Color(0xFF1C1F24) else Color(0xFF2F333B)
            highestOverride = if (isAmoled) Color(0xFF252930) else Color(0xFF393E47)
            outlineOverride = if (isAmoled) Color(0xFF434852) else Color(0xFF4A505C)
            outlineVarOverride = if (isAmoled) Color(0xFF23262C) else Color(0xFF32363F)
            return darkColorScheme(
                primary = Color(0xFF34F5B8),
                onPrimary = Color(0xFF042B1E),
                primaryContainer = Color(0xFF0D3D2D),
                onPrimaryContainer = Color(0xFFC0FCE8),
                secondary = Color(0xFFFF6B2C),
                onSecondary = Color(0xFF3A1200),
                secondaryContainer = Color(0xFF4B1E0A),
                onSecondaryContainer = Color(0xFFFFDFD1),
                tertiary = Color(0xFFEFECE6),
                onTertiary = Color(0xFF181A1F),
                tertiaryContainer = Color(0xFF2F333B),
                onTertiaryContainer = Color(0xFFEFECE6),
                background = bgOverride,
                onBackground = Color(0xFFF2F0EC),
                surface = bgOverride,
                onSurface = Color(0xFFF2F0EC),
                surfaceVariant = highOverride,
                onSurfaceVariant = Color(0xFFA2A7B2),
                surfaceContainerLowest = if (isAmoled) Color(0xFF000000) else Color(0xFF111215),
                surfaceContainerLow = lowOverride,
                surfaceContainer = surfOverride,
                surfaceContainerHigh = highOverride,
                surfaceContainerHighest = highestOverride,
                outline = outlineOverride,
                outlineVariant = outlineVarOverride,
                error = Color(0xFFFF6B6B),
                onError = Color(0xFF450A0A),
                errorContainer = Color(0xFF4A1619),
                onErrorContainer = Color(0xFFFFD9DC),
            )
        }
        DesignTheme.FROSTED_SANCTUARY -> {
            bgOverride = if (isAmoled) Color(0xFF000000) else Color(0xFF0B1120)
            lowOverride = if (isAmoled) Color(0xFF090D16) else Color(0xFF141D31)
            surfOverride = if (isAmoled) Color(0xFF101623) else Color(0xFF1A253D)
            highOverride = if (isAmoled) Color(0xFF182132) else Color(0xFF23314E)
            highestOverride = if (isAmoled) Color(0xFF212D44) else Color(0xFF2D3F61)
            outlineOverride = if (isAmoled) Color(0xFF394A68) else Color(0xFF43587E)
            outlineVarOverride = if (isAmoled) Color(0xFF1F2B40) else Color(0xFF283857)
            return darkColorScheme(
                primary = Color(0xFF5CE1FF),
                onPrimary = Color(0xFF002736),
                primaryContainer = Color(0xFF0A3C54),
                onPrimaryContainer = Color(0xFFD2F5FF),
                secondary = Color(0xFFB4A0FF),
                onSecondary = Color(0xFF241261),
                secondaryContainer = Color(0xFF322369),
                onSecondaryContainer = Color(0xFFECE5FF),
                tertiary = Color(0xFF2DD4BF),
                onTertiary = Color(0xFF00322B),
                tertiaryContainer = Color(0xFF0B3F38),
                onTertiaryContainer = Color(0xFFBBFCF2),
                background = bgOverride,
                onBackground = Color(0xFFEEF4FC),
                surface = bgOverride,
                onSurface = Color(0xFFEEF4FC),
                surfaceVariant = highOverride,
                onSurfaceVariant = Color(0xFFA0B3D1),
                surfaceContainerLowest = if (isAmoled) Color(0xFF000000) else Color(0xFF070C17),
                surfaceContainerLow = lowOverride,
                surfaceContainer = surfOverride,
                surfaceContainerHigh = highOverride,
                surfaceContainerHighest = highestOverride,
                outline = outlineOverride,
                outlineVariant = outlineVarOverride,
                error = Color(0xFFFB7185),
                onError = Color(0xFF4C0519),
                errorContainer = Color(0xFF4C1524),
                onErrorContainer = Color(0xFFFFDCE2),
            )
        }
        DesignTheme.COZY_PIXEL -> {
            bgOverride = if (isAmoled) Color(0xFF000000) else Color(0xFF181411)
            lowOverride = if (isAmoled) Color(0xFF0F0C0A) else Color(0xFF241E19)
            surfOverride = if (isAmoled) Color(0xFF17120F) else Color(0xFF2D251F)
            highOverride = if (isAmoled) Color(0xFF211A15) else Color(0xFF382E26)
            highestOverride = if (isAmoled) Color(0xFF2C231C) else Color(0xFF45392F)
            outlineOverride = if (isAmoled) Color(0xFF534538) else Color(0xFF615041)
            outlineVarOverride = if (isAmoled) Color(0xFF2E251E) else Color(0xFF3E332A)
            return darkColorScheme(
                primary = Color(0xFF7EE081),
                onPrimary = Color(0xFF0B3010),
                primaryContainer = Color(0xFF1B4520),
                onPrimaryContainer = Color(0xFFD2F9D3),
                secondary = Color(0xFFFCD34D),
                onSecondary = Color(0xFF3D2A00),
                secondaryContainer = Color(0xFF4E3709),
                onSecondaryContainer = Color(0xFFFFEFC2),
                tertiary = Color(0xFFE0B48C),
                onTertiary = Color(0xFF35200D),
                tertiaryContainer = Color(0xFF46301D),
                onTertiaryContainer = Color(0xFFFBE6D4),
                background = bgOverride,
                onBackground = Color(0xFFF5ECE0),
                surface = bgOverride,
                onSurface = Color(0xFFF5ECE0),
                surfaceVariant = highOverride,
                onSurfaceVariant = Color(0xFFBBA997),
                surfaceContainerLowest = if (isAmoled) Color(0xFF000000) else Color(0xFF120E0C),
                surfaceContainerLow = lowOverride,
                surfaceContainer = surfOverride,
                surfaceContainerHigh = highOverride,
                surfaceContainerHighest = highestOverride,
                outline = outlineOverride,
                outlineVariant = outlineVarOverride,
                error = Color(0xFFF27C6D),
                onError = Color(0xFF4A110B),
                errorContainer = Color(0xFF4C1C16),
                onErrorContainer = Color(0xFFFFDAD4),
            )
        }
        DesignTheme.NEO_EDITORIAL -> {
            bgOverride = if (isAmoled) Color(0xFF000000) else Color(0xFF0D0E11)
            lowOverride = if (isAmoled) Color(0xFF0A0A0C) else Color(0xFF15171C)
            surfOverride = if (isAmoled) Color(0xFF121216) else Color(0xFF1C1F26)
            highOverride = if (isAmoled) Color(0xFF1A1B20) else Color(0xFF252932)
            highestOverride = if (isAmoled) Color(0xFF24252C) else Color(0xFF303541)
            outlineOverride = if (isAmoled) Color(0xFF45464E) else Color(0xFF4B505C)
            outlineVarOverride = if (isAmoled) Color(0xFF25262C) else Color(0xFF2F333D)
            return darkColorScheme(
                primary = Color(0xFF4F8CFF),
                onPrimary = Color(0xFF041A47),
                primaryContainer = Color(0xFF122C63),
                onPrimaryContainer = Color(0xFFD9E6FF),
                secondary = Color(0xFFFF4D4F),
                onSecondary = Color(0xFF450708),
                secondaryContainer = Color(0xFF4F1314),
                onSecondaryContainer = Color(0xFFFFD8D8),
                tertiary = Color(0xFFF7F7F5),
                onTertiary = Color(0xFF111111),
                tertiaryContainer = Color(0xFF2A2D35),
                onTertiaryContainer = Color(0xFFF7F7F5),
                background = bgOverride,
                onBackground = Color(0xFFF7F7F5),
                surface = bgOverride,
                onSurface = Color(0xFFF7F7F5),
                surfaceVariant = highOverride,
                onSurfaceVariant = Color(0xFFA7ABB5),
                surfaceContainerLowest = if (isAmoled) Color(0xFF000000) else Color(0xFF090A0D),
                surfaceContainerLow = lowOverride,
                surfaceContainer = surfOverride,
                surfaceContainerHigh = highOverride,
                surfaceContainerHighest = highestOverride,
                outline = outlineOverride,
                outlineVariant = outlineVarOverride,
                error = Color(0xFFFF5A5F),
                onError = Color(0xFF450708),
                errorContainer = Color(0xFF4D1416),
                onErrorContainer = Color(0xFFFFD9DA),
            )
        }
        DesignTheme.OBSIDIAN_AMBER -> {
            bgOverride = if (isAmoled) Color(0xFF000000) else Color(0xFF0B0A09)
            lowOverride = if (isAmoled) Color(0xFF0D0B09) else Color(0xFF181412)
            surfOverride = if (isAmoled) Color(0xFF14110E) else Color(0xFF211B17)
            highOverride = if (isAmoled) Color(0xFF1D1814) else Color(0xFF2B231E)
            highestOverride = if (isAmoled) Color(0xFF28201B) else Color(0xFF372D26)
            outlineOverride = if (isAmoled) Color(0xFF4C3E32) else Color(0xFF5A483A)
            outlineVarOverride = if (isAmoled) Color(0xFF2A221B) else Color(0xFF382C24)
            return darkColorScheme(
                primary = Color(0xFFF59E0B),
                onPrimary = Color(0xFF3A2000),
                primaryContainer = Color(0xFF4A2E07),
                onPrimaryContainer = Color(0xFFFFE9C2),
                secondary = Color(0xFFFDBA74),
                onSecondary = Color(0xFF421E00),
                secondaryContainer = Color(0xFF4D290D),
                onSecondaryContainer = Color(0xFFFFE7D1),
                tertiary = Color(0xFFD6C2AE),
                onTertiary = Color(0xFF2B2118),
                tertiaryContainer = Color(0xFF3A2E25),
                onTertiaryContainer = Color(0xFFF4E8DC),
                background = bgOverride,
                onBackground = Color(0xFFF7EFE6),
                surface = bgOverride,
                onSurface = Color(0xFFF7EFE6),
                surfaceVariant = highOverride,
                onSurfaceVariant = Color(0xFFBBA998),
                surfaceContainerLowest = if (isAmoled) Color(0xFF000000) else Color(0xFF060504),
                surfaceContainerLow = lowOverride,
                surfaceContainer = surfOverride,
                surfaceContainerHigh = highOverride,
                surfaceContainerHighest = highestOverride,
                outline = outlineOverride,
                outlineVariant = outlineVarOverride,
                error = Color(0xFFF87171),
                onError = Color(0xFF450A0A),
                errorContainer = Color(0xFF4C1419),
                onErrorContainer = Color(0xFFFFD8DC),
            )
        }
        DesignTheme.CLASSIC_OG -> {
            bgOverride = if (isAmoled) Color(0xFF000000) else Color(0xFF0B111E)
            lowOverride = if (isAmoled) Color(0xFF0A0D12) else Color(0xFF121A2B)
            surfOverride = if (isAmoled) Color(0xFF0F141C) else Color(0xFF162035)
            highOverride = if (isAmoled) Color(0xFF161D27) else Color(0xFF1E2B45)
            highestOverride = if (isAmoled) Color(0xFF1F2836) else Color(0xFF283959)
            outlineOverride = if (isAmoled) Color(0xFF334155) else Color(0xFF3C5076)
            outlineVarOverride = if (isAmoled) Color(0xFF1E293B) else Color(0xFF263552)
            return darkColorScheme(
                primary = Color(0xFF5CC8FF),
                onPrimary = Color(0xFF00273B),
                primaryContainer = Color(0xFF0E3D59),
                onPrimaryContainer = Color(0xFFD4F1FF),
                secondary = Color(0xFF2DD4BF),
                onSecondary = Color(0xFF00332C),
                secondaryContainer = Color(0xFF0B3E37),
                onSecondaryContainer = Color(0xFFBDFCF2),
                tertiary = Color(0xFF818CF8),
                onTertiary = Color(0xFF0E1629),
                tertiaryContainer = Color(0xFF1E2949),
                onTertiaryContainer = Color(0xFFE0E7FF),
                background = bgOverride,
                onBackground = Color(0xFFF1F5F9),
                surface = bgOverride,
                onSurface = Color(0xFFF1F5F9),
                surfaceVariant = highOverride,
                onSurfaceVariant = Color(0xFFA0B1CE),
                surfaceContainerLowest = if (isAmoled) Color(0xFF000000) else Color(0xFF070B14),
                surfaceContainerLow = lowOverride,
                surfaceContainer = surfOverride,
                surfaceContainerHigh = highOverride,
                surfaceContainerHighest = highestOverride,
                outline = outlineOverride,
                outlineVariant = outlineVarOverride,
                error = Color(0xFFF87171),
                onError = Color(0xFF450A0A),
                errorContainer = Color(0xFF4C1419),
                onErrorContainer = Color(0xFFFFD8DC),
            )
        }
    }
}

private fun buildSemanticColors(isDark: Boolean, theme: DesignTheme): SemanticColors {
    return if (isDark) {
        when (theme) {
            DesignTheme.TACTILE_SYNTH -> SemanticColors(
                allowed = Color(0xFF34F5B8),
                allowedContainer = Color(0xFF0B3829),
                onAllowedContainer = Color(0xFFC2FCE8),
                held = Color(0xFFFF6B2C),
                heldContainer = Color(0xFF4A1D0B),
                onHeldContainer = Color(0xFFFFE0D3),
                warning = Color(0xFFFBBF24),
                warningContainer = Color(0xFF452E00),
                onWarningContainer = Color(0xFFFFECC2),
                exception = Color(0xFF7DD3FC),
                exceptionContainer = Color(0xFF0B3247),
                onExceptionContainer = Color(0xFFD2F0FF),
                coinGold = Color(0xFFFACC15),
            )
            DesignTheme.COZY_PIXEL -> SemanticColors(
                allowed = Color(0xFF7EE081),
                allowedContainer = Color(0xFF1A421F),
                onAllowedContainer = Color(0xFFD4FBD5),
                held = Color(0xFFF2846B),
                heldContainer = Color(0xFF4B1E14),
                onHeldContainer = Color(0xFFFFDDD4),
                warning = Color(0xFFFCD34D),
                warningContainer = Color(0xFF4B3606),
                onWarningContainer = Color(0xFFFFF0C4),
                exception = Color(0xFF93C5FD),
                exceptionContainer = Color(0xFF172F4F),
                onExceptionContainer = Color(0xFFDCEBFF),
                coinGold = Color(0xFFFCD34D),
            )
            DesignTheme.OBSIDIAN_AMBER -> SemanticColors(
                allowed = Color(0xFFF59E0B),
                allowedContainer = Color(0xFF452C06),
                onAllowedContainer = Color(0xFFFFE9C2),
                held = Color(0xFFFB7185),
                heldContainer = Color(0xFF4C1524),
                onHeldContainer = Color(0xFFFFD9E0),
                warning = Color(0xFFFDBA74),
                warningContainer = Color(0xFF48240B),
                onWarningContainer = Color(0xFFFFE7D1),
                exception = Color(0xFF38BDF8),
                exceptionContainer = Color(0xFF0A3950),
                onExceptionContainer = Color(0xFFCDEFFF),
                coinGold = Color(0xFFFBBF24),
            )
            else -> SemanticColors(
                allowed = Color(0xFF34D399),
                allowedContainer = Color(0xFF0B3B2B),
                onAllowedContainer = Color(0xFFBBFCE3),
                held = Color(0xFFFB7185),
                heldContainer = Color(0xFF4C1524),
                onHeldContainer = Color(0xFFFFD9E0),
                warning = Color(0xFFFBBF24),
                warningContainer = Color(0xFF452E00),
                onWarningContainer = Color(0xFFFFECC2),
                exception = Color(0xFF38BDF8),
                exceptionContainer = Color(0xFF0A3950),
                onExceptionContainer = Color(0xFFCDEFFF),
                coinGold = Color(0xFFFACC15),
            )
        }
    } else {
        when (theme) {
            DesignTheme.TACTILE_SYNTH -> SemanticColors(
                allowed = Color(0xFF058C60),
                allowedContainer = Color(0xFFD0F9E9),
                onAllowedContainer = Color(0xFF023120),
                held = Color(0xFFD94E14),
                heldContainer = Color(0xFFFFE5D9),
                onHeldContainer = Color(0xFF441400),
                warning = Color(0xFFD97706),
                warningContainer = Color(0xFFFEF3C7),
                onWarningContainer = Color(0xFF451A03),
                exception = Color(0xFF0284C7),
                exceptionContainer = Color(0xFFE0F2FE),
                onExceptionContainer = Color(0xFF082F49),
                coinGold = Color(0xFFCA8A04),
            )
            DesignTheme.COZY_PIXEL -> SemanticColors(
                allowed = Color(0xFF357A46),
                allowedContainer = Color(0xFFD7F0DC),
                onAllowedContainer = Color(0xFF0E3016),
                held = Color(0xFFC24124),
                heldContainer = Color(0xFFFCE3DC),
                onHeldContainer = Color(0xFF451105),
                warning = Color(0xFFC2710C),
                warningContainer = Color(0xFFFFECC9),
                onWarningContainer = Color(0xFF442600),
                exception = Color(0xFF1D4ED8),
                exceptionContainer = Color(0xFFDBEAFE),
                onExceptionContainer = Color(0xFF1E3A8A),
                coinGold = Color(0xFFB45309),
            )
            else -> SemanticColors(
                allowed = Color(0xFF059669),
                allowedContainer = Color(0xFFD1FAE5),
                onAllowedContainer = Color(0xFF022C22),
                held = Color(0xFFE11D48),
                heldContainer = Color(0xFFFFE4E6),
                onHeldContainer = Color(0xFF4C0519),
                warning = Color(0xFFD97706),
                warningContainer = Color(0xFFFEF3C7),
                onWarningContainer = Color(0xFF451A03),
                exception = Color(0xFF0284C7),
                exceptionContainer = Color(0xFFE0F2FE),
                onExceptionContainer = Color(0xFF082F49),
                coinGold = Color(0xFFCA8A04),
            )
        }
    }
}

@Composable
fun NotiCapTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    designTheme: DesignTheme = DesignTheme.TACTILE_SYNTH,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    fontStyle: AppFontStyle = AppFontStyle.DEFAULT,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val useAmoled = themeMode == ThemeMode.AMOLED

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    val colorScheme = remember(useDark, useAmoled, designTheme) {
        buildColorScheme(isDark = useDark, isAmoled = useAmoled, theme = designTheme)
    }
    val semanticColors = remember(useDark, designTheme) {
        buildSemanticColors(isDark = useDark, theme = designTheme)
    }
    val visualSpec = remember(designTheme, useDark) {
        buildVisualSpec(designTheme, isDark = useDark)
    }
    val shapes = remember(visualSpec) { buildShapes(visualSpec) }
    val localizedStrings = remember(appLanguage) { stringsForLanguage(appLanguage) }
    val typography = remember(fontStyle) { buildTypography(fontStyle) }
    val layoutDirection = if (appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalIsDarkTheme provides useDark,
        LocalIsAmoledTheme provides useAmoled,
        LocalDesignTheme provides designTheme,
        LocalThemeVisualSpec provides visualSpec,
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides localizedStrings,
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}
