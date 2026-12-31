package com.bond.md3elauncher.ui

/** Counts completed presses; the caller supplies monotonic time, never key-repeat events. */
class SpaceSwitchSequence {
    private var lastPress: Long? = null
    private var count = 0

    fun press(now: Long): Boolean {
        val previous = lastPress
        count = if (previous != null && now >= previous && now - previous <= 1_000L) count + 1 else 1
        lastPress = now
        if (count < 5) return false
        reset()
        return true
    }

    fun reset() {
        lastPress = null
        count = 0
    }
}
