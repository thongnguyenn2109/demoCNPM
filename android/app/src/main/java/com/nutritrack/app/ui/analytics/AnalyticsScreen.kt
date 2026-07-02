package com.nutritrack.app.ui.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.nutritrack.app.data.api.RetrofitClient
import com.nutritrack.app.data.model.NutritionReport
import com.nutritrack.app.ui.components.*
import com.nutritrack.app.ui.nav.Screen
import com.nutritrack.app.ui.theme.NTColors
import kotlin.math.max

/** FR17/FR20 tổng quan - màn Analytics chính (tab) */
@Composable
fun AnalyticsScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    var report by remember { mutableStateOf<NutritionReport?>(null) }

    LaunchedEffect(Unit) {
        try {
            val resp = api.getReport("week", null)
            if (resp.isSuccessful) report = resp.body()
        } catch (_: Exception) { }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        NTTopBar()

        NTCard(Modifier.padding(bottom = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Calo 7 ngày qua", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                TextButton(onClick = { nav.navigate(Screen.REPORT) }) { Text("Xem chi tiết / Xuất báo cáo") }
            }
            Spacer(Modifier.height(10.dp))
            val bd = report?.daily_breakdown ?: emptyList()
            if (bd.isEmpty()) {
                Text("Chưa có dữ liệu tuần này", color = NTColors.Sub)
            } else {
                CalorieBarChart(bd.map { it.calories })
            }
        }

        NTCard(Modifier.padding(bottom = 16.dp)) {
            Text("Tổng quan dinh dưỡng", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 10.dp))
            val totals = report?.totals
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatBox("Tổng calo", "${totals?.calories?.toInt() ?: 0}")
                StatBox("TB/ngày", "${report?.daily_average?.calories?.toInt() ?: 0}")
                StatBox("Nước (ly)", "${report?.water_total_glasses ?: 0}")
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Legend(NTColors.Protein, "Protein ${totals?.protein_g?.toInt() ?: 0}g")
                Legend(NTColors.Carbs, "Carbs ${totals?.carbs_g?.toInt() ?: 0}g")
                Legend(NTColors.Fats, "Fat ${totals?.fat_g?.toInt() ?: 0}g")
            }
        }

        Card(
            onClick = { nav.navigate(Screen.MENU_SUGGESTION) },
            colors = CardDefaults.cardColors(containerColor = NTColors.Green),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 30.dp)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("Gợi ý thực đơn hôm nay", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text("Dựa trên calo còn lại và mục tiêu của bạn", color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = NTColors.Green)
        Text(label, fontSize = 12.sp, color = NTColors.Sub)
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, androidx.compose.foundation.shape.CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 12.sp, color = NTColors.Sub)
    }
}

@Composable
fun CalorieBarChart(values: List<Double>) {
    val maxV = max(1.0, values.maxOrNull() ?: 1.0)
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val barWidth = size.width / (values.size * 1.6f)
        val gap = barWidth * 0.6f
        values.forEachIndexed { i, v ->
            val h = (v / maxV).toFloat() * size.height
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = NTColors.Protein,
                topLeft = Offset(x, size.height - h),
                size = androidx.compose.ui.geometry.Size(barWidth, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
            )
        }
    }
}
