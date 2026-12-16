package me.rerere.rikkahub.data.ai

import me.rerere.ai.ui.UIMessage
import me.rerere.rikkahub.data.model.MemoryFile
import org.junit.Assert.assertEquals
import org.junit.Test

class CheckpointSummaryTest {
    private val placeholder = "[此处之前的对话已压缩｜块 2026-12-17-033000]"

    private fun checkpoint(archived: String?) =
        UIMessage.user(placeholder).copy(isContextCheckpoint = true, archivedSummary = archived)

    private val pendingBlock = MemoryFile(
        path = "/diary/2026-12-17-033000.md",
        content = "---\nname: 2026-12-17-033000\nstatus: pending\n---\n\n块里的摘要",
        updatedAt = 0,
    )

    @Test
    fun `block still injected keeps the placeholder`() {
        val messages = listOf(checkpoint("另存的摘要"), UIMessage.user("hi"))
        val result = messages.withMissingCheckpointSummary(
            memories = listOf(pendingBlock),
            memoryEnabled = true,
            roleplay = false,
            lean = false,
        )
        assertEquals(placeholder, result[0].toText())
    }

    @Test
    fun `purged block falls back to the archived summary`() {
        val messages = listOf(checkpoint("另存的摘要"), UIMessage.user("hi"))
        val result = messages.withMissingCheckpointSummary(
            memories = emptyList(),
            memoryEnabled = true,
            roleplay = false,
            lean = false,
        )
        assertEquals("另存的摘要", result[0].toText())
        assertEquals("hi", result[1].toText())
    }

    @Test
    fun `memory turned off uses the block text when nothing was archived`() {
        val messages = listOf(checkpoint(null), UIMessage.user("hi"))
        val result = messages.withMissingCheckpointSummary(
            memories = listOf(pendingBlock),
            memoryEnabled = false,
            roleplay = false,
            lean = false,
        )
        assertEquals("块里的摘要", result[0].toText())
    }
}
