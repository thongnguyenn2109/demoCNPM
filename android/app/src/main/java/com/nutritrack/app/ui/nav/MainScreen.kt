package com.nutritrack.app.ui.nav

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import com.nutritrack.app.data.SessionManager
import com.nutritrack.app.ui.analytics.AnalyticsScreen
import com.nutritrack.app.ui.diary.DiaryScreen
import com.nutritrack.app.ui.home.HomeScreen
import com.nutritrack.app.ui.profile.ProfileScreen
import com.nutritrack.app.ui.theme.NTColors

private enum class Tab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("Trang chủ", Icons.Filled.Home),
    DIARY("Nhật ký", Icons.Filled.MenuBook),
    ANALYTICS("Phân tích", Icons.Filled.BarChart),
    PROFILE("Hồ sơ", Icons.Filled.Person)
}

/** Màn hình chính chứa thanh điều hướng dưới (bottom nav) — tương đương khung điện thoại trong bản mẫu React. */
@Composable
fun MainScreen(outerNav: NavHostController, onLoggedOut: () -> Unit) {
    val context = LocalContext.current
    val session = remember { SessionManager(context) }
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var userName by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        session.tokenFlow // ensure flow initialized
    }
    LaunchedEffect(Unit) {
        userName = try {
            com.nutritrack.app.data.api.RetrofitClient.get(context).getMe().body()?.user?.name ?: ""
        } catch (e: Exception) { "" }
    }

    Scaffold(
        containerColor = NTColors.Bg,
        bottomBar = {
            NavigationBar(containerColor = androidx.compose.ui.graphics.Color.White) {
                Tab.values().forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = androidx.compose.ui.graphics.Color.White,
                            indicatorColor = NTColors.GreenBtn,
                            selectedTextColor = NTColors.GreenBtn,
                            unselectedIconColor = NTColors.Sub,
                            unselectedTextColor = NTColors.Sub
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                Tab.HOME -> HomeScreen(outerNav, userName.ifBlank { "bạn" }, onGoDiary = { tab = Tab.DIARY })
                Tab.DIARY -> DiaryScreen(outerNav)
                Tab.ANALYTICS -> AnalyticsScreen(outerNav)
                Tab.PROFILE -> ProfileScreen(outerNav, onLoggedOut = onLoggedOut)
            }
        }
    }
}
