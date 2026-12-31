package org.tasks.p4.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupContentsTest {
    @Test
    fun oldBackupWithoutTheAppName() {
        val contents = BackupContents.read(
            """{"version":151620,"timestamp":5,"data":{"tasks":[{"task":{"title":"a"}}],"tags":[],"intPrefs":{"a":1}}}"""
        )
        assertNull(contents.app)
        assertEquals(1, contents.tasks)
        assertTrue(contents.hasSettings)
    }

    @Test
    fun onlySettings() {
        val contents = BackupContents.read(
            """{"app":"to do [p4] 0.9","version":151622,"timestamp":5,"data":{"boolPrefs":{"a":true}}}"""
        )
        assertEquals("to do [p4] 0.9", contents.app)
        assertNull(contents.tasks)
        assertFalse(contents.isEmpty)
    }

    @Test
    fun nothingInside() = assertTrue(BackupContents.read("""{"version":151622,"data":{}}""").isEmpty)

    @Test
    fun foreignOrDamagedFiles() {
        listOf(
            "",
            "hello",
            """{"a":1}""",
            """{"app":"ember","version":"2.0.8","data":{"tasks":[]}}""",
            """{"version":151622,"data":{"tasks":[{"nothing":1}]}}""",
            """{"version":151622,"data":{"tasks":[{"task":{"title":"a"}""",
        ).forEach { text ->
            assertThrows(text, Exception::class.java) { BackupContents.read(text) }
        }
    }
}
