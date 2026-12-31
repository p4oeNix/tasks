package org.tasks.p4.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tasks.data.entity.Task

class P4LogTest {
    @Test
    fun hidesSecrets() {
        assertEquals("token=***, next", LogScrub.clean("token=abc123, next"))
        assertEquals("Authorization: *** ***", LogScrub.clean("Authorization: Bearer ya29.a0AfH6"))
        assertEquals("{\"refresh_token\":***}", LogScrub.clean("{\"refresh_token\":\"1//0abc\"}"))
        assertEquals("account ***", LogScrub.clean("account someone.else@example.com"))
        assertEquals("GET https://example.com/a 200", LogScrub.clean("GET https://example.com/a?key=1&q=milk 200"))
        assertEquals("open content://***", LogScrub.clean("open content://docs/my%20letter.pdf"))
        assertEquals("id ***", LogScrub.clean("id " + "a1B2".repeat(12)))
    }

    @Test
    fun hidesTextsOfTasks() {
        assertEquals("Item(id=5, title=***", LogScrub.clean("Item(id=5, title=Buy milk, eggs) and bread, order=3)"))
        assertEquals("failed: SELECT ***", LogScrub.clean("failed: SELECT * FROM tasks WHERE title LIKE '%milk%'"))
        assertFalse("milk" in LogScrub.clean("Saved ${Task(id = 5, title = "Buy milk", notes = "2 l, milk")}"))
    }

    @Test
    fun keepsTheRest() {
        val line = "Synchronizing calendar=12 dirty=true took 35 ms"
        assertEquals(line, LogScrub.clean(line))
        assertEquals("a b", LogScrub.clean("a\n   b"))
        assertEquals(400, LogScrub.clean("word ".repeat(200)).length)
    }

    @Test
    fun errorIsOneLine() {
        val error = IllegalStateException("bad token=abc", RuntimeException("cause"))
        val line = LogScrub.line("Copy failed\n" + error.stackTraceToString(), error)
        assertTrue(line, line.startsWith("Copy failed | IllegalStateException: bad token=*** < RuntimeException: cause | at P4LogTest.kt:"))
        assertFalse("\n" in line)
    }

    @Test
    fun countsEqualLinesAndForgetsOldOnes() {
        val log = LogBuffer(kept = 3, maximum = 5)
        log.add("1", "a")
        repeat(5) { log.add("2", "b") }
        log.add("3", "c")
        assertEquals(listOf("1 a", "2 b (x5)", "3 c"), log.all())
        for (i in 4..8) log.add("$i", "line $i")
        assertEquals(listOf("5 line 5", "6 line 6", "7 line 7", "8 line 8"), log.all().takeLast(4))
        assertTrue(log.size <= 6)
        log.clear()
        assertEquals(0, log.size)
    }
}
