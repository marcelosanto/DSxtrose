package com.capixabaapps.dsxtrose.core

import org.junit.Assert.*
import org.junit.Test

class PlaybackTest {
    @Test fun settings() {
        assertTrue(effectiveJit(true, true))
        assertFalse(effectiveJit(false, true))
        assertFalse(effectiveJit(true, false))
        for (global in -1..3) {
            assertEquals(global, effectiveSkip(global, -1))
            assertEquals(-1, effectiveSkip(global, -2))
            for (game in 0..3) assertEquals(game, effectiveSkip(global, game))
        }
    }

    @Test fun partialWriteWrapAndMute() {
        val ring = PcmRing(8)
        val out = ShortArray(8)
        ring.offer(shortArrayOf(1,2,3,4,5,6), 6)
        ring.consume(2)
        ring.offer(shortArrayOf(7,8,9,10), 4)
        assertEquals(8, ring.peek(out))
        assertArrayEquals(shortArrayOf(3,4,5,6,7,8,9,10), out)
        ring.offer(shortArrayOf(11,12), 2)
        ring.peek(out)
        assertEquals(1L, ring.droppedFrames)
        assertArrayEquals(shortArrayOf(5,6,7,8,9,10,11,12), out)
        ring.clear()
        assertEquals(0, ring.peek(out))
    }

    @Test fun oversizedBlockKeepsLatestStereoPairs() {
        val ring = PcmRing(4)
        ring.offer(shortArrayOf(1,2,3,4,5,6), 6)
        val out = ShortArray(4)
        ring.peek(out)
        assertArrayEquals(shortArrayOf(3,4,5,6), out)
        assertEquals(1L, ring.droppedFrames)
    }

    @Test fun slowConsumerKeepsExclusiveFrame() {
        val frames = LatestFrame { IntArray(1) }
        frames.publish(frames.acquire())
        val reading = frames.take()!!
        repeat(10000) { i ->
            val next = frames.acquire()
            assertNotSame(reading, next)
            next[0] = i
            frames.publish(next)
        }
        assertEquals(0, reading[0])
        frames.recycle(reading)
        assertEquals(9999, frames.take()!![0])
        assertNull(frames.take())
    }
}
