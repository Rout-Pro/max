package com.gyan.max.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Local persistence for chats.
 * Everything lives in the app's private files dir as JSON — no account,
 * no cloud, nothing leaves the device except the chat request itself
 * (sent to the Pollinations text API when the user sends a message).
 */
class ChatStore(context: Context) {

    private val filesDir: File = context.filesDir
    private val chatsFile = File(filesDir, "max_chats.json")
    private val mutex = Mutex()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun loadChats(): List<ChatSession> = withContext(Dispatchers.IO) {
        mutex.withLock { readChatsLocked() }
    }

    suspend fun saveChats(chats: List<ChatSession>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            chatsFile.writeText(json.encodeToString(chats))
        }
    }

    suspend fun clearAllChats() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (chatsFile.exists()) chatsFile.delete()
        }
    }

    /** Full chat history as a JSON string, for the Export feature. */
    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!chatsFile.exists()) "[]" else chatsFile.readText()
        }
    }

    private fun readChatsLocked(): List<ChatSession> {
        if (!chatsFile.exists()) return emptyList()
        return try {
            val parsed = json.decodeFromString<List<ChatSession>>(chatsFile.readText())
            parsed.sortedByDescending { it.updatedAt }
        } catch (e: Exception) {
            // A corrupt file must never crash the app or wipe history silently.
            emptyList()
        }
    }
}
