package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object AppRadii {
    val Sm = 4.dp
    val Md = 14.dp
    val Default = 14.dp
    val Lg = 18.dp
    val Widget = 24.dp
    val Xl = 28.dp
    val Full = 9999.dp
}

object AppSpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val CardGap = 12.dp
    val Md = 16.dp
    val PageMargin = 16.dp
    val Lg = 24.dp
    val Xl = 32.dp
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(AppRadii.Sm),
    small = RoundedCornerShape(AppRadii.Sm),
    medium = RoundedCornerShape(AppRadii.Md),
    large = RoundedCornerShape(AppRadii.Lg),
    extraLarge = RoundedCornerShape(AppRadii.Xl)
)
