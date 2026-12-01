package com.example.i18n

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "trilochonpur_prefs")

data class UserPrefs(
    val lang: AppLang = AppLang.BN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notifyComments: Boolean = true,
    val notifyAnnouncements: Boolean = true,
    val notifyBloodEmergency: Boolean = true,
    val notifyMarriage: Boolean = true
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LANG = stringPreferencesKey("app_lang")
        val THEME = stringPreferencesKey("theme_mode")
        val NOTIFY_COMMENTS = booleanPreferencesKey("notify_comments")
        val NOTIFY_ANNOUNCEMENTS = booleanPreferencesKey("notify_announcements")
        val NOTIFY_BLOOD = booleanPreferencesKey("notify_blood")
        val NOTIFY_MARRIAGE = booleanPreferencesKey("notify_marriage")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        val lang = AppLang.entries.firstOrNull { it.name == prefs[Keys.LANG] } ?: AppLang.BN
        val theme = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME] } ?: ThemeMode.SYSTEM
        UserPrefs(
            lang = lang,
            themeMode = theme,
            notifyComments = prefs[Keys.NOTIFY_COMMENTS] ?: true,
            notifyAnnouncements = prefs[Keys.NOTIFY_ANNOUNCEMENTS] ?: true,
            notifyBloodEmergency = prefs[Keys.NOTIFY_BLOOD] ?: true,
            notifyMarriage = prefs[Keys.NOTIFY_MARRIAGE] ?: true
        )
    }

    suspend fun setLanguage(lang: AppLang) {
        context.dataStore.edit { it[Keys.LANG] = lang.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setNotificationPref(
        comments: Boolean? = null,
        announcements: Boolean? = null,
        blood: Boolean? = null,
        marriage: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            comments?.let { prefs[Keys.NOTIFY_COMMENTS] = it }
            announcements?.let { prefs[Keys.NOTIFY_ANNOUNCEMENTS] = it }
            blood?.let { prefs[Keys.NOTIFY_BLOOD] = it }
            marriage?.let { prefs[Keys.NOTIFY_MARRIAGE] = it }
        }
    }
}
