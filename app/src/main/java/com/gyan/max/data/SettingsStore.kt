package com.gyan.max.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.maxDataStore: DataStore<Preferences> by preferencesDataStore(name = "max_settings")

/**
 * All user settings, kept in DataStore Preferences.
 * Every toggle here drives real behaviour in the app — see MaxViewModel.
 */
class SettingsStore(context: Context) {

    private val dataStore = context.maxDataStore

    companion object {
        private val KEY_USER_NAME = stringPreferencesKey("user_name")
        private val KEY_DEFAULT_MODEL = stringPreferencesKey("default_model_id")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode") // black | dark | light
        private val KEY_FONT_SIZE = stringPreferencesKey("font_size") // small | normal | large
        private val KEY_VOICE_REPLIES = booleanPreferencesKey("voice_replies")
        private val KEY_VOICE_NAME = stringPreferencesKey("voice_name")
        private val KEY_SPEECH_RATE = floatPreferencesKey("speech_rate")
        private val KEY_REPLY_ALERTS = booleanPreferencesKey("reply_alerts")
        private val KEY_DAILY_TIPS = booleanPreferencesKey("daily_tips")
        private val KEY_SEND_HISTORY = booleanPreferencesKey("send_history")
    }

    val userName: Flow<String> = dataStore.data.map { it[KEY_USER_NAME] ?: "" }

    val defaultModelId: Flow<String> = dataStore.data.map { it[KEY_DEFAULT_MODEL] ?: "max-neo" }

    val themeMode: Flow<String> = dataStore.data.map { it[KEY_THEME_MODE] ?: "black" }

    val fontSize: Flow<String> = dataStore.data.map { it[KEY_FONT_SIZE] ?: "normal" }

    val voiceReplies: Flow<Boolean> = dataStore.data.map { it[KEY_VOICE_REPLIES] ?: true }

    /** Null means "use the system default voice". Stored as "" for null. */
    val voiceName: Flow<String?> = dataStore.data.map {
        it[KEY_VOICE_NAME]?.takeIf { name -> name.isNotEmpty() }
    }

    val speechRate: Flow<Float> = dataStore.data.map { it[KEY_SPEECH_RATE] ?: 1.0f }

    val replyAlerts: Flow<Boolean> = dataStore.data.map { it[KEY_REPLY_ALERTS] ?: true }

    val dailyTips: Flow<Boolean> = dataStore.data.map { it[KEY_DAILY_TIPS] ?: true }

    /**
     * When off, only the latest message is sent to the AI — no past
     * conversation context leaves the device.
     */
    val sendHistory: Flow<Boolean> = dataStore.data.map { it[KEY_SEND_HISTORY] ?: true }

    suspend fun setUserName(name: String) {
        dataStore.edit { it[KEY_USER_NAME] = name.trim() }
    }

    suspend fun setDefaultModelId(modelId: String) {
        dataStore.edit { it[KEY_DEFAULT_MODEL] = modelId }
    }

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { it[KEY_THEME_MODE] = mode }
    }

    suspend fun setFontSize(size: String) {
        dataStore.edit { it[KEY_FONT_SIZE] = size }
    }

    suspend fun setVoiceReplies(enabled: Boolean) {
        dataStore.edit { it[KEY_VOICE_REPLIES] = enabled }
    }

    suspend fun setVoiceName(name: String?) {
        dataStore.edit { it[KEY_VOICE_NAME] = name ?: "" }
    }

    suspend fun setSpeechRate(rate: Float) {
        dataStore.edit { it[KEY_SPEECH_RATE] = rate.coerceIn(0.5f, 1.5f) }
    }

    suspend fun setReplyAlerts(enabled: Boolean) {
        dataStore.edit { it[KEY_REPLY_ALERTS] = enabled }
    }

    suspend fun setDailyTips(enabled: Boolean) {
        dataStore.edit { it[KEY_DAILY_TIPS] = enabled }
    }

    suspend fun setSendHistory(enabled: Boolean) {
        dataStore.edit { it[KEY_SEND_HISTORY] = enabled }
    }
}
