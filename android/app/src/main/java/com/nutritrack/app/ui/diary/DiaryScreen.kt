package com.nutritrack.app.ui.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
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
import com.nutritrack.app.data.model.DiaryResponse
import com.nutritrack.app.data.model.MealEntry
import com.nutritrack.app.ui.components.*
import com.nutritrack.app.ui.nav.Screen
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun DiaryScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()
    var date by remember { mutableStateOf(LocalDate.now()) }
    var diary by remember { mutableStateOf<DiaryResponse?>(null) }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(date, refreshKey) {
        try {
            val resp = api.getDiary(date.toString())
            if (resp.isSuccessful) diary = resp.body()
        } catch (_: Exception) { }
    }

    fun deleteEntry(id: Int) {
        scope.launch {
            api.deleteMealEntry(id)
            refreshKey++
        }
    }

    val total = listOf(
        diary?.meals?.breakfast, diary?.meals?.lunch, diary?.meals?.dinner, diary?.meals?.snack
    ).flatMap { it ?: emptyList() }.sumOf { it.calories }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        NTTopBar {
            TextButton(onClick = { nav.navigate(Screen.FAVORITES) }) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = NTColors.Red)
                Spacer(Modifier.width(4.dp))
                Text("Yêu thích", color = NTColors.Ink)
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { date = date.minusDays(1) }) { Text("‹") }
            Text(date.toString(), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            OutlinedButton(onClick = { date = date.plusDays(1) }) { Text("›") }
        }

        MealSection("Bữa sáng", diary?.meals?.breakfast ?: emptyList(), onAdd = { nav.navigate(Screen.foodSearch("breakfast")) }, onDelete = ::deleteEntry)
        MealSection("Bữa trưa", diary?.meals?.lunch ?: emptyList(), onAdd = { nav.navigate(Screen.foodSearch("lunch")) }, onDelete = ::deleteEntry)
        MealSection("Bữa tối", diary?.meals?.dinner ?: emptyList(), onAdd = { nav.navigate(Screen.foodSearch("dinner")) }, onDelete = ::deleteEntry)
        MealSection("Bữa phụ", diary?.meals?.snack ?: emptyList(), onAdd = { nav.navigate(Screen.foodSearch("snack")) }, onDelete = ::deleteEntry)

        NTCard(Modifier.padding(bottom = 24.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TỔNG CỘNG", fontSize = 12.sp, color = NTColors.Sub, fontWeight = FontWeight.SemiBold)
                Text("${total.toInt()} kcal", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = NTColors.Green)
            }
        }
    }
}

@Composable
private fun MealSection(title: String, items: List<MealEntry>, onAdd: () -> Unit, onDelete: (Int) -> Unit) {
    NTCard(Modifier.padding(bottom = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            AddPill(onClick = onAdd)
        }
        Spacer(Modifier.height(10.dp))
        if (items.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().padding(vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Chưa có món ăn nào cho ${title.lowercase()}", color = NTColors.Sub, fontSize = 13.sp)
            }
        } else {
            items.forEach { entry ->
                Surface(
                    color = androidx.compose.ui.graphics.Color(0xFFF3F4F6),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, fontWeight = FontWeight.SemiBold)
                            Text("Khẩu phần: ${entry.portion}x", color = NTColors.Sub, fontSize = 12.sp)
                        }
                        Text("${entry.calories.toInt()} kcal", color = NTColors.Green, fontWeight = FontWeight.ExtraBold)
                        IconButton(onClick = { onDelete(entry.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Xóa", tint = NTColors.Sub)
                        }
                    }
                }
            }
        }
    }
}
