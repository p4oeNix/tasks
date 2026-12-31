package org.tasks.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tasks.TasksBuildConfig
import org.tasks.p4.P4App
import org.tasks.time.DateTime

class BackupConstantsTest {
    @Test
    fun autoBackupMatchesFilename() {
        assertTrue(BackupConstants.isBackupFile("auto.200909-0003.json"))
    }

    @Test
    fun userBackupMatchesFilename() {
        assertTrue(BackupConstants.isBackupFile("user.200909-1503.json"))
    }

    @Test
    fun ignoreCopiedFile() {
        assertFalse(BackupConstants.isBackupFile("user.200909-1503 (1).json"))
    }

    @Test
    fun getTimestampFromAutoBackupTwoDigits() {
        assertEquals(
                DateTime(2020, 9, 10, 15, 3).millis,
                BackupConstants.getTimestampFromFilename("auto.200910-1503.json")
        )
    }

    @Test
    fun getTimestampFromUserBackupTwoDigits() {
        assertEquals(
                DateTime(2020, 9, 10, 15, 3).millis,
                BackupConstants.getTimestampFromFilename("user.200910-1503.json")
        )
    }

    @Test
    fun getTimestampFromAutoBackup() {
        assertEquals(
                DateTime(2020, 9, 10, 15, 3).millis,
                BackupConstants.getTimestampFromFilename("auto.20200910T1503.json")
        )
    }

    @Test
    fun getTimestampFromUserBackup() {
        assertEquals(
                DateTime(2020, 9, 10, 15, 3).millis,
                BackupConstants.getTimestampFromFilename("user.20200910T1503.json")
        )
    }

    @Test
    fun nameHasAppVersionAndTime() {
        val time = DateTime(2026, 12, 31, 10, 30, 5)
        assertEquals("${P4App.FILE_PREFIX}-backup-settings-2026-12-31-103005.json", BackupConstants.fileName(false, time.millis))
        assertEquals("${P4App.FILE_PREFIX}-backup-settings-auto-2026-12-31-103005.json", BackupConstants.fileName(true, time.millis))
        assertEquals("to-do-p4-${TasksBuildConfig.VERSION_NAME}", P4App.FILE_PREFIX)
    }

    @Test
    fun readsItsOwnNames() {
        val time = DateTime(2026, 12, 31, 10, 30, 5)
        for (automatic in listOf(true, false)) {
            val name = BackupConstants.fileName(automatic, time.millis)
            assertTrue(BackupConstants.isBackupFile(name))
            assertEquals(automatic, BackupConstants.isAutomatic(name))
            assertEquals(time.millis, BackupConstants.getTimestampFromFilename(name))
        }
    }

    @Test
    fun onlyAutomaticBackupsAreCleanedUp() {
        assertTrue(BackupConstants.isAutomatic("auto.20261230T0100.json"))
        assertTrue(BackupConstants.isAutomatic("to-do-p4-0.12-backup-settings-auto-2026-12-31-103000.json"))
        assertFalse(BackupConstants.isAutomatic("user.20261230T0100.json"))
        assertFalse(BackupConstants.isAutomatic("to-do-p4-0.12-backup-settings-2026-12-31-103000.json"))
        assertFalse(BackupConstants.isAutomatic("to-do-p4-0.12-backup-settings-auto-2026-12-31-103000 (1).json"))
        assertFalse(BackupConstants.isAutomatic(null))
    }
}
