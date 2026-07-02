package com.nutritrack.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nutritrack.app.data.SessionManager
import com.nutritrack.app.data.api.RetrofitClient
import com.nutritrack.app.ui.components.ErrorText
import com.nutritrack.app.ui.components.PrimaryButton
import com.nutritrack.app.ui.theme.NTColors
import kotlinx.coroutines.launch

/** FR02 - Đăng nhập hệ thống */
@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onGoRegister: () -> Unit,
    onGoForgot: () -> Unit
) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val session = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(NTColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("NutriTrack", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = NTColors.Green)
        Text("Đăng nhập để tiếp tục theo dõi dinh dưỡng", color = NTColors.Sub, modifier = Modifier.padding(top = 4.dp, bottom = 28.dp))

        OutlinedTextField(
            value = email, onValueChange = { email = it },
            label = { Text("Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Mật khẩu") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        ErrorText(error)
        Spacer(Modifier.height(8.dp))
        PrimaryButton(text = if (loading) "Đang đăng nhập..." else "Đăng nhập", enabled = !loading) {
            error = null
            loading = true
            scope.launch {
                try {
                    val resp = api.login(mapOf("email" to email, "password" to password))
                    if (resp.isSuccessful && resp.body() != null) {
                        val body = resp.body()!!
                        session.save(body.token, body.user.role, body.user.name, body.user.id)
                        onLoggedIn()
                    } else {
                        error = parseError(resp.errorBody()?.string()) ?: "Đăng nhập thất bại"
                    }
                } catch (e: Exception) {
                    error = "Không kết nối được máy chủ: ${e.message}"
                } finally {
                    loading = false
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onGoForgot) { Text("Quên mật khẩu?") }
        TextButton(onClick = onGoRegister) { Text("Chưa có tài khoản? Đăng ký ngay") }

        Spacer(Modifier.height(20.dp))
        Text(
            "Tài khoản demo: demo@nutritrack.vn / Demo@123\nAdmin: admin@nutritrack.vn / Admin@123\nChuyên gia: expert@nutritrack.vn / Expert@123",
            color = NTColors.Sub, fontSize = 12.sp
        )
    }
}

/** FR01 - Đăng ký tài khoản */
@Composable
fun RegisterScreen(onRegistered: () -> Unit, onGoLogin: () -> Unit) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val session = remember { SessionManager(context) }
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .background(NTColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(28.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Tạo tài khoản", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = NTColors.Green)
        Text("Đăng ký bằng email hoặc số điện thoại", color = NTColors.Sub, modifier = Modifier.padding(top = 4.dp, bottom = 20.dp))

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Họ và tên") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Số điện thoại (tùy chọn)") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it }, label = { Text("Mật khẩu") },
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
        )
        ErrorText(error)
        Spacer(Modifier.height(8.dp))
        PrimaryButton(text = if (loading) "Đang đăng ký..." else "Đăng ký", enabled = !loading) {
            if (name.isBlank() || (email.isBlank() && phone.isBlank()) || password.isBlank()) {
                error = "Vui lòng nhập họ tên, email hoặc SĐT, và mật khẩu"
                return@PrimaryButton
            }
            error = null
            loading = true
            scope.launch {
                try {
                    val resp = api.register(
                        mapOf("name" to name, "email" to email.ifBlank { null }, "phone" to phone.ifBlank { null }, "password" to password)
                    )
                    if (resp.isSuccessful && resp.body() != null) {
                        val body = resp.body()!!
                        session.save(body.token, body.user.role, body.user.name, body.user.id)
                        onRegistered()
                    } else {
                        error = parseError(resp.errorBody()?.string()) ?: "Đăng ký thất bại"
                    }
                } catch (e: Exception) {
                    error = "Không kết nối được máy chủ: ${e.message}"
                } finally {
                    loading = false
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onGoLogin) { Text("Đã có tài khoản? Đăng nhập") }
    }
}

/** FR03 - Quên mật khẩu (gửi OTP + đặt lại mật khẩu) */
@Composable
fun ForgotPasswordScreen(onDone: () -> Unit, onGoLogin: () -> Unit) {
    val context = LocalContext.current
    val api = remember { RetrofitClient.get(context) }
    val scope = rememberCoroutineScope()

    var step by remember { mutableStateOf(1) }
    var email by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var demoOtp by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().background(NTColors.Bg).verticalScroll(rememberScrollState()).padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Quên mật khẩu", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = NTColors.Green)
        Text("Bước ${step}/2", color = NTColors.Sub, modifier = Modifier.padding(top = 4.dp, bottom = 20.dp))

        if (step == 1) {
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email đã đăng ký") }, modifier = Modifier.fillMaxWidth())
            ErrorText(error)
            Spacer(Modifier.height(10.dp))
            PrimaryButton(text = if (loading) "Đang gửi..." else "Gửi mã OTP", enabled = !loading) {
                error = null; loading = true
                scope.launch {
                    try {
                        val resp = api.forgotPassword(mapOf("email" to email))
                        if (resp.isSuccessful && resp.body() != null) {
                            demoOtp = resp.body()!!.demo_otp
                            step = 2
                        } else {
                            error = parseError(resp.errorBody()?.string()) ?: "Không gửi được OTP"
                        }
                    } catch (e: Exception) {
                        error = "Không kết nối được máy chủ: ${e.message}"
                    } finally { loading = false }
                }
            }
        } else {
            if (demoOtp != null) {
                Text("(Demo) Mã OTP của bạn là: $demoOtp — trong thực tế mã này sẽ được gửi qua email.", color = NTColors.PeachInk, fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
            }
            OutlinedTextField(value = otp, onValueChange = { otp = it }, label = { Text("Mã OTP") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = newPassword, onValueChange = { newPassword = it }, label = { Text("Mật khẩu mới") },
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
            )
            ErrorText(error)
            success?.let { Text(it, color = NTColors.Green, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp)) }
            Spacer(Modifier.height(10.dp))
            PrimaryButton(text = if (loading) "Đang xử lý..." else "Đặt lại mật khẩu", enabled = !loading) {
                error = null; loading = true
                scope.launch {
                    try {
                        val resp = api.resetPassword(mapOf("email" to email, "otp" to otp, "newPassword" to newPassword))
                        if (resp.isSuccessful) {
                            success = "Đặt lại mật khẩu thành công! Vui lòng đăng nhập lại."
                        } else {
                            error = parseError(resp.errorBody()?.string()) ?: "Đặt lại mật khẩu thất bại"
                        }
                    } catch (e: Exception) {
                        error = "Không kết nối được máy chủ: ${e.message}"
                    } finally { loading = false }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onGoLogin) { Text("Quay lại đăng nhập") }
    }
}

fun parseError(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return try {
        val regex = Regex("\"error\"\\s*:\\s*\"([^\"]+)\"")
        regex.find(raw)?.groupValues?.get(1)
    } catch (e: Exception) {
        null
    }
}

