package com.bond.md3elauncher.ui

import org.junit.Assert.*
import org.junit.Test

class SpaceSwitchSequenceTest {
    @Test fun exactlyFivePressesWithInclusiveOneSecondGapsSwitchOnce() {
        val sequence = SpaceSwitchSequence()
        (0L..3L).forEach { assertFalse(sequence.press(it * 1_000)) }
        assertTrue(sequence.press(4_000))
        assertFalse(sequence.press(4_001))
    }

    @Test fun aLongerGapStartsANewSequence() {
        val sequence = SpaceSwitchSequence()
        assertFalse(sequence.press(0))
        assertFalse(sequence.press(100))
        assertFalse(sequence.press(1_101))
        assertFalse(sequence.press(1_201))
        assertFalse(sequence.press(1_301))
        assertFalse(sequence.press(1_401))
        assertTrue(sequence.press(1_501))
    }

    @Test fun resetDropsPartialSequence() {
        val sequence = SpaceSwitchSequence()
        repeat(4) { assertFalse(sequence.press(it.toLong())) }
        sequence.reset()
        assertFalse(sequence.press(4))
        assertFalse(sequence.press(5))
    }
}
