package com.funbuddy.app.ui

import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import com.funbuddy.app.funBuddy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Sun gradient with slowly turning rays. Used behind the splash and the home header. */
@Composable
fun SunRays(modifier: Modifier = Modifier) {
    val turn by rememberInfiniteTransition(label = "rays").animateFloat(
        0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "turn",
    )
    Canvas(modifier) {
        val center = Offset(size.width / 2, size.height * 0.55f)
        val reach = hypot(size.width, size.height)
        drawRect(Brush.verticalGradient(listOf(FunColors.Sun, FunColors.SunLight, FunColors.SunDeep)))
        rotate(turn, center) {
            val rays = Path()
            repeat(12) { i ->
                val a = i * PI / 6
                rays.moveTo(center.x, center.y)
                rays.lineTo(center.x + reach * cos(a).toFloat(), center.y + reach * sin(a).toFloat())
                rays.lineTo(center.x + reach * cos(a + 0.24).toFloat(), center.y + reach * sin(a + 0.24).toFloat())
                rays.close()
            }
            drawPath(rays, Brush.radialGradient(listOf(Color(0x66FFFFFF), Color.Transparent), center, reach * 0.6f))
        }
    }
}

/** A soft star or flower with a white sticker edge. */
@Composable
fun StickerStar(color: Color, size: Dp, modifier: Modifier = Modifier, points: Int = 5, depth: Float = 0.55f) =
    Canvas(modifier.size(size)) {
        val c = this.size.width / 2
        val star = Path()
        repeat(points * 2) { i ->
            val r = c * 0.66f * if (i % 2 == 0) 1f else depth
            val a = i * PI / points - PI / 2
            val p = Offset(c + r * cos(a).toFloat(), c + r * sin(a).toFloat())
            if (i == 0) star.moveTo(p.x, p.y) else star.lineTo(p.x, p.y)
        }
        star.close()
        drawPath(star, Color.White, style = Stroke(c * 0.62f, join = StrokeJoin.Round))
        drawPath(star, color, style = Stroke(c * 0.32f, join = StrokeJoin.Round))
        drawPath(star, color)
    }

/** Endless gentle float and tilt. [phase] (0..1) keeps neighbours out of step. */
fun Modifier.floating(phase: Float, rise: Dp = 7.dp, tilt: Float = 6f) = composed {
    val t by rememberInfiniteTransition(label = "float").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3000, easing = LinearEasing)), label = "t",
    )
    graphicsLayer {
        val s = sin((t + phase) * 2 * PI).toFloat()
        translationY = s * rise.toPx()
        rotationZ = s * tilt
    }
}

/** Strip behind the clock, so a page that scrolled past its header stays readable up there. */
@Composable
fun StatusStrip(show: Boolean, color: Color = FunColors.Cream) {
    val alpha by animateFloatAsState(if (show) 1f else 0f, label = "strip")
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .graphicsLayer { this.alpha = alpha }
            .background(color),
    )
}

/** A small buzz under the finger, unless the user or the phone switched that off. */
fun View.buzz() {
    if (!context.funBuddy.store.buzz) return
    // Simple motors ignore performHapticFeedback for a tap, so this asks for a plain short pulse.
    val pulse = VibrationEffect.createOneShot(BUZZ_MS, VibrationEffect.DEFAULT_AMPLITUDE)
    val motor = context.getSystemService(Vibrator::class.java)
    // Marked as touch, so the phone's own touch feedback setting still counts.
    if (Build.VERSION.SDK_INT >= 33) motor.vibrate(pulse, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
    else motor.vibrate(pulse, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build())
}

private const val BUZZ_MS = 20L

/** [action] with a [buzz], for taps that do not go through [bouncyClick]. */
@Composable
fun buzzing(action: () -> Unit): () -> Unit {
    val view = LocalView.current
    return {
        view.buzz()
        action()
    }
}

/** Tap target that squashes under the finger and springs back. */
fun Modifier.bouncyClick(onClick: () -> Unit) = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.92f else 1f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "press",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(source, indication = null, role = Role.Button, onClick = buzzing(onClick))
}

/** White letters with a thick dark edge: page titles and meme captions. */
@Composable
fun OutlinedText(text: String, style: TextStyle, modifier: Modifier = Modifier, edge: Color = Color.Black, width: Dp = 4.dp) =
    Box(modifier) {
        val stroke = Stroke(with(LocalDensity.current) { width.toPx() }, join = StrokeJoin.Round)
        val centered = style.copy(textAlign = TextAlign.Center)
        // The edge is a second copy of the text, so screen readers must skip it.
        Text(text, Modifier.clearAndSetSemantics { }, style = centered.copy(color = edge, drawStyle = stroke))
        Text(text, style = centered.copy(color = Color.White))
    }

/** Small paper pieces that fall and spin without end. */
@Composable
fun Confetti(modifier: Modifier) {
    val time by rememberInfiniteTransition(label = "confetti").animateFloat(
        0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "fall",
    )
    val colors = listOf(FunColors.Pink, FunColors.Blue, FunColors.Green, FunColors.Purple, FunColors.Sun)
    Canvas(modifier) {
        repeat(26) { i ->
            // Two unrelated steps spread the pieces evenly without lining them up.
            val fall = (time + i * 0.570f) % 1f
            val place = Offset(size.width * ((i * 0.755f) % 1f), size.height * fall)
            rotate(360f * (time * (1 + i % 3) + i * 0.2f), place) {
                drawRect(colors[i % colors.size], place, Size(10.dp.toPx(), 5.dp.toPx()), alpha = ((1f - fall) * 2f).coerceAtMost(1f))
            }
        }
    }
}
