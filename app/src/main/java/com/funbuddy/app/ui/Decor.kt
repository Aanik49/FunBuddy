package com.funbuddy.app.ui

import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import com.funbuddy.app.funBuddy
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.delay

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

/** Strip beside the camera hole, so a page that scrolled past its header stays readable up there. */
@Composable
fun StatusStrip(show: Boolean, color: Color = FunColors.Cream) {
    val alpha by animateFloatAsState(if (show) 1f else 0f, label = "strip")
    Box(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.safeDrawing)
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

/** [action] with a [sound]. */
@Composable
fun sounding(sound: Sound, action: () -> Unit = {}): () -> Unit {
    val sounds = LocalContext.current.funBuddy.sounds
    return {
        sounds.play(sound)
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

/**
 * Shiny card in [color]: dark on the left, where the white text is, with soft circles and stars on the right. [shade] is
 * how dark; [light] is how much lighter it gets, 0 for white text that runs all the way. Low cards have no room for [stars].
 */
fun Modifier.glossy(color: Color, shade: Float = 0.15f, light: Float = 0.25f, stars: Boolean = true) = clip(RoundedCornerShape(24.dp)).drawBehind {
    val deep = lerp(color, Color.Black, shade)
    drawRect(Brush.horizontalGradient(0f to deep, 0.4f to deep, 1f to lerp(color, Color.White, light)))
    val mist = Color.White.copy(alpha = 0.14f)
    drawCircle(mist, 76.dp.toPx(), Offset(size.width - 34.dp.toPx(), 8.dp.toPx()))
    drawCircle(mist, 92.dp.toPx(), Offset(size.width - 84.dp.toPx(), size.height + 20.dp.toPx()))
    if (stars) for ((x, y, r) in CardStars) sparkle(Offset(size.width - x.dp.toPx(), size.height * y), r.dp.toPx(), Color.White, 0.7f)
}

/** Distance from the right edge, height in parts of the card, size. */
private val CardStars = listOf(Triple(20, 0.16f, 7), Triple(150, 0.14f, 6), Triple(196, 0.88f, 5))

/** Now and then a band of light slides over it. [phase] (0..1) sets when. */
fun Modifier.shine(phase: Float) = composed {
    val time by rememberInfiniteTransition(label = "shine").animateFloat(
        0f, 1f, infiniteRepeatable(tween(5200, easing = LinearEasing)), label = "light",
    )
    drawWithContent {
        drawContent()
        val pass = ((time + 1f - phase) % 1f) * 5f // the light is on its way for a fifth of the time
        if (pass < 1f) {
            val wide = 70.dp.toPx()
            val x = -wide * 2 + (size.width + wide * 3) * pass
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.3f), Color.Transparent), Offset(x, 0f), Offset(x + wide, wide * 0.4f),
                ),
            )
        }
    }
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

/** Two hills from [top], at its highest, to the bottom edge: [back] and [front] go from left to right. */
fun DrawScope.hills(
    top: Float, back: List<Color> = listOf(FunColors.Sun, FunColors.SunLight), front: List<Color> = listOf(FunColors.SunDeep, FunColors.Sun),
) {
    val deep = size.height - top
    fun hill(color: Brush, from: Float, bend: Float, to: Float) = drawPath(
        Path().apply {
            moveTo(0f, top + deep * from)
            quadraticTo(size.width * 0.45f, top + deep * bend, size.width, top + deep * to)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        },
        color,
    )
    hill(Brush.horizontalGradient(back), 0f, 0.6f, 0f)
    hill(Brush.horizontalGradient(front), 0.3f, 0.5f, 1f)
}

/**
 * Ground for the end of a short page. A small Buddy pops up behind it, now here, now there, under twinkling stars.
 * The whole scene grows with [buddy], his width.
 */
@Composable
fun BuddyHills(buddy: Dp) {
    val up = remember { Animatable(0f) }
    var place by remember { mutableFloatStateOf(0.5f) }
    LaunchedEffect(Unit) {
        while (true) {
            up.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 180f))
            delay(4500)
            up.animateTo(0f, tween(350))
            delay(350)
            place = when (place) { 0.5f -> 0.88f; 0.88f -> 0.12f; else -> 0.5f }
        }
    }
    val bar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val sky = buddy * 0.85f
    val ground = buddy * 0.63f + bar
    // Only decoration, so screen readers skip it.
    BoxWithConstraints(Modifier.fillMaxWidth().height(sky + ground).clipToBounds().clearAndSetSemantics { }) {
        Twinkles(Modifier.matchParentSize(), FunColors.Sun)
        val left = (maxWidth - buddy) * place
        val middle = (left + buddy / 2) / maxWidth
        val surface = sky + ground * dip(middle)
        Mascot(
            Modifier.width(buddy).offset { IntOffset(left.roundToPx(), (surface - buddy * 0.77f).roundToPx()) }
                .graphicsLayer { translationY = (1f - up.value) * buddy.toPx() },
        )
        Canvas(Modifier.matchParentSize()) { hills(size.height - ground.toPx()) }
    }
}

/** How deep the back one of the [hills] lies at [x], both in parts of the whole. */
private fun dip(x: Float) = 1.2f * x * (1 - x)

/** A small Buddy on [PlayHills]: [at] is his place from the left, [roam] how far he runs from there, [hop] how high he jumps. */
private class Player(@DrawableRes val art: Int, val at: Float, val roam: Float = 0f, val hop: Dp = 0.dp, val tilt: Float = 0f)

private val Players = listOf(
    Player(R.drawable.buddy_runs, 0.1f, roam = 0.13f, hop = 5.dp, tilt = 5f), Player(R.drawable.buddy_sits, 0.42f, tilt = 6f),
    Player(R.drawable.buddy_jumps, 0.64f, hop = 24.dp), Player(R.drawable.buddy_dances, 0.85f, hop = 3.dp, tilt = 11f),
)

