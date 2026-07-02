package com.nutritrack.app.ui.analytics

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.nutritrack.app.data.api.RetrofitClient
import com.nutritrack.app.data.model.NutritionReport
import com.nutritrack.app.ui.components.NTCard
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

/** FR20 - Xem báo cáo dinh dưỡng theo ngày/tuần/tháng; FR21 - Xuất báo cáo PDF/Excel */
@Composable
fun ReportScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()

    var range by remember { mutableStateOf("week") }
    var report by remember { mutableStateOf<NutritionReport?>(null) }
    var exportMsg by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }

    LaunchedEffect(range) {
        try {
            val resp = api.getReport(range, null)
            if (resp.isSuccessful) report = resp.body()
        } catch (_: Exception) { }
    }

    fun export(format: String) {
        exporting = true
        exportMsg = null
        scope.launch {
            try {
                val resp = api.exportReport(range, format)
                if (resp.isSuccessful && resp.body() != null) {
                    val ext = if (format == "excel") "xlsx" else "pdf"
                    val fileName = "nutritrack-report-$range.$ext"
                    val dir = context.getExternalFilesDir(null) ?: context.filesDir
                    val file = File(dir, fileName)
                    resp.body()!!.byteStream().use { input ->
                        FileOutputStream(file).use { output -> input.copyTo(output) }
                    }
                    exportMsg = "Đã lưu file tại: ${file.absolutePath}"
                } else {
                    exportMsg = "Xuất báo cáo thất bại"
                }
            } catch (e: Exception) {
                exportMsg = "Lỗi: ${e.message}"
            } finally { exporting = false }
        }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text("Báo cáo dinh dưỡng", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            listOf("day" to "Ngày", "week" to "Tuần", "month" to "Tháng").forEach { (v, l) ->
                FilterChip(selected = range == v, onClick = { range = v }, label = { Text(l) }, modifier = Modifier.padding(end = 8.dp))
            }
        }

        if (report == null || report?.days_with_data == 0) {
            Text(report?.message ?: "Chưa có dữ liệu để tạo báo cáo trong khoảng thời gian này", color = NTColors.Sub)
        } else {
            val r = report!!
            NTCard(Modifier.padding(bottom = 16.dp)) {
                Text("${r.start} → ${r.end}", color = NTColors.Sub, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text("Tổng calo: ${r.totals.calories.toInt()} kcal", fontWeight = FontWeight.Bold)
                Text("Trung bình/ngày: ${r.daily_average.calories.toInt()} kcal")
                Text("Protein: ${r.totals.protein_g.toInt()}g · Carbs: ${r.totals.carbs_g.toInt()}g · Fat: ${r.totals.fat_g.toInt()}g · Xơ: ${r.totals.fiber_g.toInt()}g")
                Text("Tổng nước uống: ${r.water_total_glasses} ly")
            }

            NTCard(Modifier.padding(bottom = 16.dp)) {
                Text("Chi tiết theo ngày", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                r.daily_breakdown.forEach { d ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(d.date, color = NTColors.Sub, fontSize = 13.sp)
                        Text("${d.calories.toInt()} kcal", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        NTCard(Modifier.padding(bottom = 30.dp)) {
            Text("Xuất báo cáo", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
            Row {
                Button(onClick = { export("pdf") }, enabled = !exporting, modifier = Modifier.weight(1f).padding(end = 8.dp)) { Text("Xuất PDF") }
                Button(onClick = { export("excel") }, enabled = !exporting, modifier = Modifier.weight(1f)) { Text("Xuất Excel") }
            }
            exportMsg?.let { Text(it, fontSize = 12.sp, color = NTColors.Sub, modifier = Modifier.padding(top = 8.dp)) }
        }
    }
}
