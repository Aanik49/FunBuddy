package com.funbuddy.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class BottomBarTest {
    @Test
    fun ballCoversOnlyTheTabItSitsOn() {
        assertEquals(1f, coverage(2f, 2), 0f)
        assertEquals(0f, coverage(2f, 1), 0f)
        assertEquals(0f, coverage(2.5f, 2), 0f)
        assertEquals(0.5f, coverage(2.25f, 2), 1e-6f)
    }

    @Test
    fun springOvershootPastTheLastTabStaysInRange() {
        assertEquals(0.8f, coverage(4.1f, 4), 1e-5f)
        assertEquals(0f, coverage(-0.6f, 0), 0f)
    }
}
