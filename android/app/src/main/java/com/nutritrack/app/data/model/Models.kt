package com.nutritrack.app.data.model

// Tên trường trùng với JSON (snake_case) trả về từ backend Node.js/Express để Gson
// tự map mà không cần @SerializedName cho từng field.

data class User(
    val id: Int,
    val name: String,
    val email: String?,
    val phone: String?,
    val role: String,
    val age: Int?,
    val gender: String?,
    val height_cm: Double?,
    val weight_kg: Double?,
    val activity_level: String?,
    val locked: Int,
    val created_at: String?
)

data class AuthResponse(val token: String, val user: User)
data class UserResponse(val user: User)
data class MessageResponse(val message: String)
data class ErrorResponse(val error: String)

data class ForgotPasswordResponse(val message: String, val demo_otp: String)

data class BmiResponse(val bmi: Double, val category: String)

data class Goal(
    val id: Int? = null,
    val user_id: Int? = null,
    val goal_type: String,
    val target_weight_kg: Double?,
    val target_date: String?,
    val daily_calorie_target: Int?,
    val protein_target_g: Int?,
    val carbs_target_g: Int?,
    val fat_target_g: Int?,
    val water_target_glasses: Int? = 8
)
data class CalorieCalc(
    val calorie_target: Int,
    val protein_g: Int,
    val carbs_g: Int,
    val fat_g: Int,
    val bmr: Int,
    val tdee: Int
)
data class GoalResponse(val goal: Goal, val calc: CalorieCalc?)

data class Food(
    val id: Int,
    val name: String,
    val category: String?,
    val calories: Double,
    val protein_g: Double,
    val carbs_g: Double,
    val fat_g: Double,
    val fiber_g: Double,
    val serving_size: String?
)
data class FoodListResponse(val foods: List<Food>, val count: Int)
data class Favorite(
    val id: Int,
    val name: String,
    val category: String?,
    val calories: Double,
    val protein_g: Double,
    val carbs_g: Double,
    val fat_g: Double,
    val fiber_g: Double,
    val serving_size: String?,
    val favorite_id: Int
)
data class FavoritesResponse(val favorites: List<Favorite>)

data class MealEntry(
    val id: Int,
    val user_id: Int,
    val food_id: Int?,
    val date: String,
    val meal_type: String,
    val name: String,
    val portion: Double,
    val calories: Double,
    val protein_g: Double,
    val carbs_g: Double,
    val fat_g: Double,
    val fiber_g: Double
)
data class DiaryMeals(
    val breakfast: List<MealEntry>,
    val lunch: List<MealEntry>,
    val dinner: List<MealEntry>,
    val snack: List<MealEntry>
)
data class DiaryResponse(val date: String, val meals: DiaryMeals)

data class DiaryTotals(
    val calories: Double,
    val protein_g: Double,
    val carbs_g: Double,
    val fat_g: Double,
    val fiber_g: Double
)
data class DiarySummary(
    val date: String,
    val totals: DiaryTotals,
    val calorie_target: Int?,
    val remaining: Int?,
    val over_limit: Boolean,
    val entry_count: Int
)

data class WaterResponse(val date: String, val glasses: Int)
data class WaterHistoryItem(val date: String, val glasses: Int)
data class WaterHistoryResponse(val history: List<WaterHistoryItem>)
data class WaterReminder(
    val user_id: Int? = null,
    val enabled: Int,
    val interval_minutes: Int,
    val start_time: String,
    val end_time: String
)
data class WaterReminderResponse(val reminder: WaterReminder)

data class WeightLogResponse(val date: String, val weight_kg: Double, val updated_existing: Boolean)
data class WeightHistoryItem(val date: String, val weight_kg: Double)
data class WeightHistoryResponse(
    val history: List<WeightHistoryItem>,
    val target_weight_kg: Double?,
    val progress_pct: Int?
)

data class DailyBreakdown(
    val date: String,
    val calories: Double,
    val protein_g: Double,
    val carbs_g: Double,
    val fat_g: Double,
    val fiber_g: Double
)
data class NutritionReport(
    val range: String,
    val start: String,
    val end: String,
    val days_with_data: Int,
    val daily_breakdown: List<DailyBreakdown>,
    val totals: DiaryTotals,
    val daily_average: DiaryTotals,
    val water_total_glasses: Int,
    val weight_history: List<WeightHistoryItem>,
    val message: String? = null
)

data class MenuSuggestionResponse(
    val date: String,
    val remaining_calories: Int,
    val goal_type: String,
    val suggestion: DiaryMeals2
)
data class DiaryMeals2(
    val breakfast: List<Food>,
    val lunch: List<Food>,
    val dinner: List<Food>,
    val snack: List<Food>
)

data class ConsultMessage(
    val id: Int,
    val thread_user_id: Int,
    val sender_id: Int,
    val sender_role: String,
    val message: String,
    val status: String,
    val created_at: String,
    val user_name: String? = null
)
data class ConsultThreadResponse(val thread: List<ConsultMessage>)
data class ConsultAllResponse(val messages: List<ConsultMessage>)

data class AppNotification(
    val id: Int,
    val title: String,
    val message: String,
    val target_user_id: Int?,
    val category: String,
    val created_at: String
)
data class NotificationsResponse(val notifications: List<AppNotification>)

data class AdminUsersResponse(val users: List<User>)
