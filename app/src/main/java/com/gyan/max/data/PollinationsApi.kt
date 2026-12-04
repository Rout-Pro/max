package com.gyan.max.data

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Minimal client for the free Pollinations text API.
 *
 * GET https://text.pollinations.ai/{url-encoded prompt}?model=openai
 * No API key needed. Verified working 2026-12-03 (plain-text reply, ~1s).
 *
 * This client NEVER invents an answer: on any failure it returns
 * [ChatResult.Error] with an honest, human-readable message, and the UI
 * shows that message instead of a fake reply.
 */
object PollinationsApi {

    private const val BASE_URL = "https://text.pollinations.ai/"
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 90_000

    /** Keep the request short: the whole prompt travels inside the URL. */
    private const val MAX_PROMPT_CHARS = 6_000
    private const val MAX_HISTORY_MESSAGES = 12

    sealed interface ChatResult {
        data class Success(val text: String) : ChatResult
        data class Error(val message: String) : ChatResult
    }

    /**
     * Builds the plain-text prompt sent to the provider: model identity,
     * Work-mode instruction when active, recent conversation, then the
     * new user message.
     */
    fun buildPrompt(
        model: MaxModel,
        history: List<ChatMessage>,
        userText: String,
        workMode: Boolean
    ): String {
        val sb = StringBuilder()
        sb.append("You are Max, a helpful AI assistant. ")
        sb.append(model.systemPrompt).append('\n')
        if (workMode) {
            sb.append(
                "Work mode is on: the user wants work output — a draft, plan or summary. " +
                    "Give structured, ready-to-use output with clear headings or bullet points, " +
                    "and end with a short note on what to do next.\n"
            )
        }
        val recent = history
            .filter { !it.isError }
            .takeLast(MAX_HISTORY_MESSAGES)
        if (recent.isNotEmpty()) {
            sb.append("\nConversation so far:\n")
            for (m in recent) {
                if (m.role == "user") sb.append("User: ") else sb.append("Max: ")
                sb.append(m.text).append('\n')
            }
        }
        sb.append("\nUser: ").append(userText).append("\nMax:")
        val prompt = sb.toString()
        return if (prompt.length > MAX_PROMPT_CHARS) {
            prompt.takeLast(MAX_PROMPT_CHARS)
        } else {
            prompt
        }
    }

    /** Runs the request on the calling thread — call from Dispatchers.IO. */
    fun chat(
        model: MaxModel,
        history: List<ChatMessage>,
        userText: String,
        workMode: Boolean = false
    ): ChatResult {
        val prompt = buildPrompt(model, history, userText, workMode)
        val encoded = try {
            URLEncoder.encode(prompt, "UTF-8")
        } catch (e: Exception) {
            return ChatResult.Error("Message encode nahi ho paya. Dobara try karo.")
        }
        val urlString = BASE_URL + encoded + "?model=" + model.providerModel
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(urlString)
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Accept", "text/plain")
            connection.connect()

            val code = connection.responseCode
            if (code == 429) {
                return ChatResult.Error(
                    "Rate limit lag gaya hai (Pollinations free tier). " +
                        "Kuch der ruk kar dobara try karo."
                )
            }
            if (code !in 200..299) {
                return ChatResult.Error(
                    "Server ne jawab nahi diya (HTTP $code). " +
                        "Internet check karke dobara try karo."
                )
            }
            val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8))
                .use { it.readText() }.trim()
            if (body.isEmpty()) {
                ChatResult.Error("Server se khaali jawab aaya. Dobara try karo.")
            } else {
                ChatResult.Success(body)
            }
        } catch (e: java.net.SocketTimeoutException) {
            ChatResult.Error("Request timeout ho gaya. Internet slow ho sakta hai — dobara try karo.")
        } catch (e: java.net.UnknownHostException) {
            ChatResult.Error("Internet se connect nahi ho paya. Connection check karke dobara try karo.")
        } catch (e: java.io.IOException) {
            ChatResult.Error("Network error: ${e.message ?: "connection fail ho gaya"}. Dobara try karo.")
        } catch (e: Exception) {
            ChatResult.Error("Kuch galat ho gaya: ${e.message ?: "unknown error"}. Dobara try karo.")
        } finally {
            connection?.disconnect()
        }
    }
}
