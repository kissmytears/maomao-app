package me.rerere.rikkahub.data.thread

import android.content.Context
import kotlin.uuid.Uuid

/**
 * 小猫屋「主线 / 支线」。
 *
 * 支线 id -> 主线 id 的对应关系存在一份 SharedPreferences 里，不动数据库表结构。
 * 支线发请求时会把主线最新的聊天带上；支线可以一键写回主线。
 */
object ThreadLinks {
    private const val PREFS = "maomao_thread_links"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun mainOf(context: Context, sideId: Uuid): Uuid? =
        prefs(context).getString(sideId.toString(), null)?.let { runCatching { Uuid.parse(it) }.getOrNull() }

    fun isSide(context: Context, id: Uuid): Boolean = mainOf(context, id) != null

    fun isMain(context: Context, id: Uuid): Boolean =
        prefs(context).all.values.any { it == id.toString() }

    fun link(context: Context, sideId: Uuid, mainId: Uuid) {
        prefs(context).edit().putString(sideId.toString(), mainId.toString()).apply()
    }

    fun unlink(context: Context, sideId: Uuid) {
        prefs(context).edit().remove(sideId.toString()).apply()
    }

    /** 全部关系，界面一次读完用 */
    fun snapshot(context: Context): Map<String, String> =
        prefs(context).all.mapNotNull { (k, v) -> (v as? String)?.let { k to it } }.toMap()
}
