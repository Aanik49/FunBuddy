package com.funbuddy.app.ui.keyboard

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.funbuddy.app.R
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.Mascot
import com.funbuddy.app.ui.Pose
import com.funbuddy.app.ui.floating
import com.funbuddy.app.ui.popIn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val BadgeSize = 64.dp
private val BuddyWidth = 62.dp
private val BuddyHeight = 69.dp

private enum class Step(
    @DrawableRes val icon: Int, val color: Color, @StringRes val title: Int, @StringRes val how: Int, @StringRes val button: Int?,
) {
    TurnOn(R.drawable.ic_power, FunColors.Green, R.string.step_on, R.string.step_on_how, R.string.step_on_button),
    Choose(R.drawable.ic_keys, FunColors.Purple, R.string.step_choose, R.string.step_choose_how, R.string.step_choose_button),
    Try(R.drawable.ic_sticker, FunColors.Pink, R.string.step_try, R.string.step_try_how, null),
}

/** The three steps on a winding path to a flag. Buddy stands at the step that is next and walks on when it is done. */
@Composable
internal fun StepPath(setup: Setup, onStep: (Setup) -> Unit) {
    val walk by animateFloatAsState(setup.ordinal.toFloat(), tween(WALK_MS), label = "walk")
    // Where each step and, last, the flag lies. Steps change height, and path and Buddy follow.
    val stops = remember { mutableStateListOf(*Array(Step.entries.size + 1) { Rect.Zero }) }
    fun Modifier.stop(i: Int) = onGloballyPositioned { stops[i] = Rect(it.positionInParent(), it.size.toSize()) }

    Box {
        Column(Modifier.drawBehind { trail(stops, setup.ordinal) }, Arrangement.spacedBy(30.dp)) {
            Step.entries.forEachIndexed { i, step ->
                StepRow(i, step, setup, Modifier.stop(i)) { onStep(setup) }
            }
            Box(Modifier.stop(Step.entries.size).fillMaxWidth(), Alignment.CenterEnd) {
                Flag(Modifier.padding(end = 6.dp).popIn(Step.entries.size).floating(0f, rise = 0.dp, tilt = 3f))
            }
        }
        Mascot(
            Modifier.offset {
                val feet = feet(walk, stops, BadgeSize.toPx() / 2, BuddyHeight.toPx())
                val hop = abs(sin(walk * PI * 6)).toFloat() * 9.dp.toPx()
                IntOffset((feet.x - BuddyWidth.toPx() / 2).toInt(), (feet.y - BuddyHeight.toPx() - hop).toInt())
            }.width(BuddyWidth).clearAndSetSemantics { },
            Pose.Jump, glow = false,
        )
    }
}

@Composable
private fun StepRow(index: Int, step: Step, setup: Setup, modifier: Modifier, onClick: () -> Unit) {
    val done = index < setup.ordinal
    val next = index == setup.ordinal
    val badge = @Composable {
        Column {
            Box(
                Modifier.popIn(index).size(BadgeSize).background(if (done) DeepGreen else step.color, CircleShape)
                    .padding(5.dp).border(2.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(if (done) R.drawable.ic_check else step.icon), null, Modifier.size(32.dp), tint = Color.White)
            }
            if (next) Spacer(Modifier.size(BadgeSize, BuddyHeight)) // Buddy stands here
        }
    }
    val left = index % 2 == 0
    Row(modifier.fillMaxWidth().animateContentSize(), Arrangement.spacedBy(16.dp)) {
        if (left) badge()
        Column(
            Modifier.weight(1f).heightIn(min = BadgeSize).popIn(index), Arrangement.Center,
            if (left) Alignment.Start else Alignment.End,
        ) {
            val align = if (left) TextAlign.Start else TextAlign.End
            Text(
                stringResource(R.string.step_title, index + 1, stringResource(step.title)),
                style = MaterialTheme.typography.titleLarge, textAlign = align,
            )
            Text(
                stringResource(if (done) R.string.step_done else step.how), style = MaterialTheme.typography.bodyLarge,
                color = if (done) DeepGreen else FunColors.Navy, textAlign = align,
            )
            if (next && step.button != null) GreenButton(step.button, Modifier.padding(top = 12.dp), onClick)
        }
        if (!left) badge()
    }
}

