package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String, val subtitle: String) {
    SYSTEM("System", "Follow Android light/dark setting"),
    LIGHT("Light", "Bright airy canvas"),
    DARK("Dark", "Crisp deep slate canvas"),
    AMOLED("AMOLED", "Pure pitch-black OLED canvas"),
}

enum class AccentPalette(
    val label: String,
    val previewSwatch: Color,
    val secondarySwatch: Color,
) {
    OCEAN("Ocean", Color(0xFF38BDF8), Color(0xFF2DD4BF)),
    FOREST("Forest", Color(0xFF34D399), Color(0xFFA3E635)),
    SUNSET("Sunset", Color(0xFFFB923C), Color(0xFFF43F5E)),
    LAVENDER("Lavender", Color(0xFFA78BFA), Color(0xFFF472B6)),
    HOLIDAY("Holiday", Color(0xFFEF4444), Color(0xFF10B981)),
}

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
