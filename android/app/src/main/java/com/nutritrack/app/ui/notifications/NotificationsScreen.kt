package com.nutritrack.app.ui.notifications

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
import com.nutritrack.app.WaterReminderWorker
import com.nutritrack.app.data.api.RetrofitClient
import com.nutritrack.app.data.model.AppNotification
import com.nutritrack.app.data.model.WaterReminder
import com.nutritrack.app.ui.components.NTCard
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch

/** FR25 (phía người dùng nhận thông báo) + FR15 - Nhắc nhở uống nước */
@Composable
fun NotificationsScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()

    var notifications by remember { mutableStateOf<List<AppNotification>>(emptyList()) }
    var reminder by remember { mutableStateOf<WaterReminder?>(null) }
    var intervalText by remember { mutableStateOf("120") }

    LaunchedEffect(Unit) {
        val n = api.getNotifications()
        if (n.isSuccessful) notifications = n.body()?.notifications ?: emptyList()
        val r = api.getWaterReminder()
        r.body()?.reminder?.let { reminder = it; intervalText = it.interval_minutes.toString() }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text("Thông báo", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        NTCard(Modifier.padding(bottom = 16.dp)) {
            Text("Nhắc nhở uống nước", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Bật nhắc nhở", fontSize = 14.sp)
                Switch(
                    checked = reminder?.enabled == 1,
                    onCheckedChange = { checked ->
                        scope.launch {
                            val interval = intervalText.toIntOrNull() ?: 120
                            val resp = api.setWaterReminder(mapOf("enabled" to checked, "interval_minutes" to interval, "start_time" to "08:00", "end_time" to "21:00"))
                            reminder = resp.body()?.reminder
                            if (checked) WaterReminderWorker.schedule(context, interval) else WaterReminderWorker.cancel(context)
                        }
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = intervalText, onValueChange = { intervalText = it },
                    label = { Text("Khoảng cách (phút)") }, modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    scope.launch {
                        val interval = intervalText.toIntOrNull() ?: 120
                        val resp = api.setWaterReminder(mapOf("enabled" to (reminder?.enabled == 1), "interval_minutes" to interval, "start_time" to "08:00", "end_time" to "21:00"))
                        reminder = resp.body()?.reminder
                        if (reminder?.enabled == 1) WaterReminderWorker.schedule(context, interval)
                    }
                }) { Text("Lưu") }
            }
        }

        Text("Thông báo hệ thống", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
        if (notifications.isEmpty()) {
            Text("Chưa có thông báo nào", color = NTColors.Sub)
        } else {
            notifications.forEach { n ->
                Surface(color = androidx.compose.ui.graphics.Color(0xFFF3F4F6), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(n.title, fontWeight = FontWeight.Bold)
                        Text(n.message, fontSize = 13.sp, color = NTColors.Sub, modifier = Modifier.padding(top = 4.dp))
                        Text(n.created_at, fontSize = 11.sp, color = NTColors.Sub, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(30.dp))
    }
}