/** Middle of the badge of stop [i]. The badges take turns: left, right, left. */
private fun badge(stops: List<Rect>, i: Int, radius: Float): Offset {
    val x = if (i % 2 == 0) stops[i].left + radius else stops[i].right - radius
    return Offset(x, stops[i].top + radius)
}

/** From below stop [i] over to the top of the next badge, all in the gap between the two. */
private fun Path.wayOn(stops: List<Rect>, i: Int, radius: Float) {
    val from = Offset(badge(stops, i, radius).x, stops[i].bottom)
    val to = Offset(badge(stops, i + 1, radius).x, stops[i + 1].top)
    lineTo(from.x, from.y)
    cubicTo(from.x, to.y, to.x, from.y, to.x, to.y)
}

/** Where Buddy's feet are: [walk] is 0 at the first step, 1 at the second, and between them on the path. */
private fun feet(walk: Float, stops: List<Rect>, radius: Float, tall: Float): Offset {
    fun stand(i: Int) = badge(stops, i, radius) + Offset(0f, radius + tall)
    val i = walk.toInt()
    val part = walk - i
    if (part == 0f) return stand(i)
    val way = Path().apply {
        // The step he leaves shrinks behind him, so he may already stand below it.
        stand(i).let { moveTo(it.x, it.y.coerceAtMost(stops[i].bottom)) }
        wayOn(stops, i, radius)
        stand(i + 1).let { lineTo(it.x, it.y) }
    }
    return PathMeasure().run {
        setPath(way, false)
        getPosition(length * part)
    }
}

/** Soft mounds and the dotted path, green as far as [finished] steps. */
private fun DrawScope.trail(stops: List<Rect>, finished: Int) {
    val flag = stops.last()
    if (flag.isEmpty) return // not laid out yet
    val radius = BadgeSize.toPx() / 2
    val dots = Stroke(4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 10.dp.toPx())))
    val edge = 40.dp.toPx() // past the page margin, so a phone shows half a mound
    for (i in 0..<stops.lastIndex) {
        val start = badge(stops, i, radius)
        val base = stops[i].bottom + 14.dp.toPx()
        val high = 58.dp.toPx()
        val from = size.width / 2
        val top = if (start.x < from) size.width + edge else -edge
        val mound = Path().apply {
            moveTo(from, base)
            quadraticTo((from + top) / 2, base - high, top, base - high)
            quadraticTo(top + (top - from) / 2, base - high, 2 * top - from, base)
            close()
        }
        drawPath(mound, Brush.verticalGradient(listOf(FunColors.Sun.copy(alpha = 0.32f), FunColors.Sun.copy(alpha = 0f)), base - high, base))
        val way = Path().apply {
            moveTo(start.x, start.y)
            if (i + 1 < stops.lastIndex) wayOn(stops, i, radius)
            else {
                val pole = Offset(flag.right - 58.dp.toPx(), flag.bottom - 3.dp.toPx())
                lineTo(start.x, stops[i].bottom)
                cubicTo(start.x, pole.y, (start.x + pole.x) / 2, pole.y, pole.x, pole.y)
            }
        }
        drawPath(way, if (i < finished) FunColors.Green else Color(0xFFC9BFAE), style = dots)
    }
}

/** Finish flag with two rows of checks. */
@Composable
private fun Flag(modifier: Modifier) = Canvas(modifier.size(46.dp, 52.dp)) {
    val pole = 4.dp.toPx()
    val cell = Size((size.width - pole) / 4, size.height * 0.17f)
    repeat(12) { n ->
        val column = n % 4
        val row = n / 4
        val wave = sin(column * 0.9).toFloat() * 3.dp.toPx()
        val color = if ((column + row) % 2 == 0) FunColors.Navy else Color.White
        drawRect(color, Offset(pole + column * cell.width, 4.dp.toPx() + row * cell.height + wave), cell)
    }
    drawLine(FunColors.Orange, Offset(pole / 2, pole / 2), Offset(pole / 2, size.height - pole / 2), pole, StrokeCap.Round)
}
