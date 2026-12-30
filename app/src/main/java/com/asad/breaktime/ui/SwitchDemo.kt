package com.asad.breaktime.ui

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Length of one round of the animation, in seconds. */
const val DEMO_SECONDS = 9.6f

private const val SCENE_2 = 2.4f
private const val SCENE_3 = 4.8f
private const val TAP_SWITCH = 6.1f
private const val TAP_ALLOW = 7.5f

/** Which of the three steps (0, 1, 2) the animation shows at [t] seconds. */
fun demoStep(t: Float): Int = when {
    t < SCENE_2 -> 0
    t < SCENE_3 -> 1
    else -> 2
}

private class FingerStop(val at: Float, val x: Float, val y: Float)

/** Where the finger is, in dp inside the little screen. It rests between stops with equal positions. */
private val FINGER = listOf(
    FingerStop(0.4f, 190f, 212f),
    FingerStop(1.3f, 150f, 158f), FingerStop(2.5f, 150f, 158f),
    FingerStop(3.3f, 150f, 114f), FingerStop(4.9f, 150f, 114f),
    FingerStop(5.7f, 205f, 78f), FingerStop(6.6f, 205f, 78f),
    FingerStop(7.2f, 178f, 166f),
)
private val TAPS = listOf(1.6f, 3.8f, TAP_SWITCH, TAP_ALLOW)

/** 0 before [from], 1 after [to], smooth in between. */
private fun ramp(t: Float, from: Float, to: Float): Float {
    val x = ((t - from) / (to - from)).coerceIn(0f, 1f)
    return x * x * (3 - 2 * x)
}

private fun fingerAt(t: Float): Pair<Float, Float> {
    if (t <= FINGER.first().at) return FINGER.first().x to FINGER.first().y
    for ((a, b) in FINGER.zipWithNext()) {
        if (t <= b.at) {
            val k = ramp(t, a.at, b.at)
            return (a.x + (b.x - a.x) * k) to (a.y + (b.y - a.y) * k)
        }
    }
    return FINGER.last().x to FINGER.last().y
}

/**
 * A looping picture of the phone's Settings that shows exactly what to tap, with the same three
 * steps written underneath. [at] freezes it at one moment (used for screenshots).
 */
@Composable
fun SwitchGuide(at: Float? = null) {
    val context = LocalContext.current
    var clock by remember { mutableFloatStateOf(at ?: 0f) }
    if (at == null) {
        LaunchedEffect(Unit) {
            val still = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
            if (still) {
                // Animations are switched off on this phone: show one still picture per step.
                val moments = floatArrayOf(1.4f, 3.5f, TAP_SWITCH - 0.2f, DEMO_SECONDS - 0.6f)
                var i = 0
                while (true) {
                    clock = moments[i++ % moments.size]
                    delay(3000)
                }
            } else {
                val start = withFrameMillis { it }
                while (true) withFrameMillis { clock = ((it - start) / 1000f) % DEMO_SECONDS }
            }
        }
    }
    val t = at ?: clock

    MiniSettings(t, Modifier.fillMaxWidth())
    Spacer(Modifier.height(14.dp))
    val now = demoStep(t)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GuideStep(1, "Tap Installed apps", "Some phones call it Downloaded apps.", now == 0)
        GuideStep(2, "Tap BreakTime app lock", null, now == 1)
        GuideStep(3, "Switch it on, then tap Allow", "BreakTime opens again by itself.", now == 2)
    }
}

@Composable
private fun GuideStep(number: Int, title: String, body: String?, active: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) Palette.SoftSage else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(if (active) Palette.Forest else Palette.SoftSage),
            contentAlignment = Alignment.Center,
        ) {
            Text("$number", style = MaterialTheme.typography.labelMedium, color = if (active) Color.White else Palette.Forest)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Palette.DeepPine)
            if (body != null) Text(body, style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
        }
    }
}

private val SCREEN_W = 244.dp
private val SCREEN_H = 226.dp

@Composable
private fun MiniSettings(t: Float, modifier: Modifier) {
    // Decorative: the steps below say the same thing for screen readers. Text keeps one size here,
    // so the finger always lands on the right spot even with large system text.
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
        Box(
            modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Palette.MorningSky)
                .padding(top = 18.dp)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.TopCenter,
        ) {
            // The top part of a phone, cut off by the card's bottom edge.
            Box(
                Modifier
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Palette.DeepPine)
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp),
            ) {
                Box(
                    Modifier
                        .size(SCREEN_W, SCREEN_H)
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(Palette.Parchment),
                ) {
                    Scene(appear = 1f, leave = ramp(t, SCENE_2 - 0.3f, SCENE_2)) { AccessibilityList(t) }
                    Scene(ramp(t, SCENE_2 - 0.1f, SCENE_2 + 0.25f), ramp(t, SCENE_3 - 0.3f, SCENE_3)) { InstalledAppsList(t) }
                    Scene(ramp(t, SCENE_3 - 0.1f, SCENE_3 + 0.25f), 0f) { SwitchScreen(t) }
                    Finger(t)
                }
            }
        }
    }
}

@Composable
private fun Scene(appear: Float, leave: Float, content: @Composable BoxScope.() -> Unit) {
    val alpha = appear * (1f - leave)
    if (alpha <= 0f) return
    Box(Modifier.fillMaxSize().alpha(alpha).offset(x = (24f * (1f - appear) - 24f * leave).dp), content = content)
}

