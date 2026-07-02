package com.nutritrack.app.ui.profile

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
import com.nutritrack.app.data.model.Goal
import com.nutritrack.app.ui.components.ErrorText
import com.nutritrack.app.ui.components.NTCard
import com.nutritrack.app.ui.components.PrimaryButton
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch

private val GOAL_TYPES = listOf(
    "lose" to "Giảm cân",
    "gain" to "Tăng cân",
    "maintain" to "Duy trì cân nặng",
    "improve" to "Cải thiện sức khỏe"
)

/** FR05 - Thiết lập mục tiêu sức khỏe; FR07 - Gợi ý nhu cầu calo hằng ngày */
@Composable
fun GoalScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()

    var currentGoal by remember { mutableStateOf<Goal?>(null) }
    var goalType by remember { mutableStateOf("lose") }
    var targetWeight by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val resp = api.getGoal()
        resp.body()?.goal?.let {
            currentGoal = it
            goalType = it.goal_type
            targetWeight = it.target_weight_kg?.toString() ?: ""
            targetDate = it.target_date ?: ""
        }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text("Mục tiêu sức khỏe", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        currentGoal?.let { g ->
            NTCard(Modifier.padding(bottom = 16.dp)) {
                Text("Mục tiêu hiện tại: ${GOAL_TYPES.toMap()[g.goal_type]}", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("Calo/ngày khuyến nghị: ${g.daily_calorie_target ?: "-"} kcal", color = NTColors.Green, fontWeight = FontWeight.Bold)
                Text("Protein: ${g.protein_target_g ?: "-"}g · Carbs: ${g.carbs_target_g ?: "-"}g · Fat: ${g.fat_target_g ?: "-"}g", fontSize = 13.sp, color = NTColors.Sub)
            }
        }

        Text("Chọn mục tiêu mới", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
        Column {
            GOAL_TYPES.forEach { (v, l) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = goalType == v, onClick = { goalType = v })
                    Text(l)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = targetWeight, onValueChange = { targetWeight = it }, label = { Text("Cân nặng mục tiêu (kg, tùy chọn)") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = targetDate, onValueChange = { targetDate = it }, label = { Text("Ngày mục tiêu (YYYY-MM-DD, tùy chọn)") }, modifier = Modifier.fillMaxWidth())

        ErrorText(error)
        Spacer(Modifier.height(12.dp))
        PrimaryButton(text = if (loading) "Đang lưu..." else "Lưu mục tiêu", enabled = !loading) {
            error = null; loading = true
            scope.launch {
                try {
                    val resp = api.setGoal(
                        mapOf(
                            "goal_type" to goalType,
                            "target_weight_kg" to targetWeight.toDoubleOrNull(),
                            "target_date" to targetDate.ifBlank { null }
                        )
                    )
                    if (resp.isSuccessful) {
                        currentGoal = resp.body()?.goal
                    } else {
                        error = com.nutritrack.app.ui.auth.parseError(resp.errorBody()?.string()) ?: "Không thể lưu mục tiêu. Hãy cập nhật hồ sơ cá nhân trước."
                    }
                } catch (e: Exception) {
                    error = "Lỗi kết nối: ${e.message}"
                } finally { loading = false }
            }
        }
        Spacer(Modifier.height(30.dp))
    }
}
