package com.nutritrack.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.nutritrack.app.data.api.RetrofitClient
import com.nutritrack.app.data.model.DiarySummary
import com.nutritrack.app.data.model.WaterResponse
import com.nutritrack.app.ui.components.*
import com.nutritrack.app.ui.nav.Screen
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun HomeScreen(nav: NavHostController, userName: String, onGoDiary: () -> Unit) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now().toString() }

    var summary by remember { mutableStateOf<DiarySummary?>(null) }
    var water by remember { mutableStateOf(0) }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(refreshKey) {
        try {
            val s = api.getDiarySummary(today)
            if (s.isSuccessful) summary = s.body()
            val w = api.getWater(today)
            if (w.isSuccessful) water = w.body()?.glasses ?: 0
        } catch (_: Exception) { }
    }

    val eaten = summary?.totals?.calories ?: 0.0
    val goal = summary?.calorie_target ?: 2000
    val remaining = (summary?.remaining ?: (goal - eaten.toInt()))
    val eatenFrac = if (goal > 0) (eaten / goal).toFloat().coerceIn(0f, 1f) else 0f

    Column(Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        NTTopBar {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar()
                Spacer(Modifier.width(4.dp))
            }
        }
        Text("Xin chào, $userName!", color = NTColors.Sub, fontSize = 14.sp, modifier = Modifier.padding(bottom = 12.dp))

        if (summary?.over_limit == true) {
            Surface(color = Color(0xFFFDECEC), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = NTColors.Red)
                    Spacer(Modifier.width(8.dp))
                    Text("Bạn đã nạp vượt mức calo khuyến nghị hôm nay!", color = NTColors.Red, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }

        NTCard(Modifier.padding(bottom = 16.dp)) {
            Text("Tổng quan Calo", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                Donut(
                    size = 190, stroke = 18,
                    segments = listOf(DonutSegment(eatenFrac, NTColors.Green))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$remaining", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = NTColors.Green)
                        Text("CÒN LẠI (kcal)", fontSize = 12.sp, color = NTColors.Sub)
                    }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Đã nạp", fontSize = 13.sp, color = NTColors.Sub)
                    Text("${eaten.toInt()} kcal", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Mục tiêu", fontSize = 13.sp, color = NTColors.Sub)
                    Text("$goal kcal", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }

        NTCard(Modifier.padding(bottom = 16.dp)) {
            Text("CHẤT DINH DƯỠNG HÔM NAY", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NTColors.Sub, modifier = Modifier.padding(bottom = 10.dp))
            val totals = summary?.totals
            MacroRow("Protein", totals?.protein_g ?: 0.0, 120.0, NTColors.Protein)
            Spacer(Modifier.height(10.dp))
            MacroRow("Carbs", totals?.carbs_g ?: 0.0, 250.0, NTColors.Carbs)
            Spacer(Modifier.height(10.dp))
            MacroRow("Fat", totals?.fat_g ?: 0.0, 70.0, NTColors.Fats)
        }

        Surface(color = NTColors.Water, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = NTColors.WaterInk)
                    Spacer(Modifier.width(8.dp))
                    Text("Nước uống", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                }
                Text("$water ly (${"%.2f".format(water * 0.25)} L)", color = NTColors.Ink.copy(alpha = 0.75f), modifier = Modifier.padding(vertical = 8.dp))
                Row {
                    for (g in 1..8) {
                        val filled = g <= water
                        Box(
                            Modifier
                                .padding(end = 6.dp)
                                .size(32.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (filled) NTColors.WaterInk else NTColors.WaterInk.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row {
                    Button(
                        onClick = {
                            scope.launch {
                                val newVal = (water + 1).coerceAtMost(20)
                                api.logWater(mapOf("date" to today, "glasses" to newVal))
                                refreshKey++
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NTColors.WaterInk)
                    ) { Text("+1 ly") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = {
                        scope.launch {
                            val newVal = (water - 1).coerceAtLeast(0)
                            api.logWater(mapOf("date" to today, "glasses" to newVal))
                            refreshKey++
                        }
                    }) { Text("-1 ly") }
                }
            }
        }

        Card(
            onClick = onGoDiary,
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = NTColors.GreenBtn),
            modifier = Modifier.fillMaxWidth().padding(bottom = 30.dp)
        ) {
            Row(Modifier.padding(18.dp).fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Ghi nhận bữa ăn", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun MacroRow(name: String, cur: Double, max: Double, color: androidx.compose.ui.graphics.Color) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, fontWeight = FontWeight.SemiBold)
            Text("${cur.toInt()}g / ${max.toInt()}g", color = color, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(6.dp))
        ProgressBar(cur, max, color)
    }
}
