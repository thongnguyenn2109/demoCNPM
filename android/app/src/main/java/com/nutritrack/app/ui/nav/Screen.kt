package com.nutritrack.app.ui.nav

object Screen {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT = "forgot"
    const val MAIN = "main"

    const val FOOD_SEARCH = "food_search/{mealType}"
    fun foodSearch(mealType: String) = "food_search/$mealType"

    const val FAVORITES = "favorites"
    const val BMI = "bmi"
    const val GOAL = "goal"
    const val WEIGHT = "weight"
    const val EDIT_PROFILE = "edit_profile"
    const val REPORT = "report"
    const val MENU_SUGGESTION = "menu_suggestion"
    const val CONSULT = "consult"
    const val NOTIFICATIONS = "notifications"
    const val ADMIN = "admin"
}
