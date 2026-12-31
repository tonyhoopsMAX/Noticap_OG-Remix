package com.noticap_re.nipkilabs.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String, val subtitle: String) {
    SYSTEM("System", "Follow Android light/dark setting"),
    LIGHT("Light", "Bright daytime canvas"),
    DARK("Dark", "Tuned deep evening canvas"),
    AMOLED("AMOLED", "Pure pitch-black OLED canvas"),
}

enum class ThemeMeterStyle {
    LED_SEGMENTS,
    LIQUID_SMOOTH,
    PIXEL_BLOCKS,
    RAZOR_LINEAR,
    HALO_ARC,
    WAVY_CLASSIC,
}

enum class ThemeBackdropStyle {
    DOT_GRID,
    AURORA_MIST,
    PAPER_GRAIN,
    EDITORIAL_FLAT,
    CANDLE_GLOW,
    CLEAN_SLATE,
}

enum class DesignTheme(
    val label: String,
    val tag: String,
    val description: String,
    val lightCanvasPreview: Color,
    val lightCardPreview: Color,
    val lightPrimaryPreview: Color,
    val lightSecondaryPreview: Color,
    val darkCanvasPreview: Color,
    val darkCardPreview: Color,
    val darkPrimaryPreview: Color,
    val darkSecondaryPreview: Color,
) {
    TACTILE_SYNTH(
        label = "Tactile Synth",
        tag = "DEFAULT",
        description = "Matte ceramic keys · acid mint LED · dot-grid precision",
        lightCanvasPreview = Color(0xFFEFECE6),
        lightCardPreview = Color(0xFFF8F6F1),
        lightPrimaryPreview = Color(0xFF059669),
        lightSecondaryPreview = Color(0xFFEA580C),
        darkCanvasPreview = Color(0xFF17181B),
        darkCardPreview = Color(0xFF212328),
        darkPrimaryPreview = Color(0xFF34F5B8),
        darkSecondaryPreview = Color(0xFFFF6B2C),
    ),
    FROSTED_SANCTUARY(
        label = "Frosted Sanctuary",
        tag = "CALM",
        description = "Translucent layered glass over aurora mist gradients",
        lightCanvasPreview = Color(0xFFF0F5FC),
        lightCardPreview = Color(0xFFFFFFFF),
        lightPrimaryPreview = Color(0xFF0284C7),
        lightSecondaryPreview = Color(0xFF6D28D9),
        darkCanvasPreview = Color(0xFF0B1120),
        darkCardPreview = Color(0xFF151E32),
        darkPrimaryPreview = Color(0xFF5CE1FF),
        darkSecondaryPreview = Color(0xFFB4A0FF),
    ),
    COZY_PIXEL(
        label = "Cozy Pixel",
        tag = "INDIE",
        description = "Warm oat paper, moss green & pixel-stepped meters",
        lightCanvasPreview = Color(0xFFFBF5E9),
        lightCardPreview = Color(0xFFFFFDF7),
        lightPrimaryPreview = Color(0xFF357A46),
        lightSecondaryPreview = Color(0xFFD97706),
        darkCanvasPreview = Color(0xFF181411),
        darkCardPreview = Color(0xFF241E19),
        darkPrimaryPreview = Color(0xFF7EE081),
        darkSecondaryPreview = Color(0xFFFCD34D),
    ),
    NEO_EDITORIAL(
        label = "Neo-Editorial",
        tag = "BOLD",
        description = "Stark ink & alabaster bento with electric cobalt",
        lightCanvasPreview = Color(0xFFFAF9F6),
        lightCardPreview = Color(0xFFFFFFFF),
        lightPrimaryPreview = Color(0xFF1D4ED8),
        lightSecondaryPreview = Color(0xFFDC2626),
        darkCanvasPreview = Color(0xFF0D0E11),
        darkCardPreview = Color(0xFF16181D),
        darkPrimaryPreview = Color(0xFF4F8CFF),
        darkSecondaryPreview = Color(0xFFFF4D4F),
    ),
    OBSIDIAN_AMBER(
        label = "Obsidian Amber",
        tag = "LUXE",
        description = "Velvet ceramic surfaces lit by soft amber rim glow",
        lightCanvasPreview = Color(0xFFF5F0E8),
        lightCardPreview = Color(0xFFFFFCF7),
        lightPrimaryPreview = Color(0xFFB45309),
        lightSecondaryPreview = Color(0xFFC2410C),
        darkCanvasPreview = Color(0xFF0B0A09),
        darkCardPreview = Color(0xFF181412),
        darkPrimaryPreview = Color(0xFFF59E0B),
        darkSecondaryPreview = Color(0xFFFDBA74),
    ),
    CLASSIC_OG(
        label = "Classic OG",
        tag = "OG",
        description = "Original NotiCap ocean-blue palette & wavy flow",
        lightCanvasPreview = Color(0xFFF6F8FC),
        lightCardPreview = Color(0xFFFFFFFF),
        lightPrimaryPreview = Color(0xFF026AA7),
        lightSecondaryPreview = Color(0xFF0F766E),
        darkCanvasPreview = Color(0xFF0B111E),
        darkCardPreview = Color(0xFF121A2B),
        darkPrimaryPreview = Color(0xFF5CC8FF),
        darkSecondaryPreview = Color(0xFF2DD4BF),
    );

    companion object {
        private val LEGACY_PALETTES = setOf("OCEAN", "FOREST", "SUNSET", "LAVENDER", "HOLIDAY")

        fun fromStored(name: String?): DesignTheme {
            if (name.isNullOrBlank()) return TACTILE_SYNTH
            entries.firstOrNull { it.name == name }?.let { return it }
            if (name in LEGACY_PALETTES) return CLASSIC_OG
            return TACTILE_SYNTH
        }
    }
}

data class ThemeVisualSpec(
    val theme: DesignTheme,
    val cardRadius: Dp,
    val compactRadius: Dp,
    val buttonRadius: Dp,
    val navCornerRadius: Dp,
    val borderWidth: Dp,
    val hasHardBottomLip: Boolean,
    val uppercaseEyebrows: Boolean,
    val usesTranslucentCards: Boolean,
    val meterStyle: ThemeMeterStyle,
    val backdropStyle: ThemeBackdropStyle,
    val ledAccent: Color,
)

data class SemanticColors(
    val allowed: Color,
    val allowedContainer: Color,
    val onAllowedContainer: Color,
    val held: Color,
    val heldContainer: Color,
    val onHeldContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val exception: Color,
    val exceptionContainer: Color,
    val onExceptionContainer: Color,
    val coinGold: Color,
)

// Shared brand app icon picks
val BrandWhatsApp = Color(0xFF16C163)
val BrandInstagram = Color(0xFFF03C86)
val BrandYouTube = Color(0xFFFF3D33)
val BrandGmail = Color(0xFFEA4335)
val BrandTelegram = Color(0xFF1DA1F2)
val BrandSnapchat = Color(0xFFFFCC00)
val BrandFacebook = Color(0xFF1877F2)
val BrandShopping = Color(0xFFFF7A21)
val BrandGame = Color(0xFF7C4DFF)
val BrandBank = Color(0xFF00A39A)
