package me.rerere.rikkahub.data.ai.tools.local

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SettingsStore

/**
 * 让他自己改顶栏备注：只在宝宝打开「让他自己改」开关时才挂这个工具
 * （见 ChatToolFactory），关掉时工具和说明都不进请求。
 */
internal fun buildTopBarRemarkTool(settingsStore: SettingsStore): Tool = Tool(
    name = "set_top_bar_remark",
    description = """
        Change the remark shown next to your avatar in the chat top bar.
        She has allowed you to edit it yourself. Use it when she asks you to,
        or when you want to leave a short note there. Keep it short (a name or a few words).
    """.trimIndent().replace("\n", " "),
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject {
                put("remark", buildJsonObject {
                    put("type", "string")
                    put("description", "The new top bar remark, short text")
                })
            },
            required = listOf("remark"),
        )
    },
    execute = {
        val remark = it.jsonObject["remark"]?.jsonPrimitive?.contentOrNull?.trim()
            ?: error("remark is required")
        require(remark.isNotEmpty()) { "remark must not be empty" }
        val trimmed = remark.take(24)
        settingsStore.update { settings ->
            settings.copy(
                displaySetting = settings.displaySetting.copy(
                    topBarHimRemark = trimmed,
                    topBarHisRemarkMode = "him",
                )
            )
        }
        listOf(UIMessagePart.Text(buildJsonObject {
            put("success", true)
            put("remark", trimmed)
        }.toString()))
    },
)
