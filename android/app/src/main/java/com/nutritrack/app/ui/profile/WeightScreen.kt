package com.nutritrack.app.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.nutritrack.app.data.api.RetrofitClient
import com.nutritrack.app.data.model.WeightHistoryItem
import com.nutritrack.app.ui.components.ErrorText
import com.nutritrack.app.ui.components.NTCard
import com.nutritrack.app.ui.components.PrimaryButton
import com.nutritrack.app.ui.components.ProgressBar
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch
import java.time.LocalDate

/** FR16 - Ghi nhận cân nặng; FR17 - Theo dõi tiến độ mục tiêu */
@Composable
fun WeightScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()

    var newWeight by remember { mutableStateOf("") }
    var history by remember { mutableStateOf<List<WeightHistoryItem>>(emptyList()) }
    var targetWeight by remember { mutableStateOf<Double?>(null) }
    var progressPct by remember { mutableStateOf<Int?>(null) }
    var refreshKey by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshKey) {
        val resp = api.getWeightHistory("month")
        resp.body()?.let {
            history = it.history
            targetWeight = it.target_weight_kg
            progressPct = it.progress_pct
        }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text("Cân nặng & tiến độ", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        NTCard(Modifier.padding(bottom = 16.dp)) {
            Text("Ghi nhận cân nặng hôm nay", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newWeight, onValueChange = { newWeight = it },
                    label = { Text("Cân nặng (kg)") }, modifier = Modifier.weight(1f)
                )
            }
            ErrorText(error)
            Spacer(Modifier.height(8.dp))
            PrimaryButton(text = if (loading) "Đang lưu..." else "Lưu") {
                val w = newWeight.toDoubleOrNull()
                if (w == null || w <= 0) { error = "Cân nặng không hợp lệ"; return@PrimaryButton }
                error = null; loading = true
                scope.launch {
                    api.logWeight(mapOf("date" to LocalDate.now().toString(), "weight_kg" to w))
                    newWeight = ""
                    loading = false
                    refreshKey++
                }
            }
        }

        if (history.isNotEmpty()) {
            NTCard(Modifier.padding(bottom = 16.dp)) {
                Text("Biểu đồ cân nặng (30 ngày gần nhất)", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
                WeightLineChart(history)
                if (targetWeight != null) {
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tiến độ tới mục tiêu ($targetWeight kg)", fontSize = 13.sp, color = NTColors.Sub)
                        Text("${progressPct ?: 0}%", fontWeight = FontWeight.Bold, color = NTColors.Green)
                    }
                    Spacer(Modifier.height(6.dp))
                    ProgressBar((progressPct ?: 0).toDouble(), 100.0, NTColors.Green)
                }
            }
        }

        NTCard(Modifier.padding(bottom = 30.dp)) {
            Text("Lịch sử gần đây", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            history.takeLast(10).reversed().forEach {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(it.date, color = NTColors.Sub, fontSize = 13.sp)
                    Text("${it.weight_kg} kg", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun WeightLineChart(history: List<WeightHistoryItem>) {
    val minW = history.minOf { it.weight_kg }
    val maxW = history.maxOf { it.weight_kg }
    val range = (maxW - minW).let { if (it < 1) 1.0 else it }
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val stepX = if (history.size > 1) size.width / (history.size - 1) else size.width
        val points = history.mapIndexed { i, item ->
            val x = i * stepX
            val yFrac = ((item.weight_kg - minW) / range).toFloat()
            val y = size.height - (yFrac * size.height)
            Offset(x, y)
        }
        for (i in 0 until points.size - 1) {
            drawLine(color = NTColors.Green, start = points[i], end = points[i + 1], strokeWidth = 6f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        points.forEach { drawCircle(color = NTColors.Green, radius = 7f, center = it) }
    }
}