@Composable
private fun BoxScope.Title(text: String) = Text(
    text,
    style = MaterialTheme.typography.titleSmall,
    color = Palette.DeepPine,
    modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 18.dp),
)

/** One settings row. Without a [label] it's a grey placeholder, so the eye goes to the right one. */
@Composable
private fun MiniRow(index: Int, label: String? = null, sub: String? = null, pressed: Float = 0f, barWidth: Dp = 90.dp) {
    Row(
        Modifier
            .offset(x = 10.dp, y = (48 + 44 * index).dp)
            .size(SCREEN_W - 20.dp, 40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (label != null) lerp(Palette.Sunlight, Palette.SageDeep, pressed) else Palette.Card)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (label == null) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(Palette.Line))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.width(barWidth).height(7.dp).clip(CircleShape).background(Palette.Line))
        } else {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.DeepPine, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (sub != null) Text(sub, style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Palette.DeepPine, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun BoxScope.AccessibilityList(t: Float) {
    Title("Accessibility")
    MiniRow(0)
    MiniRow(1, barWidth = 120.dp)
    MiniRow(2, "Installed apps", pressed = pressAt(t, TAPS[0]))
    MiniRow(3, barWidth = 70.dp)
}

@Composable
private fun BoxScope.InstalledAppsList(t: Float) {
    Title("Installed apps")
    MiniRow(0, barWidth = 110.dp)
    MiniRow(1, "BreakTime app lock", sub = "Off", pressed = pressAt(t, TAPS[1]))
    MiniRow(2, barWidth = 80.dp)
    MiniRow(3)
}

@Composable
private fun BoxScope.SwitchScreen(t: Float) {
    val on = ramp(t, TAP_ALLOW + 0.25f, TAP_ALLOW + 0.5f)
    val dialog = ramp(t, TAP_SWITCH + 0.15f, TAP_SWITCH + 0.4f) * (1f - ramp(t, TAP_ALLOW + 0.1f, TAP_ALLOW + 0.3f))
    Title("BreakTime app lock")
    Row(
        Modifier
            .offset(x = 10.dp, y = 54.dp)
            .size(SCREEN_W - 20.dp, 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(lerp(Palette.Sunlight, Palette.SoftSage, on))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (on > 0.5f) "On" else "Off", style = MaterialTheme.typography.labelLarge, color = Palette.DeepPine, modifier = Modifier.weight(1f))
        Box(
            Modifier.size(40.dp, 24.dp).clip(CircleShape).background(lerp(Color(0xFFB8C2BB), Palette.Forest, on)),
        ) {
            Box(Modifier.offset(x = (3f + 16f * on).dp, y = 3.dp).size(18.dp).clip(CircleShape).background(Color.White))
        }
    }
    if (dialog > 0f) {
        Box(Modifier.fillMaxSize().alpha(dialog).background(Color(0x40173D34)))
        Column(
            Modifier
                .offset(x = 14.dp, y = (108f + 16f * (1f - dialog)).dp)
                .width(SCREEN_W - 28.dp)
                .alpha(dialog)
                .clip(RoundedCornerShape(16.dp))
                .background(Palette.Card)
                .padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.height(40.dp), contentAlignment = Alignment.Center) {
                Text("Allow BreakTime app lock?", style = MaterialTheme.typography.labelMedium, color = Palette.DeepPine, maxLines = 1)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(lerp(Palette.Sunlight, Palette.SageDeep, pressAt(t, TAP_ALLOW))),
                contentAlignment = Alignment.Center,
            ) { Text("Allow", style = MaterialTheme.typography.labelLarge, color = Palette.DeepPine) }
            Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                Text("Deny", style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
            }
        }
    }
    val done = ramp(t, TAP_ALLOW + 0.6f, TAP_ALLOW + 0.95f)
    if (done > 0f) {
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = 124.dp).alpha(done),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.scale(0.6f + 0.4f * done).size(44.dp).clip(CircleShape).background(Palette.Forest),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(26.dp)) }
            Spacer(Modifier.height(6.dp))
            Text("All done", style = MaterialTheme.typography.labelLarge, color = Palette.DeepPine)
        }
    }
}

/** 0 to 1 and back around a tap at [tap] seconds. */
private fun pressAt(t: Float, tap: Float): Float = ramp(t, tap - 0.12f, tap) * (1f - ramp(t, tap + 0.2f, tap + 0.5f))

/** A round "fingertip" with a ring that spreads out on each tap. */
@Composable
private fun Finger(t: Float) {
    val visible = ramp(t, 0.1f, 0.5f) * (1f - ramp(t, TAP_ALLOW + 0.3f, TAP_ALLOW + 0.6f))
    if (visible <= 0f) return
    val (x, y) = fingerAt(t)
    TAPS.forEach { tap ->
        val k = ((t - tap) / 0.5f)
        if (k in 0f..1f) {
            val r = 13f + 15f * k
            Box(
                Modifier
                    .offset(x = (x - r).dp, y = (y - r).dp)
                    .size((r * 2).dp)
                    .alpha(1f - k)
                    .border(2.dp, Palette.Flame, CircleShape),
            )
        }
    }
    val press = TAPS.maxOf { pressAt(t, it) }
    Box(
        Modifier
            .offset(x = (x - 13f).dp, y = (y - 13f).dp)
            .size(26.dp)
            .alpha(visible)
            .scale(1f - 0.22f * press)
            .clip(CircleShape)
            .background(Palette.Flame.copy(alpha = 0.75f))
            .border(2.dp, Color.White, CircleShape),
    )
}
