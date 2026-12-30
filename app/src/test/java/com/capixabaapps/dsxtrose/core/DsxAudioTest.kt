package com.capixabaapps.dsxtrose.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class DsxAudioTest {
    @Test fun stereoChannelsSurviveRateChangesAndEmptyBatches() {
        val resampler = StereoResampler()
        val output = ShortArray(16)
        val initial = shortArrayOf(-100, 100)
        assertEquals(0, resampler.convert(initial, 1, 0.5, output))
        assertEquals(0, resampler.convert(shortArrayOf(), 0, 0.5, output))
        val count = resampler.convert(shortArrayOf(100, -100), 1, 0.5, output)
        assertArrayEquals(shortArrayOf(-100, 100, 0, 0), output.copyOf(count))
        val afterSwitch = resampler.convert(shortArrayOf(200, -200, 300, -300), 2, 1.5, output)
        assertArrayEquals(shortArrayOf(100, -100, 250, -250), output.copyOf(afterSwitch))
        resampler.reset()
        assertEquals(0, resampler.convert(initial, 1, 0.5, output))
    }

    @Test fun fullNativeBuffersFitBothSpuRatesWithoutDrift() {
        val input = ShortArray(4096 * 2)
        val output = ShortArray(16384)
        for (period in listOf(2048, 1408)) {
            val step = 67_027_964.0 / period / 44_100.0
            val resampler = StereoResampler()
            var frames = 0
            repeat(32) { frames += resampler.convert(input, 4096, step, output) / 2 }
            assertEquals((4096 * 32 - 1) / step, frames.toDouble(), 1.0)
        }
    }
}
