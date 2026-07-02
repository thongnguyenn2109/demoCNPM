package com.nutritrack.app.ui.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.nutritrack.app.data.model.Food
import com.nutritrack.app.data.model.MenuSuggestionResponse
import com.nutritrack.app.ui.theme.NTColors

/** FR18 - Gợi ý thực đơn */
@Composable
fun MenuSuggestionScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    var suggestion by remember { mutableStateOf<MenuSuggestionResponse?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val resp = api.getMenuSuggestion(null)
            if (resp.isSuccessful) suggestion = resp.body()
            else error = "Vui lòng thiết lập mục tiêu sức khỏe trước để nhận gợi ý"
        } catch (e: Exception) {
            error = "Lỗi kết nối: ${e.message}"
        }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text("Gợi ý thực đơn", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        if (error != null) {
            Text(error!!, color = NTColors.Red)
        } else if (suggestion != null) {
            val s = suggestion!!
            Text("Calo còn lại hôm nay: ${s.remaining_calories} kcal", color = NTColors.Green, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
            MenuSection("Bữa sáng", s.suggestion.breakfast)
            MenuSection("Bữa trưa", s.suggestion.lunch)
            MenuSection("Bữa tối", s.suggestion.dinner)
            MenuSection("Bữa phụ", s.suggestion.snack)
        } else {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun MenuSection(title: String, foods: List<Food>) {
    Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
    if (foods.isEmpty()) {
        Text("Không có gợi ý phù hợp", color = NTColors.Sub, fontSize = 13.sp, modifier = Modifier.padding(bottom = 16.dp))
    } else {
        foods.forEach { f ->
            Surface(color = androidx.compose.ui.graphics.Color(0xFFF3F4F6), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(f.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("${f.calories.toInt()} kcal", color = NTColors.Green, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
