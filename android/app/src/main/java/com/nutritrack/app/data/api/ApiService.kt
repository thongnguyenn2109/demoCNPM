package com.nutritrack.app.data.api

import com.nutritrack.app.data.model.*
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // ---------- Auth (FR01-FR03) ----------
    @POST("api/auth/register")
    suspend fun register(@Body body: Map<String, String?>): Response<AuthResponse>

    @POST("api/auth/login")
    suspend fun login(@Body body: Map<String, String?>): Response<AuthResponse>

    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(@Body body: Map<String, String>): Response<ForgotPasswordResponse>

    @POST("api/auth/reset-password")
    suspend fun resetPassword(@Body body: Map<String, String>): Response<MessageResponse>

    // ---------- Profile / Goal / BMI (FR04-FR07) ----------
    @GET("api/users/me")
    suspend fun getMe(): Response<UserResponse>

    @PUT("api/users/me")
    suspend fun updateProfile(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<UserResponse>

    @GET("api/users/me/bmi")
    suspend fun getBmi(): Response<BmiResponse>

    @PUT("api/users/me/goal")
    suspend fun setGoal(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<GoalResponse>

    @GET("api/users/me/goal")
    suspend fun getGoal(): Response<GoalResponse>

    @GET("api/users/me/calorie-suggestion")
    suspend fun getCalorieSuggestion(): Response<CalorieCalc>

    // ---------- Foods / Favorites (FR09, FR19, FR23) ----------
    @GET("api/foods")
    suspend fun searchFoods(@Query("q") query: String?): Response<FoodListResponse>

    @POST("api/foods")
    suspend fun createFood(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, Food>>

    @PUT("api/foods/{id}")
    suspend fun updateFood(@Path("id") id: Int, @Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, Food>>

    @DELETE("api/foods/{id}")
    suspend fun deleteFood(@Path("id") id: Int): Response<MessageResponse>

    @GET("api/foods/me/favorites")
    suspend fun getFavorites(): Response<FavoritesResponse>

    @POST("api/foods/me/favorites")
    suspend fun addFavorite(@Body body: Map<String, Int>): Response<MessageResponse>

    @DELETE("api/foods/me/favorites/{foodId}")
    suspend fun removeFavorite(@Path("foodId") foodId: Int): Response<MessageResponse>

    // ---------- Diary (FR08, FR10-FR13) ----------
    @GET("api/diary")
    suspend fun getDiary(@Query("date") date: String): Response<DiaryResponse>

    @GET("api/diary/summary")
    suspend fun getDiarySummary(@Query("date") date: String): Response<DiarySummary>

    @POST("api/diary")
    suspend fun addMealEntry(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<Map<String, MealEntry>>

    @DELETE("api/diary/{id}")
    suspend fun deleteMealEntry(@Path("id") id: Int): Response<MessageResponse>

    // ---------- Water (FR14-FR15) ----------
    @POST("api/water")
    suspend fun logWater(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<WaterResponse>

    @GET("api/water")
    suspend fun getWater(@Query("date") date: String): Response<WaterResponse>

    @GET("api/water/history")
    suspend fun getWaterHistory(@Query("days") days: Int): Response<WaterHistoryResponse>

    @GET("api/water/reminder")
    suspend fun getWaterReminder(): Response<WaterReminderResponse>

    @PUT("api/water/reminder")
    suspend fun setWaterReminder(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<WaterReminderResponse>

    // ---------- Weight (FR16-FR17) ----------
    @POST("api/weight")
    suspend fun logWeight(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<WeightLogResponse>

    @GET("api/weight/history")
    suspend fun getWeightHistory(@Query("range") range: String): Response<WeightHistoryResponse>

    // ---------- Reports / Menu suggestion (FR18, FR20-FR21) ----------
    @GET("api/reports")
    suspend fun getReport(@Query("range") range: String, @Query("date") date: String?): Response<NutritionReport>

    @GET("api/reports/menu-suggestion")
    suspend fun getMenuSuggestion(@Query("date") date: String?): Response<MenuSuggestionResponse>

    @Streaming
    @GET("api/reports/export")
    suspend fun exportReport(
        @Query("range") range: String,
        @Query("format") format: String
    ): Response<ResponseBody>

    // ---------- Consult (FR22) ----------
    @POST("api/consult")
    suspend fun sendConsultMessage(@Body body: Map<String, String>): Response<Map<String, ConsultMessage>>

    @GET("api/consult")
    suspend fun getMyConsultThread(): Response<ConsultThreadResponse>

    @GET("api/consult/all")
    suspend fun getAllConsultThreads(): Response<ConsultAllResponse>

    @GET("api/consult/thread/{userId}")
    suspend fun getConsultThread(@Path("userId") userId: Int): Response<ConsultThreadResponse>

    @POST("api/consult/thread/{userId}/reply")
    suspend fun replyConsult(@Path("userId") userId: Int, @Body body: Map<String, String>): Response<Map<String, ConsultMessage>>

    // ---------- Notifications (FR25) ----------
    @GET("api/notifications")
    suspend fun getNotifications(): Response<NotificationsResponse>

    // ---------- Admin (FR23-FR25) ----------
    @GET("api/admin/users")
    suspend fun adminGetUsers(): Response<AdminUsersResponse>

    @PUT("api/admin/users/{id}/lock")
    suspend fun adminLockUser(@Path("id") id: Int): Response<MessageResponse>

    @PUT("api/admin/users/{id}/unlock")
    suspend fun adminUnlockUser(@Path("id") id: Int): Response<MessageResponse>

    @POST("api/admin/notifications")
    suspend fun adminCreateNotification(@Body body: Map<String, String?>): Response<Map<String, AppNotification>>

    @GET("api/admin/notifications")
    suspend fun adminGetNotifications(): Response<NotificationsResponse>

    @DELETE("api/admin/notifications/{id}")
    suspend fun adminDeleteNotification(@Path("id") id: Int): Response<MessageResponse>
}
