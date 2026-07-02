package com.nutritrack.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "nutritrack_session")

/** Lưu JWT token + thông tin đăng nhập cơ bản trên thiết bị (thay cho localStorage trên web). */
class SessionManager(private val context: Context) {
    companion object {
        val TOKEN_KEY = stringPreferencesKey("token")
        val ROLE_KEY = stringPreferencesKey("role")
        val NAME_KEY = stringPreferencesKey("name")
        val USER_ID_KEY = stringPreferencesKey("user_id")
    }

    val tokenFlow: Flow<String?> = context.dataStore.data.map { it[TOKEN_KEY] }
    val roleFlow: Flow<String?> = context.dataStore.data.map { it[ROLE_KEY] }

    suspend fun currentToken(): String? = context.dataStore.data.first()[TOKEN_KEY]
    suspend fun currentRole(): String? = context.dataStore.data.first()[ROLE_KEY]

    suspend fun save(token: String, role: String, name: String, userId: Int) {
        context.dataStore.edit {
            it[TOKEN_KEY] = token
            it[ROLE_KEY] = role
            it[NAME_KEY] = name
            it[USER_ID_KEY] = userId.toString()
        }
    }

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }
}
