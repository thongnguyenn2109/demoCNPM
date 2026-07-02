package com.nutritrack.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.nutritrack.app.data.SessionManager
import com.nutritrack.app.data.api.RetrofitClient
import com.nutritrack.app.data.model.User
import com.nutritrack.app.ui.components.NTCard
import com.nutritrack.app.ui.components.NTTopBar
import com.nutritrack.app.ui.nav.Screen
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(nav: NavHostController, onLoggedOut: () -> Unit) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val session = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()
    var user by remember { mutableStateOf<User?>(null) }

    LaunchedEffect(Unit) {
        try {
            val resp = api.getMe()
            if (resp.isSuccessful) user = resp.body()?.user
        } catch (_: Exception) { }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        NTTopBar()

        Column(Modifier.fillMaxWidth().padding(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(96.dp).clip(CircleShape).background(NTColors.Green),
                contentAlignment = Alignment.Center
            ) {
                Text("👤", fontSize = 40.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text(user?.name ?: "...", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(roleLabel(user?.role), color = NTColors.Sub, fontSize = 13.sp)
        }

        SectionLink(icon = Icons.Filled.MonitorWeight, label = "Chỉ số BMI") { nav.navigate(Screen.BMI) }
        SectionLink(icon = Icons.Filled.Flag, label = "Mục tiêu sức khỏe & Calo") { nav.navigate(Screen.GOAL) }
        SectionLink(icon = Icons.Filled.ShowChart, label = "Ghi nhận / theo dõi cân nặng") { nav.navigate(Screen.WEIGHT) }
        SectionLink(icon = Icons.Filled.Edit, label = "Chỉnh sửa hồ sơ cá nhân") { nav.navigate(Screen.EDIT_PROFILE) }
        SectionLink(icon = Icons.Filled.RestaurantMenu, label = "Gợi ý thực đơn") { nav.navigate(Screen.MENU_SUGGESTION) }
        SectionLink(icon = Icons.Filled.Assessment, label = "Báo cáo dinh dưỡng & Xuất file") { nav.navigate(Screen.REPORT) }
        SectionLink(icon = Icons.Filled.MedicalServices, label = "Tư vấn từ chuyên gia") { nav.navigate(Screen.CONSULT) }
        SectionLink(icon = Icons.Filled.Notifications, label = "Thông báo") { nav.navigate(Screen.NOTIFICATIONS) }

        if (user?.role == "admin") {
            SectionLink(icon = Icons.Filled.AdminPanelSettings, label = "Trang quản trị hệ thống") { nav.navigate(Screen.ADMIN) }
        }
        if (user?.role == "expert") {
            SectionLink(icon = Icons.Filled.SupportAgent, label = "Hộp thư tư vấn (chuyên gia)") { nav.navigate(Screen.ADMIN) }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                scope.launch {
                    session.clear()
                    onLoggedOut()
                }
            },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = NTColors.Red),
            modifier = Modifier.fillMaxWidth().padding(bottom = 30.dp)
        ) {
            Icon(Icons.Filled.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Đăng xuất")
        }
    }
}

fun roleLabel(role: String?) = when (role) {
    "admin" -> "Quản trị viên"
    "expert" -> "Chuyên gia dinh dưỡng"
    else -> "Thành viên"
}

@Composable
private fun SectionLink(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    NTCard(Modifier.padding(bottom = 10.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = NTColors.Green)
                Spacer(Modifier.width(12.dp))
                Text(label, fontWeight = FontWeight.SemiBold)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = NTColors.Sub)
        }
    }
}

