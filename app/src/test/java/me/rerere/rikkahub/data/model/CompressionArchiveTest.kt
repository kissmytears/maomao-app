package me.rerere.rikkahub.data.model

import me.rerere.ai.ui.UIMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.uuid.Uuid

class CompressionArchiveTest {
    @Test
    fun `each checkpoint covers the nodes since the previous checkpoint`() {
        val nodes = List(5) { UIMessage.user("message $it").toMessageNode() }
        val once = Conversation(assistantId = Uuid.random(), messageNodes = nodes)
            .insertContextCheckpoint(afterNodeId = nodes[1].id, summary = "first")!!
        val twice = once.insertContextCheckpoint(afterNodeId = nodes[3].id, summary = "second")!!

        val archives = twice.compressionArchives()

        assertEquals(2, archives.size)
        assertEquals(listOf("message 0", "message 1"), archives[0].messages.map { it.toText() })
        assertEquals("first", archives[0].summary)
        assertEquals(listOf("message 2", "message 3"), archives[1].messages.map { it.toText() })
        assertEquals("second", archives[1].summary)
        // 原文一条不少
        assertEquals(7, twice.messageNodes.size)
    }

    @Test
    fun `placeholder checkpoint uses the archived summary`() {
        val nodes = List(2) { UIMessage.user("message $it").toMessageNode() }
        val conversation = Conversation(assistantId = Uuid.random(), messageNodes = nodes)
            .insertContextCheckpoint(
                afterNodeId = nodes[1].id,
                summary = "[此处之前的对话已压缩｜块 2026-12-17-033000]",
                archivedSummary = "full summary",
            )!!

        val entry = conversation.compressionArchives().single()

        assertEquals("2026-12-17-033000", entry.blockName)
        assertEquals("full summary", entry.summary)
    }

    @Test
    fun `old placeholder checkpoint without archived summary has no summary`() {
        val nodes = List(1) { UIMessage.user("message").toMessageNode() }
        val conversation = Conversation(assistantId = Uuid.random(), messageNodes = nodes)
            .insertContextCheckpoint(afterNodeId = nodes[0].id, summary = "[此处之前的对话已压缩｜块 abc]")!!

        assertNull(conversation.compressionArchives().single().summary)
    }
}
