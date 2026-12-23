package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Category Palette
val CatWork = Color(0xFF2563EB)
val CatStudy = Color(0xFF7C3AED)
val CatPersonal = Color(0xFF059669)
val CatHealth = Color(0xFFEA580C)
val CatUrgent = Color(0xFFE11D48)

// Light Mode Tokens
val LightPrimary = Color(0xFF0052CC)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFE5F0FF)
val LightOnPrimaryContainer = Color(0xFF002966)
val LightAccentEmerald = Color(0xFF00875A)
val LightBackground = Color(0xFFF4F6FA)
val LightOnBackground = Color(0xFF12161C)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF12161C)
val LightSurfaceVariant = Color(0xFFE9EEF5)
val LightOnSurfaceVariant = Color(0xFF5A6572)
val LightOutline = Color(0xFFDCE3EC)
val LightError = Color(0xFFE11D48)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFF1F2)
val LightOnErrorContainer = Color(0xFF9F1239)
val LightSuccess = Color(0xFF059669)
val LightOnSuccess = Color(0xFF052119)
val LightSuccessContainer = Color(0xFFECFDF5)
val LightOnSuccessContainer = Color(0xFF065F46)

// Dark Mode Tokens
val DarkPrimary = Color(0xFF4C9AFF)
val DarkOnPrimary = Color(0xFF002966)
val DarkPrimaryContainer = Color(0xFF003D99)
val DarkOnPrimaryContainer = Color(0xFFDEEBFF)
val DarkAccentEmerald = Color(0xFF36B37E)
val DarkBackground = Color(0xFF0B0F14)
val DarkOnBackground = Color(0xFFF0F4F8)
val DarkSurface = Color(0xFF161C24)
val DarkOnSurface = Color(0xFFF0F4F8)
val DarkSurfaceVariant = Color(0xFF222B36)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF2A3441)
val DarkError = Color(0xFFFB7185)
val DarkOnError = Color(0xFF4C0519)
val DarkErrorContainer = Color(0xFF2D161E)
val DarkOnErrorContainer = Color(0xFFFECDD3)
val DarkSuccess = Color(0xFF34D399)
val DarkOnSuccess = Color(0xFF022C22)
val DarkSuccessContainer = Color(0xFF0D2B22)
val DarkOnSuccessContainer = Color(0xFFA7F3D0)

fun categoryColorFromHex(hex: String): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        if (cleaned.length == 6) Color(0xFF000000L or value) else Color(value)
    } catch (_: Exception) {
        CatWork
    }
}
