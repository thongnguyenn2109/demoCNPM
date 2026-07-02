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
import com.nutritrack.app.ui.components.ErrorText
import com.nutritrack.app.ui.components.PrimaryButton
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch

/** FR04 - Cập nhật hồ sơ cá nhân */
@Composable
fun EditProfileScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("male") }
    var height by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var activity by remember { mutableStateOf("moderate") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val resp = api.getMe()
        resp.body()?.user?.let { u ->
            name = u.name
            age = u.age?.toString() ?: ""
            gender = u.gender ?: "male"
            height = u.height_cm?.toString() ?: ""
            weight = u.weight_kg?.toString() ?: ""
            activity = u.activity_level ?: "moderate"
        }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text("Chỉnh sửa hồ sơ", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Họ và tên") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Tuổi") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))

        Text("Giới tính", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp))
        Row {
            listOf("male" to "Nam", "female" to "Nữ", "other" to "Khác").forEach { (v, l) ->
                FilterChip(selected = gender == v, onClick = { gender = v }, label = { Text(l) }, modifier = Modifier.padding(end = 8.dp))
            }
        }
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(value = height, onValueChange = { height = it }, label = { Text("Chiều cao (cm)") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Cân nặng (kg)") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))

        Text("Mức độ vận động", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp))
        Column {
            listOf(
                "sedentary" to "Ít vận động (văn phòng)",
                "light" to "Vận động nhẹ (1-3 buổi/tuần)",
                "moderate" to "Vận động vừa (3-5 buổi/tuần)",
                "active" to "Vận động nhiều (6-7 buổi/tuần)",
                "very_active" to "Vận động rất nhiều / lao động chân tay"
            ).forEach { (v, l) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                    RadioButton(selected = activity == v, onClick = { activity = v })
                    Text(l, fontSize = 13.sp)
                }
            }
        }

        ErrorText(error)
        if (success) Text("Đã lưu hồ sơ thành công!", color = NTColors.Green, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
        Spacer(Modifier.height(12.dp))
        PrimaryButton(text = if (loading) "Đang lưu..." else "Lưu hồ sơ", enabled = !loading) {
            val h = height.toDoubleOrNull()
            val w = weight.toDoubleOrNull()
            val a = age.toIntOrNull()
            if (name.isBlank() || h == null || h <= 0 || w == null || w <= 0) {
                error = "Vui lòng nhập đầy đủ họ tên, chiều cao và cân nặng hợp lệ"
                return@PrimaryButton
            }
            error = null; loading = true; success = false
            scope.launch {
                try {
                    val resp = api.updateProfile(
                        mapOf("name" to name, "age" to a, "gender" to gender, "height_cm" to h, "weight_kg" to w, "activity_level" to activity)
                    )
                    if (resp.isSuccessful) success = true
                    else error = "Không thể lưu hồ sơ"
                } catch (e: Exception) {
                    error = "Lỗi kết nối: ${e.message}"
                } finally { loading = false }
            }
        }
        Spacer(Modifier.height(30.dp))
    }
}
