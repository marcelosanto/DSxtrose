package com.capixabaapps.dsxtrose.core

import java.io.File
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DsxCoreTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun sameCodeAndCrcStillSeparateFiles() {
        val key = romSaveKey("content://A", null, 45)
        assertEquals(key, romSaveKey("content://A", null, 45))
        assertNotEquals(key, romSaveKey("content://B", null, 45))
        assertNotEquals(key, romSaveKey("content://A", "other.nds", 45))
        assertNotEquals(key, romSaveKey("content://A", null, 46))
    }

    @Test fun migrationDoesNotOverwriteNewProgress() {
        val old = folder.newFile("TEST.sav").apply { writeText("old") }
        folder.newFile("TEST.sav.bak").writeText("backup")
        migrateBattery(folder.root, "TEST", "rom")
        val current = File(folder.root, "rom.sav")
        assertEquals("old", current.readText())
        assertEquals("backup", File(folder.root, "rom.sav.bak").readText())
        current.writeText("new")
        migrateBattery(folder.root, "TEST", "rom")
        assertEquals("new", current.readText())
        assertEquals("old", old.readText())
    }

    @Test fun interruptedWriteKeepsPreviousSlot() {
        val slot = folder.newFile("slot_1.dss").apply { writeText("previous") }
        assertThrows(IOException::class.java) {
            atomicWrite(slot) { it.write(1); throw IOException("disk full") }
        }
        assertEquals("previous", slot.readText())
        assertEquals(1, folder.root.listFiles()!!.size)
    }

    @Test fun badSnapshotCannotReplaceValidSlot() {
        val slot = folder.newFile("autosave.dss")
        val bytes = "DSST\u0004\u0000\u0000\u0000HEAD\u0001\u0000\u0000\u0000X".toByteArray()
        writeSnapshot(slot, bytes)
        for (bad in listOf(byteArrayOf(), bytes.copyOf(16), ByteArray(50))) {
            assertThrows(IllegalArgumentException::class.java) { writeSnapshot(slot, bad) }
            assertArrayEquals(bytes, slot.readBytes())
        }
    }

    @Test fun resamplingKeepsPhaseAcrossFrameBoundaries() {
        val samples = ShortArray(1094 * 2) { (it * 17).toShort() }
        val step = 32728.5 / 44100
        val converter = StereoResampler()
        fun convert(data: ShortArray): ShortArray {
            val result = ShortArray(4000)
            return result.copyOf(converter.convert(data, data.size / 2, step, result))
        }
        val expected = convert(samples)
        converter.reset()
        val split = convert(samples.copyOfRange(0, 1094)) + convert(samples.copyOfRange(1094, samples.size))
        assertArrayEquals(expected, split)
        assertEquals(1093 / step, split.size / 2.0, 1.0)
    }

    @Test fun frameDeadlinesDoNotAccumulateRoundingErrors() {
        val clock = FrameClock(0)
        var now = 0L
        repeat(3600) {
            now += 6_000_000
            now += clock.delayMillis(now) * 1_000_000
        }
        assertEquals(3600.0 / 59.8261, now / 1e9, 0.001)
        now += 5_000_000_000L
        assertEquals(0L, clock.delayMillis(now))
        assertEquals(17L, clock.delayMillis(now))
    }

    @Test fun exitDrainsWorkBeforeReleasingAndRejectsLateInput() = runBlocking {
        val events = mutableListOf<String>()
        val released = CompletableDeferred<Unit>()
        val queue = SessionQueue { throw it }
        queue.start { events.add("destroy"); released.complete(Unit) }
        queue.post { events.add("frame") }
        queue.submit { events.add("battery") }.cancel()
        queue.close()
        queue.close()
        queue.post { events.add("touch") }
        withTimeout(3000) { released.await() }
        assertEquals(listOf("frame", "battery", "destroy"), events)
    }

    @Test fun batteryBackupSurvivesRejectedSave() {
        val file = File(folder.root, "battery/rom.sav")
        writeBattery(file, byteArrayOf(1))
        writeBattery(file, byteArrayOf(2))
        assertThrows(IllegalArgumentException::class.java) { writeBattery(file, byteArrayOf()) }
        assertArrayEquals(byteArrayOf(2), file.readBytes())
        assertArrayEquals(byteArrayOf(1), File(file.path + ".bak").readBytes())
    }

    @Test fun newSessionAwaitsPreviousRelease() = runBlocking {
        val events = mutableListOf<String>()
        val first = SessionQueue { throw it }
        val second = SessionQueue { throw it }
        val done = CompletableDeferred<Unit>()
        first.start { events.add("destroy") }
        val thread = first.submit { Thread.currentThread() }.await()
        second.start { done.complete(Unit) }
        second.post { events.add("load") }
        second.close()
        first.post {
            kotlinx.coroutines.delay(10)
            if (Thread.currentThread() === thread) events.add("flush")
        }
        first.close()
        withTimeout(3000) { done.await() }
        assertEquals(listOf("flush", "destroy", "load"), events)
    }
}
