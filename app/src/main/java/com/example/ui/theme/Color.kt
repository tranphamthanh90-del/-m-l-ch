package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Theme — "Giấy Dó & Son Mài" (Warm Parchment, Lacquer Vermilion, Antique Gold, Celadon Jade)
val LightPrimary = Color(0xFFA62626)
val LightOnPrimary = Color(0xFFFFFBF7)
val LightPrimaryContainer = Color(0xFFFFDAD4)
val LightOnPrimaryContainer = Color(0xFF410002)

val LightSecondary = Color(0xFF8C6214)
val LightOnSecondary = Color(0xFFFFFBF5)
val LightSecondaryContainer = Color(0xFFFBE6B8)
val LightOnSecondaryContainer = Color(0xFF2D1D00)

val LightTertiary = Color(0xFF1D6A5A)
val LightOnTertiary = Color(0xFFF4FFFC)
val LightTertiaryContainer = Color(0xFFC5EFE4)
val LightOnTertiaryContainer = Color(0xFF00201A)

val LightBackground = Color(0xFFFAF5EC)
val LightOnBackground = Color(0xFF1F1A17)
val LightSurface = Color(0xFFFFFDF8)
val LightOnSurface = Color(0xFF1F1A17)
val LightSurfaceVariant = Color(0xFFF0E7D8)
val LightOnSurfaceVariant = Color(0xFF5D5248)
val LightOutline = Color(0xFFCBBCA9)
val LightOutlineVariant = Color(0xFFE6DBC9)

// Dark Theme — "Sơn Mài Đêm & Trăng Vàng" (Obsidian Lacquer, Luminous Vermilion, Moonlit Gold, Jade)
val DarkPrimary = Color(0xFFEF7464)
val DarkOnPrimary = Color(0xFF4C0906)
val DarkPrimaryContainer = Color(0xFF7D1B18)
val DarkOnPrimaryContainer = Color(0xFFFFDAD4)

val DarkSecondary = Color(0xFFE9BE63)
val DarkOnSecondary = Color(0xFF3E2A00)
val DarkSecondaryContainer = Color(0xFF5A4007)
val DarkOnSecondaryContainer = Color(0xFFFFE5A9)

val DarkTertiary = Color(0xFF6CD5BE)
val DarkOnTertiary = Color(0xFF00382D)
val DarkTertiaryContainer = Color(0xFF0E5144)
val DarkOnTertiaryContainer = Color(0xFFC5EFE4)

val DarkBackground = Color(0xFF120F0D)
val DarkOnBackground = Color(0xFFF4ECE2)
val DarkSurface = Color(0xFF1B1714)
val DarkOnSurface = Color(0xFFF4ECE2)
val DarkSurfaceVariant = Color(0xFF28221D)
val DarkOnSurfaceVariant = Color(0xFFC4B7A8)
val DarkOutline = Color(0xFF574C41)
val DarkOutlineVariant = Color(0xFF362E27)

@Immutable
data class LunarExtendedColors(
    val hoangDaoContainer: Color,
    val onHoangDaoContainer: Color,
    val hoangDaoAccent: Color,
    val hacDaoContainer: Color,
    val onHacDaoContainer: Color,
    val mung1Highlight: Color,
    val ram15Highlight: Color,
    val sundayAccent: Color,
    val cardElevated: Color,
    val heroScrimTop: Color,
    val heroScrimBottom: Color,
    val heroOnText: Color,
    val heroSubtleText: Color,
    val heroGoldAccent: Color,
    val deskBackground: Color,
    val deskPrimaryText: Color,
    val deskGoldAccent: Color,
    val deskSubtleText: Color,
    val moonLit: Color,
    val moonDark: Color,
    val moonGlow: Color
)

val LightLunarColors = LunarExtendedColors(
    hoangDaoContainer = Color(0xFFFDF0CC),
    onHoangDaoContainer = Color(0xFF5C3E00),
    hoangDaoAccent = Color(0xFFB37D14),
    hacDaoContainer = Color(0xFFE9E6F0),
    onHacDaoContainer = Color(0xFF3E3B52),
    mung1Highlight = Color(0xFFB82828),
    ram15Highlight = Color(0xFFA67312),
    sundayAccent = Color(0xFFB82828),
    cardElevated = Color(0xFFF5EFE3),
    heroScrimTop = Color(0xB8211211),
    heroScrimBottom = Color(0xEB1A0F0E),
    heroOnText = Color(0xFFFFF8EE),
    heroSubtleText = Color(0xFFDCCBB8),
    heroGoldAccent = Color(0xFFF4CE74),
    deskBackground = Color(0xFF0A0807),
    deskPrimaryText = Color(0xFFFFF6E5),
    deskGoldAccent = Color(0xFFF2C96B),
    deskSubtleText = Color(0xFFA89A8A),
    moonLit = Color(0xFFF2C864),
    moonDark = Color(0xFF3B2E26),
    moonGlow = Color(0x44F2C864)
)

val DarkLunarColors = LunarExtendedColors(
    hoangDaoContainer = Color(0xFF3D2E0C),
    onHoangDaoContainer = Color(0xFFFFDF8E),
    hoangDaoAccent = Color(0xFFE9BE63),
    hacDaoContainer = Color(0xFF292736),
    onHacDaoContainer = Color(0xFFC9C4DE),
    mung1Highlight = Color(0xFFFF7A6B),
    ram15Highlight = Color(0xFFF2C96B),
    sundayAccent = Color(0xFFFF7A6B),
    cardElevated = Color(0xFF231E1A),
    heroScrimTop = Color(0xB3160E0D),
    heroScrimBottom = Color(0xEE120D0C),
    heroOnText = Color(0xFFFFF8EE),
    heroSubtleText = Color(0xFFD8C6B2),
    heroGoldAccent = Color(0xFFF4CE74),
    deskBackground = Color(0xFF070605),
    deskPrimaryText = Color(0xFFFFF6E5),
    deskGoldAccent = Color(0xFFF2C96B),
    deskSubtleText = Color(0xFFA49585),
    moonLit = Color(0xFFF4CE74),
    moonDark = Color(0xFF2B231D),
    moonGlow = Color(0x4DF4CE74)
)
