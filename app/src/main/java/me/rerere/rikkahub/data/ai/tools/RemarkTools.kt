package me.rerere.rikkahub.data.ai.tools

import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.plainRemark

/** 备注长度上限：备注是一个称呼，不是一段话 */
private const val MAX_REMARK_CHARS = 30

/**
 * 小猫屋：备注（像微信备注）。
 *
 * 用户在「对话设置」里给哥哥、给自己起的备注会显示在聊天页顶栏和消息上方；
 * 哥哥每一轮都能在系统提示词里看到这两个备注，也可以用 set_remark 自己改。
 * 这个工具对所有对话常开，不需要在助手里单独打开。
 */
fun createRemarkTool(
    settingsStore: SettingsStore,
    assistant: Assistant,
): Tool = Tool(
    name = "set_remark",
    description = """
        Change a remark name (like a WeChat contact remark) shown in the chat UI.
        target = "assistant": your ID/remark given by the user (shown under your name at the top of the chat, like @id).
        target = "user": the remark you give the user (shown as the user's name above their messages).
        An empty remark clears it. Keep it short, at most $MAX_REMARK_CHARS characters.
    """.trimIndent(),
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject {
                put("target", buildJsonObject {
                    put("type", "string")
                    put("enum", buildJsonArray {
                        add("assistant")
                        add("user")
                    })
                    put("description", "Which remark to change: assistant = your remark, user = the user's remark.")
                })
                put("remark", buildJsonObject {
                    put("type", "string")
                    put("description", "The new remark. Empty string clears it.")
                })
            },
            required = listOf("target", "remark"),
        )
    },
    systemPrompt = { _, _ ->
        buildRemarkPrompt(assistant.plainRemark(), assistant.userRemark)
    },
    execute = {
        val args = it.jsonObject
        val target = args["target"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val rawRemark = args["remark"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        // ID 前面的 @ 由界面按开关加，存的时候去掉
        val remark = (if (target == "assistant") rawRemark.trimStart('@').trim() else rawRemark).take(MAX_REMARK_CHARS)
        when (target) {
            "assistant" -> {
                settingsStore.updateAssistantRemark(assistant.id, assistantRemark = remark)
                listOf(
                    UIMessagePart.Text(
                        if (remark.isEmpty()) "已清除你的 ID/备注" else "已把你的 ID/备注改成「$remark」"
                    )
                )
            }

            "user" -> {
                settingsStore.updateAssistantRemark(assistant.id, userRemark = remark)
                listOf(
                    UIMessagePart.Text(
                        if (remark.isEmpty()) "已清除你给用户的备注" else "已把你给用户的备注改成「$remark」"
                    )
                )
            }

            else -> listOf(UIMessagePart.Text("target must be \"assistant\" or \"user\""))
        }
    },
)

/** 每一轮放进系统提示词的备注说明：有备注时说出来，工具总是提一句 */
internal fun buildRemarkPrompt(assistantRemark: String, userRemark: String): String = buildString {
    append("<remark>\n")
    if (assistantRemark.isNotBlank() || userRemark.isNotBlank()) {
        append(if (assistantRemark.isNotBlank()) "用户给你的 ID/备注是「$assistantRemark」" else "用户还没给你设 ID/备注")
        append("；")
        append(if (userRemark.isNotBlank()) "你给用户的备注是「$userRemark」" else "你还没给用户备注")
        append("。")
    }
    append("你可以用 set_remark 工具修改这两个备注。")
    append("\n</remark>")
}
