package me.rerere.rikkahub.data.ai.transformers

import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.model.AssistantAffectScope
import me.rerere.rikkahub.data.model.replaceRegexes

/**
 * 思考链过滤：历史思考链发回模型前，按助手里作用范围为「思考链」的正则删掉不想要的内容
 * （括号旁白、「短句。两三条。」这类元分析）。只改发出去的请求，数据库里的原文不动。
 */
object ReasoningFilterTransformer : InputMessageTransformer {
    override suspend fun transform(
        ctx: TransformerContext,
        messages: List<UIMessage>,
    ): List<UIMessage> {
        val assistant = ctx.assistant
        if (assistant.regexes.none { it.enabled && !it.visualOnly && AssistantAffectScope.THINKING in it.affectingScope }) {
            return messages
        }
        return messages.map { message ->
            if (message.role != MessageRole.ASSISTANT) return@map message
            message.copy(
                parts = message.parts.mapNotNull { part ->
                    if (part is UIMessagePart.Reasoning) {
                        val filtered = part.reasoning
                            .replaceRegexes(assistant, AssistantAffectScope.THINKING, visual = false)
                            .replace(Regex("\n{3,}"), "\n\n")
                            .trim()
                        if (filtered.isBlank()) null else part.copy(reasoning = filtered)
                    } else part
                }
            )
        }
    }
}
