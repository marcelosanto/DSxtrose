package com.capixabaapps.dsxtrose.core

import org.junit.Assert.*
import org.junit.Test

class DsxFrameTest {
    @Test fun autoOnlySkipsWhenBehindAndAlwaysRequestsRecovery() {
        val policy = FramePolicy(-1, 1)
        val clock = FrameClock(0)
        val period = FrameClock.PERIOD_NS
        clock.delayMillis(period)
        assertEquals(0, policy.next(0, clock.late))
        clock.delayMillis(3 * period)
        assertEquals(-1, policy.next(0, clock.late))
        assertEquals(0, policy.next(0, true))
        clock.delayMillis(50 * period)
        assertEquals(0, policy.next(0, clock.late))
    }

    @Test fun fixedModesAreIndependentOfClockDebt() {
        for (setting in 0..3) {
            val policy = FramePolicy(setting, 1)
            repeat(20) { assertEquals(setting, policy.next(0, it % 2 == 1)) }
        }
    }

    @Test fun turboRequestsTheFinalFrameOneStepAhead() {
        for (steps in 2..4) {
            val policy = FramePolicy(-1, steps)
            var drawn = true
            var count = 0
            repeat(60) {
                repeat(steps) { index ->
                    if (drawn) count++
                    if (index == steps - 1) assertTrue(drawn)
                    drawn = policy.next(index, false) == 0
                }
            }
            assertEquals(61, count) // primeiro quadro e final de cada lote
        }
    }
}
