package com.funbuddy.app.ui.maker

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import com.funbuddy.app.maker.Board
import com.funbuddy.app.maker.Kind
import com.funbuddy.app.maker.Layer
import com.funbuddy.app.maker.Part
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.sounding
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Touches that hit no layer. Places are in canvas widths. */
internal interface Ground {
    fun tap(at: Offset)
    fun pull(start: Offset, by: Offset, zoom: Float)
}

private enum class Grip { Move, Delete, Turn }

/** [tall] is the canvas height for a width of 1. */
private fun Part.corner(side: Float, tall: Float, right: Boolean, bottom: Boolean, inset: Float): Offset {
    val turn = layer.angle * PI / 180
    // Tiny layers get a bigger box, so the two handles never sit on top of each other.
    val dx = max(halfWidth * side, inset * 1.6f) * if (right) 1 else -1
    val dy = max(halfHeight * side, inset * 1.6f) * if (bottom) 1 else -1
    return Offset(
        (layer.x * side + dx * cos(turn) - dy * sin(turn)).toFloat().coerceIn(inset, side - inset),
        (layer.y * side + dx * sin(turn) + dy * cos(turn)).toFloat().coerceIn(inset, side * tall - inset),
    )
}

/** The picture being made. Layers move, resize and turn here; [draw] paints everything below the handles. */
@Composable
internal fun LayerCanvas(
    model: Board,
    label: String,
    onEditText: (Layer) -> Unit,
    modifier: Modifier,
    onTouch: () -> Unit = {},
    ground: Ground? = null,
    extraActions: List<CustomAccessibilityAction> = emptyList(),
    draw: DrawScope.() -> Unit,
) {
    val picked = model.design.layers.find { it.id == model.selected }
    val accent = LocalAccent.current
    val below by rememberUpdatedState(ground)
    val crumple = sounding(Sound.Delete)
    fun delete(layer: Layer) {
        crumple()
        model.delete(layer)
    }
    val actions = picked?.let { layer ->
        fun action(@StringRes name: Int, run: () -> Unit): @Composable () -> CustomAccessibilityAction = {
            CustomAccessibilityAction(stringResource(name)) { run(); true }
        }
        fun change(next: Layer) = model.change(model.design.replace(next.kept(model.height)))
        listOf(
            action(R.string.delete) { delete(layer) },
            action(R.string.bigger) { change(layer.copy(scale = layer.scale * 1.2f)) },
            action(R.string.smaller) { change(layer.copy(scale = layer.scale / 1.2f)) },
            action(R.string.turn) { change(layer.copy(angle = layer.angle + 15f)) },
        ).map { it() }
    }.orEmpty()

    Canvas(
        modifier
            .systemGestureExclusion()
            .semantics {
                contentDescription = label
                customActions = actions + extraActions
            }
            .pointerInput(model) {
                val inset = HANDLE.dp.toPx()
                awaitEachGesture {
                    val side = size.width.toFloat() // read each time: a new layout changes the canvas
                    val tall = model.height
                    val start = awaitFirstDown().position
                    onTouch()
                    val shown = model.parts()
                    val before = shown.find { it.layer.id == model.selected }
                    val slack = 8.dp.toPx() / side
                    fun Part.touched() = layer.covers(start.x / side, start.y / side, halfWidth + slack, halfHeight + slack)
                    fun Part?.near(right: Boolean, bottom: Boolean) =
                        this != null && (corner(side, tall, right, bottom, inset) - start).getDistance() < 24.dp.toPx()
                    val grip = when {
                        before.near(right = true, bottom = true) -> Grip.Turn
                        before.near(right = false, bottom = false) -> Grip.Delete
                        else -> Grip.Move
                    }
                    // The picked layer keeps the touch even when another one lies over it.
                    val target = if (grip != Grip.Move || before?.touched() == true) before else shown.lastOrNull { it.touched() }
                    model.selected = target?.layer?.id
                    var layer = target?.layer
                    var moved = false
                    val middle = target?.let { Offset(it.layer.x * side, it.layer.y * side) } ?: Offset.Zero
                    val arm = start - middle
                    try {
                        do {
                            val event = awaitPointerEvent()
                            val now = event.changes.first().position
                            val held = layer
                            if (held != null) {
                                val next = if (event.changes.count { it.pressed } > 1) {
                                    moved = true
                                    val pan = event.calculatePan() / side
                                    held.copy(
                                        x = held.x + pan.x, y = held.y + pan.y,
                                        scale = held.scale * event.calculateZoom(), angle = held.angle + event.calculateRotation(),
                                    )
                                } else if (moved || (now - start).getDistance() > viewConfiguration.touchSlop) {
                                    moved = true
                                    val step = event.changes.first().positionChange() / side
                                    val from = target!!.layer
                                    val reach = now - middle
                                    when (grip) {
                                        Grip.Turn -> held.copy(
                                            scale = from.scale * reach.getDistance() / arm.getDistance().coerceAtLeast(1f),
                                            angle = from.angle + ((atan2(reach.y, reach.x) - atan2(arm.y, arm.x)) * 180 / PI).toFloat(),
                                        )
                                        Grip.Move -> held.copy(x = held.x + step.x, y = held.y + step.y)
                                        Grip.Delete -> held
                                    }
                                } else held
                                layer = next.kept(tall)
                                if (moved) model.drag(model.design.replace(next.kept(tall)))
                            } else if (moved || event.changes.count { it.pressed } > 1 || (now - start).getDistance() > viewConfiguration.touchSlop) {
                                moved = true
                                below?.pull(start / side, event.calculatePan() / side, event.calculateZoom())
                            }
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        if (!moved && target == null) below?.tap(start / side)
                        else if (!moved && target != null) {
                            if (grip == Grip.Delete) delete(target.layer)
                            else if (target.layer.kind == Kind.Text && target.layer.id == before?.layer?.id) onEditText(target.layer)
                        }
                    } finally {
                        model.drop()
                    }
                }
            },
    ) {
        draw()
        model.parts().find { it.layer.id == picked?.id }?.let { handles(it, accent, model.height) }
    }
}

private const val HANDLE = 15

private fun DrawScope.handles(part: Part, accent: Color, tall: Float) {
    val inset = HANDLE.dp.toPx()
    val middle = Offset(part.layer.x * size.width, part.layer.y * size.width)
    val half = Offset(max(part.halfWidth * size.width, inset * 1.6f), max(part.halfHeight * size.width, inset * 1.6f))
    rotate(part.layer.angle, middle) {
        drawRoundRect(
            accent, middle - half, Size(half.x * 2, half.y * 2), CornerRadius(8.dp.toPx()),
            style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))),
        )
    }
    val line = 2.5.dp.toPx()
    val r = 5.dp.toPx()
    fun knob(center: Offset, color: Color) {
        drawCircle(Color.White, inset, center)
        drawCircle(color, inset - 2.dp.toPx(), center)
    }
    val delete = part.corner(size.width, tall, right = false, bottom = false, inset)
    knob(delete, FunColors.Red)
    drawLine(Color.White, delete + Offset(-r, -r), delete + Offset(r, r), line, StrokeCap.Round)
    drawLine(Color.White, delete + Offset(r, -r), delete + Offset(-r, r), line, StrokeCap.Round)
    val turn = part.corner(size.width, tall, right = true, bottom = true, inset)
    knob(turn, accent)
    // A two-headed slanted arrow: pull to resize and turn.
    drawLine(Color.White, turn + Offset(-r, -r), turn + Offset(r, r), line, StrokeCap.Round)
    for (end in listOf(-1f, 1f)) {
        val tip = turn + Offset(r * end, r * end)
        drawLine(Color.White, tip, tip - Offset(r * end, 0f), line, StrokeCap.Round)
        drawLine(Color.White, tip, tip - Offset(0f, r * end), line, StrokeCap.Round)
    }
}
