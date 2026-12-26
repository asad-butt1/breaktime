package com.asad.breaktime.ui

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** What the sun from the app icon is doing. */
enum class SunMood {
    /** Smiles and waves. */
    Hello,

    /** Eyes closed, breathing slowly. */
    Relaxed,

    /** Arms up, with confetti. */
    Cheer,
}

/** Freezes every sun at one moment (in seconds), for screenshots. */
val LocalSunTime = compositionLocalOf<Float?> { null }

/** Seconds since the sun appeared. Stands still if animations are switched off on the phone. */
@Composable
fun rememberSunTime(mood: SunMood?): State<Float> {
    val frozen = LocalSunTime.current
    if (frozen != null || mood == null) return rememberUpdatedState(frozen ?: 0f)
    val context = LocalContext.current
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(mood) {
        if (Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (true) {
            withFrameMillis { time.floatValue = (it - start) / 1000f }
            // Breaks can last hours: breathing is slow, so far fewer pictures are enough and save battery.
            if (mood == SunMood.Relaxed) delay(60)
        }
    }
    return time
}

private val ARM = Color(0xFFF1CB76)
private val BLUSH = Color(0xFFE8925A)
private val CONFETTI = listOf(Color(0xFFE2702F), Color(0xFF245D4C), Color(0xFFFFFFFF), Color(0xFF6FB3C0), Color(0xFFF1CB76))

/** Where the sun is this moment: breathing and bouncing move it a little. */
private fun wave(t: Float, seconds: Float) = sin(2 * PI.toFloat() * t / seconds)

fun DrawScope.drawSunCharacter(center: Offset, r: Float, mood: SunMood, t: Float) {
    val ink = Palette.DeepPine
    val breath = wave(t, 5f)
    val c = when (mood) {
        SunMood.Hello -> center.copy(y = center.y + r * 0.03f * wave(t, 2.6f))
        SunMood.Relaxed -> center.copy(y = center.y + r * 0.04f * breath)
        SunMood.Cheer -> center.copy(y = center.y - r * 0.16f * abs(wave(t, 1.4f)))
    }
    val body = if (mood == SunMood.Relaxed) r * (1f + 0.025f * breath) else r

    // Glow
    drawCircle(Color(0xFFFBEFC6).copy(alpha = 0.7f), radius = body * (1.5f + 0.05f * breath), center = c)

    // Arms go behind the body.
    fun arm(side: Float, shoulderDeg: Float, handDeg: Float) {
        fun at(angle: Float, dist: Float, from: Offset) = Offset(
            from.x + side * cos(angle * PI.toFloat() / 180f) * dist,
            from.y - sin(angle * PI.toFloat() / 180f) * dist,
        )
        val shoulder = at(shoulderDeg, body * 0.9f, c)
        val hand = at(handDeg, body * 0.62f, shoulder)
        drawLine(ARM, shoulder, hand, body * 0.17f, StrokeCap.Round)
        drawCircle(ARM, body * 0.16f, hand)
    }
    when (mood) {
        SunMood.Hello -> arm(1f, 12f, 62f + 22f * wave(t, 0.9f))
        SunMood.Cheer -> {
            arm(1f, 25f, 62f + 12f * wave(t, 0.7f))
            arm(-1f, 25f, 62f - 12f * wave(t, 0.7f))
        }
        SunMood.Relaxed -> Unit
    }

    drawCircle(Palette.Sunlight, radius = body, center = c)

    // Cheeks
    listOf(-1f, 1f).forEach { drawCircle(BLUSH.copy(alpha = 0.35f), body * 0.13f, Offset(c.x + it * body * 0.56f, c.y + body * 0.18f)) }

    val eyeY = c.y - body * 0.12f
    val line = Stroke(width = body * 0.1f, cap = StrokeCap.Round)
    listOf(-1f, 1f).forEach { side ->
        val x = c.x + side * body * 0.27f
        when (mood) {
            SunMood.Hello -> {
                // The two bars of the pause sign, like in the app icon. They blink now and then.
                val phase = t % 3.4f
                val open = if (phase in 2.9f..3.1f) abs(phase - 3.0f) / 0.1f else 1f
                val w = body * 0.17f
                val h = (body * 0.46f * open).coerceAtLeast(body * 0.08f)
                drawRoundRect(ink, Offset(x - w / 2, eyeY - h / 2), Size(w, h), CornerRadius(w / 2))
            }
            SunMood.Relaxed -> drawArc(ink, 20f, 140f, false, Offset(x - body * 0.15f, eyeY - body * 0.14f), Size(body * 0.3f, body * 0.24f), style = line)
            SunMood.Cheer -> drawArc(ink, 200f, 140f, false, Offset(x - body * 0.15f, eyeY - body * 0.08f), Size(body * 0.3f, body * 0.3f), style = line)
        }
    }

    // Mouth
    val mouthY = c.y + body * 0.24f
    if (mood == SunMood.Cheer) {
        val m = Path().apply {
            moveTo(c.x - body * 0.22f, mouthY)
            lineTo(c.x + body * 0.22f, mouthY)
            cubicTo(c.x + body * 0.2f, mouthY + body * 0.34f, c.x - body * 0.2f, mouthY + body * 0.34f, c.x - body * 0.22f, mouthY)
            close()
        }
        drawPath(m, ink)
    } else {
        val half = body * if (mood == SunMood.Hello) 0.2f else 0.14f
        drawArc(ink, 20f, 140f, false, Offset(c.x - half, mouthY - half * 0.7f), Size(half * 2, half * 1.4f), style = Stroke(body * 0.085f, cap = StrokeCap.Round))
    }
}

/** Confetti that keeps falling over the whole picture. */
fun DrawScope.drawConfetti(t: Float) {
    for (i in 0 until 22) {
        val seed = (i * 0.618034f) % 1f
        val speed = 0.16f + 0.1f * ((i * 0.37f) % 1f)
        val fall = (seed * 1.7f + t * speed + i * 0.045f) % 1.15f
        val x = size.width * (((i * 0.2911f) % 1f) + 0.02f * sin(t * 2f + i))
        val y = size.height * (fall - 0.08f)
        val s = size.minDimension * 0.022f
        rotate(degrees = t * 90f + i * 40f, pivot = Offset(x, y)) {
            drawRoundRect(CONFETTI[i % CONFETTI.size], Offset(x - s, y - s / 2), Size(s * 2, s), CornerRadius(s * 0.3f))
        }
    }
}
