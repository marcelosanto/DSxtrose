package com.capixabaapps.dsxtrose.core

import org.junit.Assert.*
import org.junit.Test

class DisplayTest {
    @Test fun logicalLcdSelection() {
        assertEquals(VisibleScreens.BOTH, visibleScreens(false, false))
        assertEquals(VisibleScreens.BOTH, visibleScreens(false, true))
        assertEquals(VisibleScreens.TOP, visibleScreens(true, false))
        assertEquals(VisibleScreens.BOTTOM, visibleScreens(true, true))
    }

    @Test fun presentationDoesNotHalveSlowGames() {
        for ((hz, expected) in listOf(60 to 30, 30 to 30, 24 to 24)) {
            val gate = PresentationGate(true)
            assertEquals(expected, (0 until hz).count { gate.accept(it * 1_000_000_000L / hz) })
        }
        val full = PresentationGate(false)
        repeat(60) { assertTrue(full.accept(0)) }
    }

    @Test fun latestPairNeverOverwritesDisplayedPixels() {
        val frames = LatestFrame { IntArray(2) }
        var front = frames.acquire()
        repeat(10000) { n ->
            val current = front[0]
            val producer = frames.acquire()
            assertNotSame(front, producer)
            producer.fill(n)
            frames.publish(producer)
            assertEquals(current, front[0])
            if (n % 3 == 0) {
                front = frames.exchange(front)!!
                assertArrayEquals(intArrayOf(n,n), front)
                assertNull(frames.exchange(front))
            }
        }
    }
}
