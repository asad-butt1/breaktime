package com.asad.breaktime

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.asad.breaktime.ui.BottomNav
import com.asad.breaktime.ui.BreakActiveContent
import com.asad.breaktime.ui.BreakCompleteContent
import com.asad.breaktime.ui.BreakTimeTheme
import com.asad.breaktime.ui.LocalSunTime
import com.asad.breaktime.ui.LockedAppContent
import com.asad.breaktime.ui.Palette
import com.asad.breaktime.ui.Tab
import com.asad.breaktime.ui.WelcomePage
import org.junit.Rule
import org.junit.Test
import java.io.File

/** The sun character on every screen it appears on, 3 seconds each at 10 pictures per second. */
class SunTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        showSystemUi = false,
        snapshotHandler = FullResHandler(File("build/sun-frames")),
    )

    private val endsAt = 1_762_701_122_000L

    private fun frames(name: String, content: @Composable () -> Unit) {
        for (i in 0 until 30) {
            paparazzi.snapshot("sun_${name}_%02d".format(i)) {
                CompositionLocalProvider(LocalSunTime provides i / 10f) {
                    BreakTimeTheme { Box(Modifier.fillMaxSize().background(Palette.Parchment)) { content() } }
                }
            }
        }
    }

    @Test fun welcome() = frames("1welcome") { WelcomePage({}, {}) }

    @Test fun active() = frames("2break") {
        Scaffold(containerColor = Palette.Parchment, bottomBar = { BottomNav(Tab.Break) {} }) { p ->
            BreakActiveContent(endsAt, 0.62f, 18 * 60_000L + 42_000L, "Go for a 10-minute walk. No phone needed.", {}, Modifier.padding(p))
        }
    }

    @Test fun locked() = frames("3locked") {
        LockedAppContent("Instagram", null, endsAt, 0.62f, 18 * 60_000L + 42_000L, "Take three slow breaths.", {})
    }

    @Test fun complete() = frames("4complete") { BreakCompleteContent(30, 3, {}, {}) }
}
