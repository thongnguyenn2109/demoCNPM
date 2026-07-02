package com.nutritrack.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Bảng màu lấy đúng theo bản mẫu React (NutriTrack.jsx) để đồng bộ nhận diện thương hiệu. */
object NTColors {
    val Green = Color(0xFF15803D)
    val GreenMid = Color(0xFF22A447)
    val GreenBtn = Color(0xFF5CB85C)
    val GreenPill = Color(0xFF8CE06A)
    val GreenPillText = Color(0xFF1F6B22)
    val Protein = Color(0xFF16A34A)
    val Carbs = Color(0xFFF59E0B)
    val Fats = Color(0xFF3B82F6)
    val Bg = Color(0xFFF4F5F7)
    val Card = Color(0xFFFFFFFF)
    val Ink = Color(0xFF1A1A1A)
    val Sub = Color(0xFF6B7280)
    val Track = Color(0xFFE5E7EB)
    val Water = Color(0xFFDBEAFE)
    val WaterInk = Color(0xFF1D4ED8)
    val Peach = Color(0xFFFDE4CF)
    val PeachInk = Color(0xFFC2410C)
    val Red = Color(0xFFDC2626)
}

private val LightColors = lightColorScheme(
    primary = NTColors.Green,
    secondary = NTColors.GreenBtn,
    background = NTColors.Bg,
    surface = NTColors.Card,
    error = NTColors.Red,
)

@Composable
fun NutriTrackTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography(),
        content = content
    )
}

val TitleStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
val SubtleStyle = TextStyle(fontSize = 13.sp, color = NTColors.Sub)
