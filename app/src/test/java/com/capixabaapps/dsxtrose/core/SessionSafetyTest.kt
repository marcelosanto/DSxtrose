package com.capixabaapps.dsxtrose.core

import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class SessionSafetyTest {
    @Test fun hudSeparatesEmulationAndPublication() {
        assertEquals("60/30 FPS\n100%", frameHud(60, 30, 60 * FrameClock.PERIOD_NS))
        assertEquals("120/60 FPS\n200%", frameHud(120, 60, 60 * FrameClock.PERIOD_NS))
    }

    @Test fun startupCountsPartialWritesAndResets() {
        val audio = AudioStartup(44100, 3000)
        assertFalse(audio.ready(2048))
        audio.reset()
        assertFalse(audio.ready(156))
        assertTrue(audio.ready(2048))
        assertTrue(AudioStartup(44100, 128).ready(256))
    }

    @Test fun protectOrphanBackupAndEmptyFile() {
        val dir = Files.createTempDirectory("battery").toFile()
        try {
            val save = dir.resolve("test.sav")
            assertNull(readBattery(save))
            val backup = dir.resolve("test.sav.bak")
            backup.writeBytes(byteArrayOf(3))
            assertTrue(runCatching { readBattery(save) }.exceptionOrNull() is IllegalStateException)
            save.createNewFile()
            assertTrue(runCatching { readBattery(save) }.exceptionOrNull() is IllegalStateException)
            save.writeBytes(byteArrayOf(7))
            assertArrayEquals(byteArrayOf(7), readBattery(save))
            assertArrayEquals(byteArrayOf(3), backup.readBytes())
        } finally { dir.deleteRecursively() }
    }
}
