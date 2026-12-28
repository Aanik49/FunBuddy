package com.funbuddy.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Each picture fills a square of side [art]. [active] is true while its page is in front.

@Composable
fun WelcomeArt(art: Dp, active: Boolean) = Box(Modifier.size(art)) {
    Mascot(Modifier.align(Alignment.TopCenter).width(art * 0.86f))
    Prop(art, active, 0, -0.35f, 0.2f, -9f) { Image(painterResource(R.drawable.ic_heart_card), null, Modifier.size(art * 0.24f)) }
    Prop(art, active, 1, 0.36f, 0.17f, 9f) { Image(painterResource(R.drawable.ic_photo), null, Modifier.size(art * 0.24f)) }
    Prop(art, active, 2, -0.06f, 0.33f, 4f) { StickerCard(R.drawable.sticker_cool_kitten, art * 0.35f, FunColors.SunLight, FunColors.Sun) }
    Prop(art, active, 3, 0.3f, 0.38f, -4f) {
        Text(
            stringResource(R.string.lol),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier
                .border(6.dp, Color.White, RoundedCornerShape(50))
                .padding(4.dp)
                .background(FunColors.Navy, RoundedCornerShape(50))
                .padding(3.dp)
                .background(FunColors.Sun, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun StickerMemeArt(art: Dp, active: Boolean) = Box(Modifier.size(art)) {
    Sparkles(art)
    Prop(art, active, 0, -0.35f, -0.26f, -10f) { StickerCard(R.drawable.sticker_cool_kitten, art * 0.27f, FunColors.SunLight, FunColors.Sun) }
    Prop(art, active, 1, -0.36f, 0.12f, -8f) { StickerCard(R.drawable.sticker_thumbs_up, art * 0.25f, Color(0xFFFFC9DF), Color(0xFFFFA3C8)) }
    Mascot(Modifier.align(Alignment.TopCenter).offset(x = art * -0.04f, y = art * 0.07f).width(art * 0.72f), Pose.Pencil)
    Prop(art, active, 2, 0.14f, -0.41f, 8f) { Image(painterResource(R.drawable.ic_heart), null, Modifier.size(art * 0.14f)) }
    Prop(art, active, 3, 0.41f, 0f, 10f) { Image(painterResource(R.drawable.art_star), null, Modifier.size(art * 0.16f)) }
    Prop(art, active, 5, 0.2f, 0.31f, 8f, flip = true) {
        Box(contentAlignment = Alignment.BottomCenter) {
            StickerCard(R.drawable.sticker_happy_puppy, art * 0.36f, Color(0xFFA9DC7C), Color(0xFF4FA85B))
            OutlinedText(stringResource(R.string.so_funny), MaterialTheme.typography.titleMedium, Modifier.padding(bottom = 10.dp))
        }
    }
}

@Composable
fun GifArt(art: Dp, active: Boolean) = Box(Modifier.size(art)) {
    val time = rememberInfiniteTransition(label = "film")
    val turn by time.animateFloat(0f, 1f, infiniteRepeatable(tween(16_000, easing = LinearEasing)), label = "turn")
    val hop by time.animateFloat(0f, 1f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "hop")
    val pictures = listOf(R.drawable.sticker_jump, R.drawable.sticker_laugh, R.drawable.sticker_thumbs_up, R.drawable.sticker_love)
        .map { ImageBitmap.imageResource(it) }

    Sparkles(art)
    Canvas(Modifier.fillMaxSize()) { film(turn, pictures, front = false) }
    Mascot(
        Modifier.align(Alignment.TopCenter).width(art * 0.74f).graphicsLayer { translationY = -hop * 12.dp.toPx() },
    )
    Canvas(Modifier.fillMaxSize()) { film(turn, pictures, front = true) }
    Prop(art, active, 2, 0.12f, 0.36f, 7f) {
        Box(
            Modifier.graphicsLayer {
                scaleX = 1f + hop * 0.04f
                scaleY = scaleX
            },
        ) {
            Box(
                Modifier
                    .padding(end = 14.dp, bottom = 14.dp)
                    .size(art * 0.34f, art * 0.26f)
                    .background(Color.White, RoundedCornerShape(18.dp))
                    .padding(5.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFF45BDF5), FunColors.Blue)), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(art * 0.09f)) {
                    val triangle = Path().apply {
                        moveTo(size.width * 0.15f, 0f)
                        lineTo(size.width, size.height / 2)
                        lineTo(size.width * 0.15f, size.height)
                        close()
                    }
                    drawPath(triangle, Color.White)
                    drawPath(triangle, Color.White, style = Stroke(6.dp.toPx(), join = StrokeJoin.Round))
                }
            }
            Text(
                stringResource(R.string.gif),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .background(Color(0xFF5420B0), RoundedCornerShape(12.dp))
                    .padding(2.dp)
                    .background(FunColors.Purple, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    }
}

/** A thing that pops out of the middle to ([x], [y]), given as fractions of [art] from the center. */
@Composable
private fun BoxScope.Prop(
    art: Dp, active: Boolean, order: Int, x: Float, y: Float, tilt: Float, flip: Boolean = false,
    content: @Composable () -> Unit,
) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) {
            delay(120L + order * 110L)
            pop.animateTo(1f, spring(0.5f, Spring.StiffnessLow))
        } else {
            pop.animateTo(0f, tween(250))
        }
    }
    Box(
        Modifier
            .align(Alignment.Center)
            .graphicsLayer {
                translationX = art.toPx() * x * pop.value
                translationY = art.toPx() * y * pop.value
                rotationZ = tilt * pop.value
                rotationY = if (flip) (1f - pop.value) * 180f else 0f
                cameraDistance = 16f
                scaleX = pop.value.coerceAtLeast(0f)
                scaleY = scaleX
            }
            .floating(order * 0.23f, rise = 4.dp, tilt = 2.5f),
    ) { content() }
}

@Composable
private fun StickerCard(sticker: Int, size: Dp, top: Color, bottom: Color) = Image(
    painterResource(sticker),
    contentDescription = null,
    modifier = Modifier
        .size(size)
        .background(Color.White, RoundedCornerShape(20.dp))
        .padding(5.dp)
        .background(Brush.verticalGradient(listOf(top, bottom)), RoundedCornerShape(16.dp))
        .padding(4.dp),
)

@Composable
private fun Sparkles(art: Dp) = Canvas(Modifier.size(art).floating(0.4f, rise = 5.dp, tilt = 1.5f)) {
    fun sparkle(x: Float, y: Float, r: Float) {
        val c = Offset(size.width * x, size.height * y)
        val reach = size.width * r
        val star = Path().apply {
            moveTo(c.x, c.y - reach)
            quadraticTo(c.x, c.y, c.x + reach, c.y)
            quadraticTo(c.x, c.y, c.x, c.y + reach)
            quadraticTo(c.x, c.y, c.x - reach, c.y)
            quadraticTo(c.x, c.y, c.x, c.y - reach)
        }
        drawPath(star, Color(0xFFF9B64A))
    }
    sparkle(0.33f, 0.05f, 0.035f)
    sparkle(0.03f, 0.42f, 0.03f)
    sparkle(0.95f, 0.32f, 0.028f)
    sparkle(0.93f, 0.78f, 0.04f)
    sparkle(0.12f, 0.12f, 0.022f)
}

private const val FRAMES = 8

/**
 * Half of a film loop that circles Buddy. A point on the loop has an angle and a height; angles
 * 0..PI are the near half, the rest is behind him. [turn] 0..1 is one full round.
 */
private fun DrawScope.film(turn: Float, pictures: List<ImageBitmap>, front: Boolean) =
    rotate(-7f, Offset(size.width / 2, size.height * 0.64f)) {
        val center = Offset(size.width / 2, size.height * 0.64f)
        val rx = size.width * 0.47f
        val ry = size.width * 0.085f
        val band = size.width * 0.25f
        val low = if (front) 0f else PI.toFloat()
        val high = low + PI.toFloat()

        fun point(angle: Float, v: Float) =
            Offset(center.x + rx * cos(angle), center.y + ry * sin(angle) + (v - 0.5f) * band)

        fun patch(from: Float, to: Float, top: Float, bottom: Float): Path? {
            val a = from.coerceIn(low, high)
            val b = to.coerceIn(low, high)
            if (b - a < 0.004f) return null
            val steps = ((b - a) / 0.1f).toInt() + 1
            return Path().apply {
                for (i in 0..steps) point(a + (b - a) * i / steps, top).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
                for (i in steps downTo 0) point(a + (b - a) * i / steps, bottom).let { lineTo(it.x, it.y) }
                close()
            }
        }

        val strip = patch(low, high, 0f, 1f) ?: return@rotate
        drawPath(strip, if (front) Color(0xFF7B57C4) else Color(0xFFA58CDB))
        drawPath(strip, Color(0xFF4B2F8A), style = Stroke(size.width * 0.007f, join = StrokeJoin.Round))

        val full = 2 * PI.toFloat()
        val step = full / FRAMES
        // Two rounds of frames, so the ones that wrap past a full turn are drawn as well.
        for (i in -FRAMES until FRAMES * 2) {
            val start = (i + turn * FRAMES) * step
            if (start > high || start + step < low) continue
            patch(start + step * 0.05f, start + step * 0.95f, 0.2f, 0.8f)
                ?.let { drawPath(it, if (front) Color(0xFFF1E8FF) else Color(0xFFD5C7F3)) }
            for (hole in 0 until 6) {
                val a = start + step * (hole + 0.3f) / 6
                val b = start + step * (hole + 0.7f) / 6
                patch(a, b, 0.06f, 0.14f)?.let { drawPath(it, Color(0xFFFFF4DC)) }
                patch(a, b, 0.86f, 0.94f)?.let { drawPath(it, Color(0xFFFFF4DC)) }
            }
            val middle = start + step / 2
            val facing = abs(sin(middle))
            if (front && middle in low..high && facing > 0.2f) {
                val side = band * 0.56f
                val at = point(middle, 0.5f)
                val picture = pictures[i.mod(pictures.size)]
                drawImage(
                    picture,
                    dstOffset = IntOffset((at.x - side * facing / 2).roundToInt(), (at.y - side / 2).roundToInt()),
                    dstSize = IntSize((side * facing).roundToInt(), side.roundToInt()),
                )
            }
        }
    }
