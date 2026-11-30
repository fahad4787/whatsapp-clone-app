package com.aivora.app.data.local

import android.content.Context

/**
 * Chats the user deleted from their list. The server clears the messages for this user but
 * still lists the conversation, so the app hides it until somebody writes in it again.
 */
object DeletedChats {
    private const val PREFS = "aivora_deleted_chats"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun mark(context: Context, chatId: String) {
        if (chatId.isBlank()) return
        prefs(context).edit().putLong(chatId, System.currentTimeMillis()).apply()
    }

    fun isDeleted(context: Context, chatId: String): Boolean =
        prefs(context).contains(chatId)

    /**
     * True when the chat belongs on the list: never deleted, or a message arrived after the
     * delete (which also forgets the delete).
     */
    fun keep(context: Context, chatId: String, lastMessageAtIso: String?): Boolean {
        val p = prefs(context)
        val deletedAt = p.getLong(chatId, -1L)
        if (deletedAt < 0) return true
        val lastAt = lastMessageAtIso?.let { runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull() }
            ?: return false
        if (lastAt <= deletedAt) return false
        p.edit().remove(chatId).apply()
        return true
    }

    fun clearAll(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
