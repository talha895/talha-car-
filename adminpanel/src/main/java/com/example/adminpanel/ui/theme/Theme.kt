package com.example.adminpanel.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val AdminVoid = Color(0xFF070B14)
val AdminSurface = Color(0xFF0F1624)
val AdminElevated = Color(0xFF172136)
val AdminBorder = Color(0xFF27344E)

val AdminCyan = Color(0xFF00E5FF)
val AdminCrimson = Color(0xFFFF3355)
val AdminAmber = Color(0xFFFFB800)
val AdminEmerald = Color(0xFF10B981)
val AdminTextPrimary = Color(0xFFF8FAFC)
val AdminTextSecondary = Color(0xFF94A3B8)

private val AdminColorScheme = darkColorScheme(
    primary = AdminCyan,
    onPrimary = AdminVoid,
    primaryContainer = Color(0xFF083B4A),
    onPrimaryContainer = AdminTextPrimary,
    secondary = AdminCrimson,
    onSecondary = AdminTextPrimary,
    tertiary = AdminAmber,
    onTertiary = AdminVoid,
    background = AdminVoid,
    onBackground = AdminTextPrimary,
    surface = AdminSurface,
    onSurface = AdminTextPrimary,
    surfaceVariant = AdminElevated,
    onSurfaceVariant = AdminTextSecondary,
    outline = AdminBorder,
)

private val AdminShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun AdminPanelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AdminColorScheme,
        shapes = AdminShapes,
        content = content,
    )
}