/** Ground for the end of Profile, with small Buddies who play on its edge. */
@Composable
fun PlayHills(modifier: Modifier = Modifier) {
    val time by rememberInfiniteTransition(label = "play").animateFloat(
        0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "time",
    )
    val sky = 52.dp
    val buddy = 54.dp
    // Only decoration, so screen readers skip it.
    Box(modifier.fillMaxWidth().height(sky + bottomBarSpace() + 56.dp).clearAndSetSemantics { }) {
        Canvas(Modifier.matchParentSize()) { hills(sky.toPx()) }
        var wide by remember { mutableIntStateOf(0) }
        val ground = bottomBarSpace() + 56.dp
        Box(Modifier.fillMaxWidth().onSizeChanged { wide = it.width })
        for (player in Players) Image(
            painterResource(player.art), null,
            Modifier.size(buddy).graphicsLayer {
                val turn = time * 2 * PI.toFloat()
                val x = player.at + player.roam * (1 - cos(turn)) / 2
                val slope = 1.2f * (1 - 2 * x) * ground.toPx() / wide.coerceAtLeast(1)
                transformOrigin = TransformOrigin(0.5f, 1f)
                translationX = wide * x - size.width / 2
                translationY = sky.toPx() + ground.toPx() * dip(x) - size.height + 4.dp.toPx() - player.hop.toPx() * abs(sin(2 * turn))
                rotationZ = Math.toDegrees(atan(slope).toDouble()).toFloat() + player.tilt * sin(2 * turn)
                if (player.roam > 0f && sin(turn) < 0) scaleX = -1f // on his way back
            },
        )
    }
}

/** Ground in the [color] of a maker, for the end of its start page. A full Buddy stands on it and does the work of that maker. */
@Composable
fun WorkHills(color: Color, pose: Pose) {
    fun tint(white: Float) = lerp(color, Color.White, white)
    val bar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val sky = 84.dp
    val ground = 72.dp + bar
    val buddy = 88.dp
    val tall = buddy * (pose.height / 256f)
    // Only decoration, so screen readers skip it.
    BoxWithConstraints(Modifier.fillMaxWidth().height(sky + ground).clearAndSetSemantics { }) {
        Twinkles(Modifier.matchParentSize(), tint(0.35f))
        val middle = 0.76f
        val feet = sky + ground * dip(middle) + 12.dp
        Canvas(Modifier.matchParentSize()) {
            hills(sky.toPx(), listOf(tint(0.6f), tint(0.45f)), listOf(tint(0.1f), tint(0.3f)))
            drawOval(FunColors.Navy.copy(alpha = 0.16f), Offset(size.width * middle - 34.dp.toPx(), (feet - 9.dp).toPx()), Size(68.dp.toPx(), 12.dp.toPx()))
        }
        val runs = pose.legs == Legs.Run
        Mascot(
            Modifier.offset(maxWidth * middle - buddy / 2, feet - tall).width(buddy)
                .floating(0f, rise = if (runs) 5.dp else 0.dp, tilt = if (runs) 5f else 2f),
            pose,
        )
    }
}

/** Ground for the end of Settings. A small Buddy with a gear rocks on it, then hops. */
@Composable
fun GearHills() {
    val time by rememberInfiniteTransition(label = "gear").animateFloat(
        0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "time",
    )
    val sky = 64.dp
    val ground = 72.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val buddy = 86.dp
    // Only decoration, so screen readers skip it.
    BoxWithConstraints(Modifier.fillMaxWidth().height(sky + ground).clearAndSetSemantics { }) {
        Canvas(Modifier.matchParentSize()) { hills(sky.toPx()) }
        val middle = 0.76f
        Image(
            painterResource(R.drawable.buddy_gear), null,
            Modifier.offset(maxWidth * middle - buddy / 2, sky + ground * dip(middle) + 12.dp - buddy).size(buddy).graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                // Two swings, then four hops. Both start and end at rest, so the change does not jump.
                val wave = sin(time * 8 * PI.toFloat())
                if (time < 0.5f) rotationZ = 9f * wave else translationY = -10.dp.toPx() * abs(wave)
            },
        )
    }
}

/** Stars that come and go. */
@Composable
private fun Twinkles(modifier: Modifier, color: Color) {
    val time by rememberInfiniteTransition(label = "stars").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "twinkle",
    )
    Canvas(modifier) {
        TwinklePlaces.forEachIndexed { i, (x, y) ->
            val glow = 0.5f + 0.5f * sin((time + i * 0.23f) * 2 * PI).toFloat()
            sparkle(Offset(size.width * x, size.height * y), (5 + i % 3 * 2).dp.toPx() * (0.6f + 0.4f * glow), color, 0.35f + 0.65f * glow)
        }
    }
}

/** Places of the stars, in parts of the width and height. */
private val TwinklePlaces = listOf(0.07f to 0.24f, 0.22f to 0.42f, 0.33f to 0.12f, 0.67f to 0.16f, 0.8f to 0.4f, 0.94f to 0.2f)

internal fun DrawScope.sparkle(at: Offset, r: Float, color: Color, alpha: Float) = drawPath(
    Path().apply {
        moveTo(at.x, at.y - r * 1.4f)
        quadraticTo(at.x, at.y, at.x + r, at.y)
        quadraticTo(at.x, at.y, at.x, at.y + r * 1.4f)
        quadraticTo(at.x, at.y, at.x - r, at.y)
        quadraticTo(at.x, at.y, at.x, at.y - r * 1.4f)
    },
    color, alpha,
)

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
