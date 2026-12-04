package com.gyan.max.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gyan.max.data.ChatMessage
import com.gyan.max.data.ChatSession
import com.gyan.max.data.ChatStore
import com.gyan.max.data.PollinationsApi
import com.gyan.max.data.SettingsStore
import com.gyan.max.data.autoTitle
import com.gyan.max.data.maxModelById
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class MaxUiState(
    val chats: List<ChatSession> = emptyList(),
    val userName: String = "",
    val defaultModelId: String = "max-neo",
    val generatingSessionId: String? = null,
    val isLoading: Boolean = true,
    val themeMode: String = "black",
    val fontSize: String = "normal",
    val voiceReplies: Boolean = true,
    val voiceName: String? = null,
    val speechRate: Float = 1.0f,
    val replyAlerts: Boolean = true,
    val dailyTips: Boolean = true,
    val sendHistory: Boolean = true
)

class MaxViewModel(application: Application) : AndroidViewModel(application) {

    private val chatStore = ChatStore(application)
    private val settingsStore = SettingsStore(application)

    private val _state = MutableStateFlow(MaxUiState())
    val state: StateFlow<MaxUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val chats = chatStore.loadChats()
            _state.update { it.copy(chats = chats) }
            combine(
                settingsStore.userName,
                settingsStore.defaultModelId,
                settingsStore.themeMode,
                settingsStore.fontSize,
                settingsStore.voiceReplies,
                settingsStore.voiceName,
                settingsStore.speechRate,
                settingsStore.replyAlerts,
                settingsStore.dailyTips,
                settingsStore.sendHistory
            ) { values ->
                MaxUiState(
                    userName = values[0] as String,
                    defaultModelId = values[1] as String,
                    themeMode = values[2] as String,
                    fontSize = values[3] as String,
                    voiceReplies = values[4] as Boolean,
                    voiceName = values[5] as String?,
                    speechRate = values[6] as Float,
                    replyAlerts = values[7] as Boolean,
                    dailyTips = values[8] as Boolean,
                    sendHistory = values[9] as Boolean,
                    isLoading = false
                )
            }.collect { combined ->
                _state.update {
                    combined.copy(
                        chats = it.chats,
                        generatingSessionId = it.generatingSessionId
                    )
                }
            }
        }
    }

    // ---- Chats ----

    /** Creates a new chat with the default model, returns its id. */
    fun newChat(): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val session = ChatSession(
            id = id,
            title = "New chat",
            modelId = _state.value.defaultModelId,
            createdAt = now,
            updatedAt = now
        )
        _state.update { it.copy(chats = listOf(session) + it.chats) }
        persistChats()
        return id
    }

    fun deleteChat(sessionId: String) {
        _state.update { it.copy(chats = it.chats.filterNot { s -> s.id == sessionId }) }
        persistChats()
    }

    fun clearAllChats() {
        viewModelScope.launch {
            chatStore.clearAllChats()
            _state.update { it.copy(chats = emptyList()) }
        }
    }

    /** Full chat history as JSON, for the Export feature. */
    suspend fun exportChatsJson(): String = chatStore.exportJson()

    // ---- Sending ----

    fun sendMessage(sessionId: String, rawText: String, workMode: Boolean = false) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        val current = _state.value
        if (current.generatingSessionId != null) return // one reply at a time
        val session = current.chats.firstOrNull { it.id == sessionId } ?: return

        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = "user",
            text = text,
            timestamp = System.currentTimeMillis()
        )
        val isFirstMessage = session.messages.isEmpty()
        val updated = session.copy(
            title = if (isFirstMessage) autoTitle(text) else session.title,
            messages = session.messages + userMessage,
            updatedAt = System.currentTimeMillis()
        )
        updateSession(updated)
        _state.update { it.copy(generatingSessionId = sessionId) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val model = maxModelById(updated.modelId)
                // "Send history" off means only this message is sent — no
                // past conversation context leaves the device.
                val history = if (current.sendHistory) updated.messages else emptyList()
                PollinationsApi.chat(model, history, text, workMode)
            }
            val reply = when (result) {
                is PollinationsApi.ChatResult.Success -> ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = "assistant",
                    text = result.text,
                    timestamp = System.currentTimeMillis()
                )
                is PollinationsApi.ChatResult.Error -> ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = "assistant",
                    // Honest failure notice — never a fake answer.
                    text = result.message,
                    timestamp = System.currentTimeMillis(),
                    isError = true
                )
            }
            val latest = _state.value.chats.firstOrNull { it.id == sessionId } ?: return@launch
            updateSession(
                latest.copy(
                    messages = latest.messages + reply,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _state.update { it.copy(generatingSessionId = null) }
        }
    }

    /** Drops the last assistant reply and asks again with the same history. */
    fun regenerate(sessionId: String, workMode: Boolean = false) {
        val current = _state.value
        if (current.generatingSessionId != null) return
        val session = current.chats.firstOrNull { it.id == sessionId } ?: return
        val lastUser = session.messages.lastOrNull { it.role == "user" } ?: return
        val trimmed = session.messages.dropLastWhile { it.role == "assistant" }
        updateSession(session.copy(messages = trimmed, updatedAt = System.currentTimeMillis()))
        _state.update { it.copy(generatingSessionId = sessionId) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val model = maxModelById(session.modelId)
                val history = if (current.sendHistory) trimmed else emptyList()
                PollinationsApi.chat(model, history, lastUser.text, workMode)
            }
            val reply = when (result) {
                is PollinationsApi.ChatResult.Success -> ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = "assistant",
                    text = result.text,
                    timestamp = System.currentTimeMillis()
                )
                is PollinationsApi.ChatResult.Error -> ChatMessage(
                    id = UUID.randomUUID().toString(),
                    role = "assistant",
                    text = result.message,
                    timestamp = System.currentTimeMillis(),
                    isError = true
                )
            }
            val latest = _state.value.chats.firstOrNull { it.id == sessionId } ?: return@launch
            updateSession(
                latest.copy(
                    messages = latest.messages + reply,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _state.update { it.copy(generatingSessionId = null) }
        }
    }

    fun setChatModel(sessionId: String, modelId: String) {
        val session = _state.value.chats.firstOrNull { it.id == sessionId } ?: return
        updateSession(session.copy(modelId = modelId, updatedAt = System.currentTimeMillis()))
    }

    // ---- Settings ----

    fun setDefaultModel(modelId: String) {
        viewModelScope.launch { settingsStore.setDefaultModelId(modelId) }
    }

    fun setUserName(name: String) {
        viewModelScope.launch { settingsStore.setUserName(name) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setFontSize(size: String) {
        viewModelScope.launch { settingsStore.setFontSize(size) }
    }

    fun setVoiceReplies(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setVoiceReplies(enabled) }
    }

    fun setVoiceName(name: String?) {
        viewModelScope.launch { settingsStore.setVoiceName(name) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { settingsStore.setSpeechRate(rate) }
    }

    fun setReplyAlerts(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setReplyAlerts(enabled) }
    }

    fun setDailyTips(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDailyTips(enabled) }
    }

    fun setSendHistory(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setSendHistory(enabled) }
    }

    // ---- Helpers ----

    private fun updateSession(updated: ChatSession) {
        _state.update { state ->
            state.copy(
                chats = state.chats.map { if (it.id == updated.id) updated else it }
                    .sortedByDescending { it.updatedAt }
            )
        }
        persistChats()
    }

    private fun persistChats() {
        val snapshot = _state.value.chats
        viewModelScope.launch { chatStore.saveChats(snapshot) }
    }
}
