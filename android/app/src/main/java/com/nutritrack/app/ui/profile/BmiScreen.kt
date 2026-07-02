package com.nutritrack.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import com.nutritrack.app.data.model.BmiResponse
import com.nutritrack.app.ui.components.NTCard
import com.nutritrack.app.ui.nav.Screen
import com.nutritrack.app.ui.theme.NTColors

/** FR06 - Tính toán chỉ số BMI */
@Composable
fun BmiScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    var bmi by remember { mutableStateOf<BmiResponse?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val resp = api.getBmi()
            if (resp.isSuccessful) bmi = resp.body()
            else error = "Vui lòng cập nhật chiều cao và cân nặng trong hồ sơ trước"
        } catch (e: Exception) {
            error = "Lỗi kết nối: ${e.message}"
        }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text("Chỉ số BMI", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        if (error != null) {
            Text(error!!, color = NTColors.Red)
            Spacer(Modifier.height(10.dp))
            Button(onClick = { nav.navigate(Screen.EDIT_PROFILE) }) { Text("Đi tới chỉnh sửa hồ sơ") }
        } else if (bmi != null) {
            NTCard {
                Text("Chỉ số BMI của bạn", color = NTColors.Sub)
                Text("${bmi!!.bmi}", fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = NTColors.Green)
                Spacer(Modifier.height(6.dp))
                Surface(color = NTColors.Peach, shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp)) {
                    Text(bmi!!.category, color = NTColors.PeachInk, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("Phân loại BMI (WHO - người châu Á):", fontWeight = FontWeight.SemiBold)
                Text("• Dưới 18.5: Thiếu cân", fontSize = 13.sp, color = NTColors.Sub)
                Text("• 18.5 - 22.9: Bình thường", fontSize = 13.sp, color = NTColors.Sub)
                Text("• 23 - 24.9: Thừa cân", fontSize = 13.sp, color = NTColors.Sub)
                Text("• 25 - 29.9: Béo phì độ I", fontSize = 13.sp, color = NTColors.Sub)
                Text("• Từ 30 trở lên: Béo phì độ II trở lên", fontSize = 13.sp, color = NTColors.Sub)
            }
        } else {
            CircularProgressIndicator()
        }
    }
}
