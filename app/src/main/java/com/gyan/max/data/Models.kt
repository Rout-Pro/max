package com.gyan.max.data

import kotlinx.serialization.Serializable

/**
 * The three Max chat identities.
 *
 * Honest note: there is no trained Max model behind these names yet.
 * Each identity is a distinct system prompt + personality served through
 * the free Pollinations text API (demo provider, no API key). The
 * `providerModel` is the model actually asked from the provider.
 */
@Serializable
data class MaxModel(
    val id: String,
    val name: String,
    val tagline: String,
    val description: String,
    /** Accent colour for the model row, as 0xAARRGGBB. */
    val accent: Long,
    val systemPrompt: String,
    val providerModel: String = "openai"
)

val MAX_MODELS: List<MaxModel> = listOf(
    MaxModel(
        id = "max-neo",
        name = "Max Neo",
        tagline = "Fast and balanced",
        description = "Roz ke sawaal, chat aur brainstorming ke liye tez aur balanced.",
        accent = 0xFF3767F5,
        systemPrompt = "You are Max Neo, a fast and friendly general AI assistant. " +
            "Answer clearly and concisely. Keep replies short unless the user asks for detail. " +
            "Use simple language. The user often writes in Roman Hinglish — reply in the same " +
            "language mix the user uses."
    ),
    MaxModel(
        id = "max-pro",
        name = "Max Pro",
        tagline = "Deep planning and coding",
        description = "Lambi planning, coding aur gehri research ke liye sabse taqatwar.",
        accent = 0xFF9BB6FF,
        systemPrompt = "You are Max Pro, the most capable Max model. " +
            "Think step by step before answering. For hard questions, show your reasoning briefly, " +
            "consider alternatives, and give the most accurate, well-reasoned answer you can. " +
            "For code, give complete working code with a short explanation. " +
            "The user often writes in Roman Hinglish — reply in the same language mix the user uses."
    ),
    MaxModel(
        id = "max-lite",
        name = "Max Lite",
        tagline = "Super-fast short answers",
        description = "Chhote sawaalon ke super-fast jawab, kam data use.",
        accent = 0xFFA4A4A4,
        systemPrompt = "You are Max Lite, a super-fast AI assistant. " +
            "Give very short, direct answers — one or two lines when possible. " +
            "No long explanations unless the user explicitly asks for detail. " +
            "The user often writes in Roman Hinglish — reply in the same language mix the user uses."
    )
)

fun maxModelById(id: String): MaxModel =
    MAX_MODELS.firstOrNull { it.id == id } ?: MAX_MODELS.first()

/** One message inside a chat. `isError` marks an honest API-failure notice. */
@Serializable
data class ChatMessage(
    val id: String,
    val role: String, // "user" or "assistant"
    val text: String,
    val timestamp: Long,
    val isError: Boolean = false
)

/** One saved conversation. */
@Serializable
data class ChatSession(
    val id: String,
    val title: String,
    val modelId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val messages: List<ChatMessage> = emptyList()
)

/** Auto-title from the first user message. */
fun autoTitle(firstMessage: String): String {
    val clean = firstMessage.trim().replace(Regex("\\s+"), " ")
    return if (clean.length <= 34) clean else clean.take(33).trimEnd() + "..."
}

/** Chat or Work mode for the top bar switch. */
enum class MaxMode { CHAT, WORK }

/** A rotating daily tip shown on the home screen when Daily tips is on. */
val DAILY_TIPS: List<String> = listOf(
    "Tip: Max se reel caption aur hashtags ek hi message mein maang sakte ho.",
    "Tip: Work mode mein draft, plan aur summary zyada structured milte hain.",
    "Tip: Kisi bhi jawab ke neeche Copy dabakar use kahin bhi paste karo.",
    "Tip: Live voice mode mein bolkar poochho — Max bolkar jawab dega.",
    "Tip: Model badalne ke liye upar Max Neo dabao — Pro gehri planning ke liye hai.",
    "Tip: Purani chat drawer se kholo — sab kuch is phone mein save rehta hai.",
    "Tip: Jawab pasand na aaye to Regenerate dabao, Max dobara likhega."
)

fun dailyTip(dayOfYear: Int): String = DAILY_TIPS[dayOfYear % DAILY_TIPS.size]
