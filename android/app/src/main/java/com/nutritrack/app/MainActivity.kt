package com.nutritrack.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nutritrack.app.data.SessionManager
import com.nutritrack.app.ui.admin.AdminScreen
import com.nutritrack.app.ui.analytics.AnalyticsScreen
import com.nutritrack.app.ui.analytics.ReportScreen
import com.nutritrack.app.ui.auth.ForgotPasswordScreen
import com.nutritrack.app.ui.auth.LoginScreen
import com.nutritrack.app.ui.auth.RegisterScreen
import com.nutritrack.app.ui.consult.ConsultScreen
import com.nutritrack.app.ui.diary.FavoritesScreen
import com.nutritrack.app.ui.diary.FoodSearchScreen
import com.nutritrack.app.ui.diary.MenuSuggestionScreen
import com.nutritrack.app.ui.nav.MainScreen
import com.nutritrack.app.ui.nav.Screen
import com.nutritrack.app.ui.notifications.NotificationsScreen
import com.nutritrack.app.ui.profile.BmiScreen
import com.nutritrack.app.ui.profile.EditProfileScreen
import com.nutritrack.app.ui.profile.GoalScreen
import com.nutritrack.app.ui.profile.WeightScreen
import com.nutritrack.app.ui.theme.NutriTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NutriTrackTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val session = remember { SessionManager(context) }
    val navController = rememberNavController()

    var startDestination by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val token = session.currentToken()
        startDestination = if (token.isNullOrBlank()) Screen.LOGIN else Screen.MAIN
    }

    val destination = startDestination
    if (destination == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    NavHost(navController = navController, startDestination = destination) {
        composable(Screen.LOGIN) {
            LoginScreen(
                onLoggedIn = { navController.navigate(Screen.MAIN) { popUpTo(0) } },
                onGoRegister = { navController.navigate(Screen.REGISTER) },
                onGoForgot = { navController.navigate(Screen.FORGOT) }
            )
        }
        composable(Screen.REGISTER) {
            RegisterScreen(
                onRegistered = { navController.navigate(Screen.MAIN) { popUpTo(0) } },
                onGoLogin = { navController.popBackStack() }
            )
        }
        composable(Screen.FORGOT) {
            ForgotPasswordScreen(
                onDone = { navController.popBackStack() },
                onGoLogin = { navController.popBackStack() }
            )
        }
        composable(Screen.MAIN) {
            MainScreen(
                outerNav = navController,
                onLoggedOut = { navController.navigate(Screen.LOGIN) { popUpTo(0) } }
            )
        }
        composable(
            Screen.FOOD_SEARCH,
            arguments = listOf(navArgument("mealType") { type = NavType.StringType })
        ) { backStackEntry ->
            val mealType = backStackEntry.arguments?.getString("mealType") ?: "breakfast"
            FoodSearchScreen(navController, mealType)
        }
        composable(Screen.FAVORITES) { FavoritesScreen(navController) }
        composable(Screen.BMI) { BmiScreen(navController) }
        composable(Screen.GOAL) { GoalScreen(navController) }
        composable(Screen.WEIGHT) { WeightScreen(navController) }
        composable(Screen.EDIT_PROFILE) { EditProfileScreen(navController) }
        composable(Screen.REPORT) { ReportScreen(navController) }
        composable(Screen.MENU_SUGGESTION) { MenuSuggestionScreen(navController) }
        composable(Screen.CONSULT) { ConsultScreen(navController) }
        composable(Screen.NOTIFICATIONS) { NotificationsScreen(navController) }
        composable(Screen.ADMIN) { AdminScreen(navController) }
    }
}
