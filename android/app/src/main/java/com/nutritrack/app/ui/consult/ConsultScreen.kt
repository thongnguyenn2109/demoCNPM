package com.nutritrack.app.ui.consult

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.nutritrack.app.data.SessionManager
import com.nutritrack.app.data.api.RetrofitClient
import com.nutritrack.app.data.model.ConsultMessage
import com.nutritrack.app.ui.components.ErrorText
import com.nutritrack.app.ui.components.PrimaryButton
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch

/** FR22 - Tư vấn từ chuyên gia (phía người dùng: gửi câu hỏi + xem trả lời) */
@Composable
fun ConsultScreen(nav: NavHostController) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val session = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()

    var role by remember { mutableStateOf("user") }
    var thread by remember { mutableStateOf<List<ConsultMessage>>(emptyList()) }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) { role = session.currentRole() ?: "user" }
    LaunchedEffect(refreshKey) {
        try {
            val resp = api.getMyConsultThread()
            if (resp.isSuccessful) thread = resp.body()?.thread ?: emptyList()
        } catch (_: Exception) { }
    }

    Column(Modifier.fillMaxSize().background(NTColors.Bg).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = null) }
            Text("Tư vấn từ chuyên gia", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }

        LazyColumn(Modifier.weight(1f)) {
            items(thread) { m -> ConsultBubble(m) }
            if (thread.isEmpty()) {
                item { Text("Chưa có nội dung tư vấn. Hãy gửi câu hỏi hoặc thông tin dinh dưỡng cho chuyên gia bên dưới.", color = NTColors.Sub, modifier = Modifier.padding(top = 12.dp)) }
            }
        }

        ErrorText(error)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = message, onValueChange = { message = it },
                placeholder = { Text("Nhập nội dung cần tư vấn...") },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                if (message.isBlank()) { error = "Vui lòng nhập nội dung"; return@Button }
                error = null; loading = true
                scope.launch {
                    api.sendConsultMessage(mapOf("message" to message))
                    message = ""
                    loading = false
                    refreshKey++
                }
            }, enabled = !loading) { Text("Gửi") }
        }
    }
}

@Composable
private fun ConsultBubble(m: ConsultMessage) {
    val isUser = m.sender_role == "user"
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        Surface(
            color = if (isUser) NTColors.GreenBtn else androidx.compose.ui.graphics.Color(0xFFEDEDED),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.padding(12.dp).widthIn(max = 260.dp)) {
                if (!isUser) Text("Chuyên gia", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NTColors.Green)
                Text(m.message, color = if (isUser) androidx.compose.ui.graphics.Color.White else NTColors.Ink, fontSize = 14.sp)
            }
        }
    }
}
