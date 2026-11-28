package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CoupleUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.usSessionDataStore by preferencesDataStore(name = "us_session_prefs")

class SessionPreferences(private val context: Context) {
    private object Keys {
        val LOGGED_IN_USER_KEY = stringPreferencesKey("logged_in_user_key")
        val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
    }

    val loggedInUser: Flow<CoupleUser?> = context.usSessionDataStore.data.map { prefs ->
        CoupleUser.fromKey(prefs[Keys.LOGGED_IN_USER_KEY])
    }

    val darkModeOverride: Flow<Boolean?> = context.usSessionDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE_ENABLED]
    }

    suspend fun saveLoggedInUser(user: CoupleUser) {
        context.usSessionDataStore.edit { prefs ->
            prefs[Keys.LOGGED_IN_USER_KEY] = user.key
        }
    }

    suspend fun clearLoggedInUser() {
        context.usSessionDataStore.edit { prefs ->
            prefs.remove(Keys.LOGGED_IN_USER_KEY)
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.usSessionDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE_ENABLED] = enabled
        }
    }
}
