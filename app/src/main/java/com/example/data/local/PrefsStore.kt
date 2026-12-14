package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dearDataStore: DataStore<Preferences> by preferencesDataStore(name = "dear_prefs")

data class UserPrefs(
    val theme: String = "dark", // "dark" | "light"
    val soundEnabled: Boolean = true,
    val previewEnabled: Boolean = true,
    val shareOnlineStatus: Boolean = true,
    val sendReadReceipts: Boolean = true,
    val requestPolicy: String = "everyone", // "everyone" | "friends_of_friends" | "nobody"
    val favouriteIds: Set<String> = setOf("u_maya", "u_clara")
)

class PrefsStore(private val context: Context) {
    private object Keys {
        val SESSION_USER_ID = stringPreferencesKey("dear_session_user_id")
        val THEME = stringPreferencesKey("dear_theme")
        val SOUND_ENABLED = booleanPreferencesKey("dear_sound_enabled")
        val PREVIEW_ENABLED = booleanPreferencesKey("dear_preview_enabled")
        val SHARE_ONLINE = booleanPreferencesKey("dear_share_online")
        val SEND_RECEIPTS = booleanPreferencesKey("dear_send_receipts")
        val REQUEST_POLICY = stringPreferencesKey("dear_request_policy")
        val FAVOURITE_IDS = stringSetPreferencesKey("dear_favourite_ids")
    }

    val sessionUserIdFlow: Flow<String?> = context.dearDataStore.data.map { prefs ->
        prefs[Keys.SESSION_USER_ID]
    }

    val userPrefsFlow: Flow<UserPrefs> = context.dearDataStore.data.map { prefs ->
        UserPrefs(
            theme = prefs[Keys.THEME] ?: "dark",
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            previewEnabled = prefs[Keys.PREVIEW_ENABLED] ?: true,
            shareOnlineStatus = prefs[Keys.SHARE_ONLINE] ?: true,
            sendReadReceipts = prefs[Keys.SEND_RECEIPTS] ?: true,
            requestPolicy = prefs[Keys.REQUEST_POLICY] ?: "everyone",
            favouriteIds = prefs[Keys.FAVOURITE_IDS] ?: setOf("u_maya", "u_clara")
        )
    }

    suspend fun getSessionUserId(): String? {
        return context.dearDataStore.data.first()[Keys.SESSION_USER_ID]
    }

    suspend fun setSessionUserId(userId: String?) {
        context.dearDataStore.edit { prefs ->
            if (userId == null) prefs.remove(Keys.SESSION_USER_ID)
            else prefs[Keys.SESSION_USER_ID] = userId
        }
    }

    suspend fun setTheme(theme: String) {
        context.dearDataStore.edit { it[Keys.THEME] = theme }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dearDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setPreviewEnabled(enabled: Boolean) {
        context.dearDataStore.edit { it[Keys.PREVIEW_ENABLED] = enabled }
    }

    suspend fun setShareOnlineStatus(enabled: Boolean) {
        context.dearDataStore.edit { it[Keys.SHARE_ONLINE] = enabled }
    }

    suspend fun setSendReadReceipts(enabled: Boolean) {
        context.dearDataStore.edit { it[Keys.SEND_RECEIPTS] = enabled }
    }

    suspend fun setRequestPolicy(policy: String) {
        context.dearDataStore.edit { it[Keys.REQUEST_POLICY] = policy }
    }

    suspend fun toggleFavourite(userId: String): Boolean {
        var added = false
        context.dearDataStore.edit { prefs ->
            val current = (prefs[Keys.FAVOURITE_IDS] ?: setOf("u_maya", "u_clara")).toMutableSet()
            if (current.contains(userId)) {
                current.remove(userId)
                added = false
            } else {
                current.add(userId)
                added = true
            }
            prefs[Keys.FAVOURITE_IDS] = current
        }
        return added
    }

    suspend fun resetFavouritesToDefault() {
        context.dearDataStore.edit { prefs ->
            prefs[Keys.FAVOURITE_IDS] = setOf("u_maya", "u_clara")
        }
    }
}
