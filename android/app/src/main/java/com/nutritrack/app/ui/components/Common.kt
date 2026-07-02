package com.nutritrack.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nutritrack.app.ui.theme.NTColors
import kotlin.math.min

@Composable
fun NTCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = NTColors.Card),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 10.dp))
}

@Composable
fun ProgressBar(value: Double, max: Double, color: Color, height: Int = 8) {
    val frac = if (max <= 0) 0f else min(1f, (value / max).toFloat())
    Box(
        Modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(NTColors.Track)
    ) {
        Box(
            Modifier
                .fillMaxWidth(frac)
                .fillMaxHeight()
                .background(color, RoundedCornerShape(999.dp))
        )
    }
}

@Composable
fun AddPill(text: String = "Thêm", onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = NTColors.GreenPill
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = NTColors.GreenPillText, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(text, color = NTColors.GreenPillText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

data class DonutSegment(val fraction: Float, val color: Color)

/** Vòng tròn donut vẽ bằng Canvas, tương đương component Donut trong bản React gốc. */
@Composable
fun Donut(
    modifier: Modifier = Modifier,
    size: Int = 180,
    stroke: Int = 16,
    segments: List<DonutSegment>,
    center: @Composable () -> Unit = {}
) {
    Box(modifier.size(size.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.size(size.dp)) {
            val strokePx = stroke.dp.toPx()
            val diameter = size.dp.toPx() - strokePx
            val topLeft = androidx.compose.ui.geometry.Offset(strokePx / 2, strokePx / 2)
            val arcSize = Size(diameter, diameter)
            drawArc(
                color = NTColors.Track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            var startAngle = -90f
            segments.forEach { seg ->
                val sweep = seg.fraction * 360f
                drawArc(
                    color = seg.color,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                startAngle += sweep
            }
        }
        center()
    }
}

@Composable
fun NTTopBar(title: String = "NutriTrack", trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = NTColors.Green)
        trailing()
    }
}

@Composable
fun Avatar(size: Int = 44) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(NTColors.Green),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "👤", fontSize = (size * 0.45).sp)
    }
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = NTColors.GreenBtn, contentColor = Color.White)
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun ErrorText(message: String?) {
    if (!message.isNullOrBlank()) {
        Text(message, color = NTColors.Red, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
    }
}
