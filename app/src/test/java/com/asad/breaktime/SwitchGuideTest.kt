package com.asad.breaktime

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.asad.breaktime.ui.BreakTimeTheme
import com.asad.breaktime.ui.DEMO_SECONDS
import com.asad.breaktime.ui.Palette
import com.asad.breaktime.ui.SetupPage
import com.asad.breaktime.ui.demoStep
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Renders the setup animation frame by frame (10 per second), so it can be checked as a video. */
class SwitchGuideTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        showSystemUi = false,
        snapshotHandler = FullResHandler(File("build/guide-frames")),
    )

    @Test fun frames() {
        for (i in 0 until (DEMO_SECONDS * 10).toInt()) {
            paparazzi.snapshot("guide_%03d".format(i)) {
                BreakTimeTheme {
                    Box(Modifier.fillMaxSize().background(Palette.Parchment)) {
                        SetupPage(false, false, {}, {}, {}, {}, {}, pendingMinutes = 30, guideAt = i / 10f)
                    }
                }
            }
        }
    }

    @Test fun stepsFollowTheAnimation() = assertEquals(listOf(0, 1, 2, 2), listOf(1f, 3f, 6f, 9f).map(::demoStep))
}
