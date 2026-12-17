package me.rerere.rikkahub.data.thread

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.uuid.Uuid

/**
 * 小猫屋「驻守对话」：主动消息、定时纸条、提醒都发到这个对话里。
 * 没设时跟随最近在聊的对话（原来的逻辑）。存在 SharedPreferences，不动数据库。
 */
object StationedConversation {
    private const val PREFS = "maomao_stationed_conversation"
    private const val KEY = "conversation_id"

    private val _current = MutableStateFlow<Uuid?>(null)
    private var loaded = false

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(context: Context): Uuid? {
        if (!loaded) {
            _current.value = prefs(context).getString(KEY, null)
                ?.let { runCatching { Uuid.parse(it) }.getOrNull() }
            loaded = true
        }
        return _current.value
    }

    fun flow(context: Context): StateFlow<Uuid?> {
        get(context)
        return _current.asStateFlow()
    }

    fun set(context: Context, id: Uuid?) {
        prefs(context).edit().apply {
            if (id == null) remove(KEY) else putString(KEY, id.toString())
        }.apply()
        _current.value = id
        loaded = true
    }
}
