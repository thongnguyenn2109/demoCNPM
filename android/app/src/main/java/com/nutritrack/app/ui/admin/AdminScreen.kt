package com.nutritrack.app.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.nutritrack.app.data.SessionManager
import com.nutritrack.app.data.api.RetrofitClient
import com.nutritrack.app.data.model.*
import com.nutritrack.app.ui.components.PrimaryButton
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch

/** FR23 - Quản lý CSDL thực phẩm; FR24 - Quản lý người dùng; FR25 - Quản lý thông báo; + hộp thư tư vấn cho chuyên gia */
@Composable
fun AdminScreen(nav: NavHostController) {
    val context = LocalContext.current
    val session = remember { SessionManager(context) }
    var role by remember { mutableStateOf("admin") }
    LaunchedEffect(Unit) { role = session.currentRole() ?: "admin" }

    val tabs = if (role == "admin")
        listOf("Người dùng", "Thực phẩm", "Thông báo", "Tư vấn")
    else
        listOf("Tư vấn")
    var tabIndex by remember { mutableStateOf(0) }

    Column(Modifier.fillMaxSize().background(NTColors.Bg)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text(if (role == "admin") "Quản trị hệ thống" else "Hộp thư tư vấn", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
        ScrollableTabRow(selectedTabIndex = tabIndex) {
            tabs.forEachIndexed { i, t ->
                Tab(selected = tabIndex == i, onClick = { tabIndex = i }, text = { Text(t) })
            }
        }
        Box(Modifier.weight(1f)) {
            if (role == "admin") {
                when (tabIndex) {
                    0 -> AdminUsersTab()
                    1 -> AdminFoodsTab()
                    2 -> AdminNotificationsTab()
                    3 -> AdminConsultTab()
                }
            } else {
                AdminConsultTab()
            }
        }
    }
}

@Composable
private fun AdminUsersTab() {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()
    var users by remember { mutableStateOf<List<User>>(emptyList()) }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(refreshKey) {
        val resp = api.adminGetUsers()
        if (resp.isSuccessful) users = resp.body()?.users ?: emptyList()
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        items(users) { u ->
            Surface(color = androidx.compose.ui.graphics.Color(0xFFF3F4F6), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(u.name, fontWeight = FontWeight.SemiBold)
                        Text("${u.email ?: u.phone ?: ""} · ${u.role}", fontSize = 12.sp, color = NTColors.Sub)
                        if (u.locked == 1) Text("Đã khóa", fontSize = 11.sp, color = NTColors.Red, fontWeight = FontWeight.Bold)
                    }
                    if (u.role == "user") {
                        Button(
                            onClick = {
                                scope.launch {
                                    if (u.locked == 1) api.adminUnlockUser(u.id) else api.adminLockUser(u.id)
                                    refreshKey++
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (u.locked == 1) NTColors.GreenBtn else NTColors.Red)
                        ) { Text(if (u.locked == 1) "Mở khóa" else "Khóa") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminFoodsTab() {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()
    var foods by remember { mutableStateOf<List<Food>>(emptyList()) }
    var refreshKey by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }

    LaunchedEffect(refreshKey) {
        val resp = api.searchFoods(null)
        if (resp.isSuccessful) foods = resp.body()?.foods ?: emptyList()
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("Thêm thực phẩm mới", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên món ăn") }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.padding(top = 6.dp)) {
                OutlinedTextField(value = calories, onValueChange = { calories = it }, label = { Text("Calo") }, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                OutlinedTextField(value = protein, onValueChange = { protein = it }, label = { Text("Protein") }, modifier = Modifier.weight(1f))
            }
            Row(Modifier.padding(top = 6.dp)) {
                OutlinedTextField(value = carbs, onValueChange = { carbs = it }, label = { Text("Carbs") }, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                OutlinedTextField(value = fat, onValueChange = { fat = it }, label = { Text("Fat") }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton(text = "Thêm thực phẩm") {
                val cal = calories.toDoubleOrNull()
                if (name.isBlank() || cal == null) return@PrimaryButton
                scope.launch {
                    api.createFood(
                        mapOf(
                            "name" to name, "calories" to cal,
                            "protein_g" to (protein.toDoubleOrNull() ?: 0.0),
                            "carbs_g" to (carbs.toDoubleOrNull() ?: 0.0),
                            "fat_g" to (fat.toDoubleOrNull() ?: 0.0)
                        )
                    )
                    name = ""; calories = ""; protein = ""; carbs = ""; fat = ""
                    refreshKey++
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Danh sách thực phẩm (${foods.size})", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
        }
        items(foods) { f ->
            Surface(color = androidx.compose.ui.graphics.Color(0xFFF3F4F6), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(f.name, fontWeight = FontWeight.SemiBold)
                        Text("${f.calories.toInt()} kcal", fontSize = 12.sp, color = NTColors.Sub)
                    }
                    IconButton(onClick = { scope.launch { api.deleteFood(f.id); refreshKey++ } }) {
                        Icon(Icons.Filled.Close, contentDescription = "Xóa", tint = NTColors.Red)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminNotificationsTab() {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()
    var notifications by remember { mutableStateOf<List<AppNotification>>(emptyList()) }
    var refreshKey by remember { mutableStateOf(0) }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    LaunchedEffect(refreshKey) {
        val resp = api.adminGetNotifications()
        if (resp.isSuccessful) notifications = resp.body()?.notifications ?: emptyList()
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("Gửi thông báo hệ thống mới", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tiêu đề") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Nội dung") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            PrimaryButton(text = "Gửi thông báo (toàn hệ thống)") {
                if (title.isBlank() || message.isBlank()) return@PrimaryButton
                scope.launch {
                    api.adminCreateNotification(mapOf("title" to title, "message" to message, "category" to "system"))
                    title = ""; message = ""
                    refreshKey++
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Đã gửi (${notifications.size})", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
        }
        items(notifications) { n ->
            Surface(color = androidx.compose.ui.graphics.Color(0xFFF3F4F6), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(n.title, fontWeight = FontWeight.SemiBold)
                        Text(n.message, fontSize = 12.sp, color = NTColors.Sub)
                    }
                    IconButton(onClick = { scope.launch { api.adminDeleteNotification(n.id); refreshKey++ } }) {
                        Icon(Icons.Filled.Close, contentDescription = "Xóa", tint = NTColors.Red)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminConsultTab() {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()
    var threads by remember { mutableStateOf<List<ConsultMessage>>(emptyList()) }
    var selectedUserId by remember { mutableStateOf<Int?>(null) }
    var thread by remember { mutableStateOf<List<ConsultMessage>>(emptyList()) }
    var reply by remember { mutableStateOf("") }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(refreshKey) {
        val resp = api.getAllConsultThreads()
        if (resp.isSuccessful) threads = resp.body()?.messages ?: emptyList()
    }
    LaunchedEffect(selectedUserId, refreshKey) {
        selectedUserId?.let {
            val resp = api.getConsultThread(it)
            if (resp.isSuccessful) thread = resp.body()?.thread ?: emptyList()
        }
    }

    if (selectedUserId == null) {
        val grouped = threads.groupBy { it.thread_user_id }
        LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
            if (grouped.isEmpty()) item { Text("Chưa có yêu cầu tư vấn nào", color = NTColors.Sub) }
            items(grouped.entries.toList()) { (userId, msgs) ->
                val last = msgs.maxByOrNull { it.created_at }
                Surface(
                    onClick = { selectedUserId = userId },
                    color = androidx.compose.ui.graphics.Color(0xFFF3F4F6),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(last?.user_name ?: "Người dùng #$userId", fontWeight = FontWeight.Bold)
                        Text(last?.message ?: "", fontSize = 13.sp, color = NTColors.Sub, maxLines = 2)
                        Text(if (msgs.any { it.status == "pending" }) "Đang chờ trả lời" else "Đã trả lời", fontSize = 11.sp, color = if (msgs.any { it.status == "pending" }) NTColors.Red else NTColors.Green)
                    }
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            TextButton(onClick = { selectedUserId = null }) { Text("‹ Quay lại danh sách") }
            LazyColumn(Modifier.weight(1f)) {
                items(thread) { m ->
                    Text(
                        "${if (m.sender_role == "expert") "Chuyên gia" else "Người dùng"}: ${m.message}",
                        modifier = Modifier.padding(vertical = 4.dp),
                        fontSize = 13.sp,
                        fontWeight = if (m.sender_role == "expert") FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                OutlinedTextField(value = reply, onValueChange = { reply = it }, placeholder = { Text("Nhập câu trả lời...") }, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    if (reply.isBlank()) return@Button
                    scope.launch {
                        api.replyConsult(selectedUserId!!, mapOf("message" to reply))
                        reply = ""
                        refreshKey++
                    }
                }) { Text("Gửi") }
            }
        }
    }
}
