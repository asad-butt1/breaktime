package com.asad.breaktime

import com.asad.breaktime.ui.StartNeed
import com.asad.breaktime.ui.missingForStart
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tapping Start leads to the first missing step: apps, then the app lock. */
class StartFlowTest {
    @Test fun noAppsComesFirst() {
        assertEquals(StartNeed.Apps, missingForStart(lockedCount = 0, lockOn = false))
        assertEquals(StartNeed.Apps, missingForStart(lockedCount = 0, lockOn = true))
    }

    @Test fun lockComesNext() = assertEquals(StartNeed.Lock, missingForStart(lockedCount = 2, lockOn = false))

    @Test fun startsWhenReady() = assertNull(missingForStart(lockedCount = 2, lockOn = true))
}
