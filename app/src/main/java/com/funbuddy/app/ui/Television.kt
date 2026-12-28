package com.funbuddy.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.funbuddy.app.R
import com.funbuddy.app.data.Gif
import kotlin.math.sin
import kotlin.random.Random

/** Seconds one GIF stays on, and how long the picture is noisy when the channel changes. */
private const val CHANNEL = 4.4f
private const val NOISE = 0.35f

/** Seconds of one movement, as in the grid. */
private const val LOOP = 1.1f

private val AntennaHigh = 44.dp
private val BodyHigh = 172.dp

/** Old TV that plays [gifs] one after another. Its two knobs pause it and change the channel. */
@Composable
internal fun Television(gifs: List<Gif>) = BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    var playing by rememberSaveable { mutableStateOf(true) }
    var clock by rememberSaveable { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        var last = withFrameNanos { it }
        while (playing) withFrameNanos { now ->
            clock = (clock + (now - last) / 1_000_000_000f) % (CHANNEL * gifs.size)
            last = now
        }
    }
    val channel by remember { derivedStateOf { (clock / CHANNEL).toInt().coerceAtMost(gifs.lastIndex) } }
    val gif = gifs[channel]
    Box(Modifier.width(min(maxWidth, 304.dp)).height(AntennaHigh + BodyHigh + 14.dp)) {
        Canvas(Modifier.matchParentSize()) { antennas(sin(clock * 2f) * 3f) }
        Canvas(Modifier.matchParentSize()) { cabinet() }
        Box(
            Modifier.padding(start = 26.dp, end = 92.dp, top = AntennaHigh + 24.dp).fillMaxWidth().height(BodyHigh - 48.dp).clip(RoundedCornerShape(18.dp))
                .background(Brush.radialGradient(listOf(lerp(Color(gif.color), Color.White, 0.35f), Color(gif.color)))),
            contentAlignment = Alignment.Center,
        ) {
            if (gif.posed) PoseArt(gif, Modifier.fillMaxSize()) { clock % CHANNEL * 100 }
            else Image(
                painterResource(gif.art), stringResource(gif.label),
                Modifier.padding(top = 18.dp, bottom = 8.dp).fillMaxSize().moving(gif.motion) { clock / LOOP % 1f },
            )
            Canvas(Modifier.matchParentSize()) {
                sparkle(Offset(size.width * 0.1f, size.height * 0.24f), 7.dp.toPx(), Color.White, 0.8f)
                sparkle(Offset(size.width * 0.91f, size.height * 0.7f), 6.dp.toPx(), Color.White, 0.8f)
                if (playing && clock % CHANNEL < NOISE) noise((clock * 24).toInt())
                glass()
            }
        }
        Column(
            Modifier.align(Alignment.TopEnd).padding(end = 18.dp, top = AntennaHigh + 16.dp), Arrangement.spacedBy(8.dp),
        ) {
            NextButton { clock = (channel + 1) % gifs.size * CHANNEL }
            PlayButton(playing, FunColors.Purple, Modifier.size(48.dp)) { playing = !playing }
        }
    }
}

@Composable
private fun NextButton(onClick: () -> Unit) {
    val label = stringResource(R.string.next_gif)
    Canvas(Modifier.bouncyClick(onClick).semantics { contentDescription = label }.size(48.dp).background(Color(0xE6FFFFFF), CircleShape)) {
        val u = size.width / 10
        drawPath(
            Path().apply {
                moveTo(u * 3.2f, u * 3)
                lineTo(u * 6, u * 5)
                lineTo(u * 3.2f, u * 7)
                close()
            },
            FunColors.Purple,
        )
        drawRoundRect(FunColors.Purple, Offset(u * 6.1f, u * 3), Size(u * 1.1f, u * 4), CornerRadius(u / 2))
    }
}

private val Wood = FunColors.Orange
private val Edge = Color(0xFFC4500A)
private val Metal = Color(0xFF7A6A86)

/** Two rods that lean out from the top of the cabinet and sway by [sway] degrees. */
private fun DrawScope.antennas(sway: Float) {
    val foot = Offset(size.width / 2, AntennaHigh.toPx() + 2.dp.toPx())
    for (lean in listOf(-48f, 48f)) rotate(lean + sway, foot) {
        val tip = Offset(foot.x, foot.y - 50.dp.toPx())
        drawLine(Metal, foot, tip, 3.dp.toPx(), StrokeCap.Round)
        drawCircle(Edge, 5.dp.toPx(), tip)
        drawCircle(FunColors.Sun, 3.5.dp.toPx(), tip)
    }
    drawArc(
        Edge, 180f, 180f, true, Offset(foot.x - 24.dp.toPx(), foot.y - 11.dp.toPx()), Size(48.dp.toPx(), 26.dp.toPx()),
    )
}

private fun DrawScope.cabinet() {
    val top = AntennaHigh.toPx()
    val high = BodyHigh.toPx()
    val line = 3.dp.toPx()
    drawOval(FunColors.Navy.copy(alpha = 0.12f), Offset(size.width * 0.06f, size.height - 8.dp.toPx()), Size(size.width * 0.88f, 8.dp.toPx()))
    for (x in listOf(0.17f, 0.75f)) drawRoundRect(
        Edge, Offset(size.width * x, top + high - 8.dp.toPx()), Size(26.dp.toPx(), 18.dp.toPx()), CornerRadius(5.dp.toPx()),
    )
    val body = Size(size.width - line, high - line)
    val at = Offset(line / 2, top + line / 2)
    val round = CornerRadius(30.dp.toPx())
    drawRoundRect(Brush.verticalGradient(listOf(lerp(Wood, Color.White, 0.3f), Wood, lerp(Wood, Color.Black, 0.1f)), top, top + high), at, body, round)
    drawRoundRect(Edge, at, body, round, style = Stroke(line))
    drawLine(
        Color.White.copy(alpha = 0.55f), Offset(34.dp.toPx(), top + 8.dp.toPx()), Offset(size.width - 34.dp.toPx(), top + 8.dp.toPx()), line, StrokeCap.Round,
    )
    drawRoundRect(
        Color(0xFF3A2466), Offset(15.dp.toPx(), top + 14.dp.toPx()), Size(size.width - 96.dp.toPx(), high - 28.dp.toPx()), CornerRadius(26.dp.toPx()),
    )
    // Speaker below the knobs.
    repeat(4) { i ->
        val y = top + (131 + i * 7).dp.toPx()
        drawLine(Edge, Offset(size.width - 62.dp.toPx(), y), Offset(size.width - 22.dp.toPx(), y), line, StrokeCap.Round)
    }
}

/** Grey blocks, other ones for every [seed]. */
private fun DrawScope.noise(seed: Int) {
    val random = Random(seed)
    val cell = 8.dp.toPx()
    for (y in 0..(size.height / cell).toInt()) for (x in 0..(size.width / cell).toInt()) {
        drawRect(lerp(Color(0xFF55506A), Color.White, random.nextFloat()), Offset(x * cell, y * cell), Size(cell + 1, cell + 1))
    }
}

/** Reflection on the upper left of the screen. */
private fun DrawScope.glass() = drawPath(
    Path().apply {
        lineTo(size.width * 0.42f, 0f)
        lineTo(size.width * 0.16f, size.height)
        lineTo(0f, size.height)
        close()
    },
    Color.White.copy(alpha = 0.14f),
)
