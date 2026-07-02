package com.nutritrack.app.ui.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FavoriteBorder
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
import com.nutritrack.app.data.model.Food
import com.nutritrack.app.ui.components.PrimaryButton
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch

/** FR09 - Tìm kiếm thực phẩm; FR10 - Thêm thực phẩm vào nhật ký (kèm nhập thủ công khi không tìm thấy) */
@Composable
fun FoodSearchScreen(nav: NavHostController, mealType: String) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Food>>(emptyList()) }
    var selected by remember { mutableStateOf<Food?>(null) }
    var portion by remember { mutableStateOf("1") }
    var manualMode by remember { mutableStateOf(false) }
    var manualName by remember { mutableStateOf("") }
    var manualCal by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(query) {
        try {
            val resp = api.searchFoods(query.ifBlank { null })
            if (resp.isSuccessful) results = resp.body()?.foods ?: emptyList()
        } catch (_: Exception) { }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text("Thêm vào ${mealLabel(mealType)}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text("Tìm kiếm thực phẩm (VD: cơm, gà, salad...)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = { manualMode = !manualMode }) {
            Text(if (manualMode) "Chọn từ danh sách thực phẩm" else "Không tìm thấy món ăn? Nhập thủ công")
        }

        if (manualMode) {
            OutlinedTextField(value = manualName, onValueChange = { manualName = it }, label = { Text("Tên món ăn") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = manualCal, onValueChange = { manualCal = it }, label = { Text("Lượng calo (kcal)") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            if (error != null) Text(error!!, color = NTColors.Red, fontSize = 13.sp)
            PrimaryButton(text = if (loading) "Đang lưu..." else "Thêm vào nhật ký", enabled = !loading) {
                val cal = manualCal.toDoubleOrNull()
                if (manualName.isBlank() || cal == null) {
                    error = "Vui lòng nhập tên món và lượng calo hợp lệ"
                    return@PrimaryButton
                }
                loading = true
                scope.launch {
                    api.addMealEntry(mapOf("meal_type" to mealType, "name" to manualName, "calories" to cal, "portion" to 1))
                    loading = false
                    nav.popBackStack()
                }
            }
        } else if (selected == null) {
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(results) { food ->
                    Surface(
                        onClick = { selected = food },
                        color = androidx.compose.ui.graphics.Color(0xFFF3F4F6),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    ) {
                        Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(food.name, fontWeight = FontWeight.SemiBold)
                                Text("${food.category ?: ""} · ${food.serving_size ?: ""}", color = NTColors.Sub, fontSize = 12.sp)
                            }
                            Text("${food.calories.toInt()} kcal", color = NTColors.Green, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (results.isEmpty()) {
                    item { Text("Không tìm thấy thực phẩm phù hợp.", color = NTColors.Sub, modifier = Modifier.padding(top = 16.dp)) }
                }
            }
        } else {
            val food = selected!!
            Spacer(Modifier.height(12.dp))
            Text(food.name, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text("${food.calories} kcal / ${food.serving_size}", color = NTColors.Sub)
            Spacer(Modifier.height(8.dp))
            Text("Protein ${food.protein_g}g · Carbs ${food.carbs_g}g · Fat ${food.fat_g}g · Xơ ${food.fiber_g}g", fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = portion, onValueChange = { portion = it },
                label = { Text("Số khẩu phần (VD: 1, 1.5, 2)") },
                modifier = Modifier.fillMaxWidth()
            )
            if (error != null) Text(error!!, color = NTColors.Red, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            PrimaryButton(text = if (loading) "Đang lưu..." else "Thêm vào nhật ký", enabled = !loading) {
                val p = portion.toDoubleOrNull()
                if (p == null || p <= 0) {
                    error = "Khẩu phần không hợp lệ"
                    return@PrimaryButton
                }
                loading = true
                scope.launch {
                    api.addMealEntry(mapOf("meal_type" to mealType, "food_id" to food.id, "portion" to p))
                    loading = false
                    nav.popBackStack()
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                scope.launch { api.addFavorite(mapOf("food_id" to food.id)) }
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.FavoriteBorder, contentDescription = null, tint = NTColors.Red)
                Spacer(Modifier.width(6.dp))
                Text("Thêm vào món ăn yêu thích")
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { selected = null }) { Text("‹ Chọn món khác") }
        }
    }
}

fun mealLabel(mealType: String) = when (mealType) {
    "breakfast" -> "bữa sáng"
    "lunch" -> "bữa trưa"
    "dinner" -> "bữa tối"
    else -> "bữa phụ"
}
