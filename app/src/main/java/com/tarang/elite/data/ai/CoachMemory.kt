package com.tarang.elite.data.ai

import android.content.Context
import com.tarang.elite.data.db.AppDatabase
import com.tarang.elite.data.db.CoachMessageEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The coach's memory, all stored on the phone:
 * - every message is saved; the last 7 days are re-sent with each question (capped for cost);
 * - "coach notes": a short running summary of lasting facts, goals and decisions, refreshed
 *   every few questions and sent every time, so things you said weeks ago aren't lost.
 */
class CoachMemory(context: Context, private val db: AppDatabase, private val claude: ClaudeClient) {

    private val prefs = context.getSharedPreferences("coach_memory", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _notes = MutableStateFlow(prefs.getString("notes", "").orEmpty())
    val notes: StateFlow<String> = _notes.asStateFlow()

    private val dao get() = db.coachDao()

    fun messages(): Flow<List<CoachMessageEntity>> = dao.since(cutoff())

    suspend fun save(role: String, text: String, screen: String) {
        dao.insert(CoachMessageEntity(timestamp = System.currentTimeMillis(), role = role, text = text, screen = screen))
    }

    /** Last 7 days as API turns: merged so roles alternate, starts with the user, capped in size. */
    suspend fun history(): List<ChatTurn> {
        val recent = dao.sinceOnce(cutoff()).takeLast(MAX_MESSAGES)
        val turns = mutableListOf<ChatTurn>()
        var chars = 0
        for (m in recent.asReversed()) {
            if (chars + m.text.length > MAX_CHARS) break
            chars += m.text.length
            turns.add(0, ChatTurn(m.role, m.text))
        }
        val merged = mutableListOf<ChatTurn>()
        turns.forEach { t ->
            val last = merged.lastOrNull()
            if (last != null && last.role == t.role) merged[merged.size - 1] = last.copy(text = last.text + "\n\n" + t.text)
            else merged.add(t)
        }
        while (merged.isNotEmpty() && merged.first().role != "user") merged.removeAt(0)
        return merged
    }

    fun setNotes(text: String) {
        prefs.edit().putString("notes", text.trim()).apply()
        _notes.value = text.trim()
    }

    suspend fun clearChats() = dao.clear()

    /** Refreshes the notes after every few questions, in the background. */
    fun afterExchange(userCount: Int) {
        val since = prefs.getInt("since_update", 0) + 1
        prefs.edit().putInt("since_update", since).apply()
        if (since < UPDATE_EVERY && userCount > 1) return
        prefs.edit().putInt("since_update", 0).apply()
        scope.launch {
            dao.deleteOlderThan(System.currentTimeMillis() - KEEP_DAYS * DAY_MS)
            val recent = dao.sinceOnce(cutoff()).takeLast(20)
            if (recent.isEmpty()) return@launch
            val transcript = recent.joinToString("\n") { "${it.role.uppercase()}: ${it.text.take(600)}" }
            val prompt = "CURRENT NOTES:\n${_notes.value.ifBlank { "(none)" }}\n\nRECENT CONVERSATION:\n$transcript"
            val r = claude.send(NOTES_SYSTEM, listOf(ChatTurn("user", prompt)), maxTokens = 500)
            if (r is AiResult.Ok && r.text.isNotBlank()) setNotes(r.text.take(MAX_NOTES))
        }
    }

    private fun cutoff() = System.currentTimeMillis() - SEND_DAYS * DAY_MS

    companion object {
        private const val DAY_MS = 86_400_000L
        private const val SEND_DAYS = 7L
        private const val KEEP_DAYS = 30L
        private const val MAX_MESSAGES = 40
        private const val MAX_CHARS = 16_000 // roughly 4,000 tokens
        private const val MAX_NOTES = 1_800
        private const val UPDATE_EVERY = 3
        private val NOTES_SYSTEM = """
            You maintain short memory notes for a personal health coach. Update the CURRENT NOTES using the
            RECENT CONVERSATION. Keep only lasting, useful facts: goals, decisions, preferences, injuries or
            health context the user stated, plans, what worked or didn't. Drop anything one-off or already
            out of date. Max 12 bullet points, each under 20 words, UK English. Output only the bullets.
        """.trimIndent()
    }
}
