package com.funbuddy.app.ui.maker

import android.graphics.Matrix
import android.graphics.Path
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.funbuddy.app.R
import com.funbuddy.app.maker.Cut
import com.funbuddy.app.maker.MakerModel
import com.funbuddy.app.ui.FunColors
import com.funbuddy.app.ui.PageTitle
import kotlin.math.min

private enum class CutTool(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Lasso(R.string.lasso, R.drawable.ic_lasso),
    TapErase(R.string.tap_erase, R.drawable.ic_wand),
    Eraser(R.string.eraser, R.drawable.ic_eraser),
    Restore(R.string.restore, R.drawable.ic_brush),
}

private const val MAX_ZOOM = 8f

@Composable
internal fun CutPage(model: MakerModel, onBack: () -> Unit) {
    val cut = model.cut
    var tool by rememberSaveable { mutableStateOf(CutTool.Lasso) }
    var brush by rememberSaveable { mutableFloatStateOf(28f) }
    var tolerance by rememberSaveable { mutableFloatStateOf(32f) }
    MakerFrame(PageTitle.CutOut, onBack, onNext = model::next) {
        // The page still shows for a moment while it slides away after the project closed.
        if (cut != null) EditorLayout(
            canvas = { CutCanvas(cut, tool, brush, tolerance.toInt(), model::touch, it) },
            controls = {
                ControlRow(
                    cut.history.canUndo, cut.history.canRedo,
                    onUndo = { cut.undo(); model.touch() }, onRedo = { cut.redo(); model.touch() },
                ) {
                    when (tool) {
                        CutTool.Lasso -> Hint(R.string.lasso_how)
                        CutTool.TapErase -> LabelledSlider(R.string.tap_erase_size, tolerance, 4f..110f) { tolerance = it }
                        else -> LabelledSlider(R.string.brush_size, brush, 8f..72f) { brush = it }
                    }
                }
                ToolTray { CutTool.entries.forEach { ToolButton(it.icon, it.label, it == tool) { tool = it } } }
            },
        )
    }
}

/** Where the photo sits on the canvas: photo pixel p shows at p * [scale] + [offset]. */
private data class Spot(val scale: Float, val offset: Offset) {
    fun toPhoto(point: Offset) = (point - offset) / scale
}

private fun fit(cut: Cut, canvas: Size): Spot {
    val scale = min(canvas.width / cut.width, canvas.height / cut.height)
    return Spot(scale, Offset((canvas.width - cut.width * scale) / 2, (canvas.height - cut.height * scale) / 2))
}

/** Zooms around the fingers. The middle of the canvas always stays on the photo. */
private fun Spot.pinched(cut: Cut, canvas: Size, middle: Offset, pan: Offset, zoom: Float): Spot {
    val whole = fit(cut, canvas)
    val next = (scale * zoom).coerceIn(whole.scale, whole.scale * MAX_ZOOM)
    if (next == whole.scale) return whole
    val moved = middle - (middle - offset) * (next / scale) + pan
    val center = Offset(canvas.width / 2, canvas.height / 2)
    return Spot(next, Offset(moved.x.coerceIn(center.x - cut.width * next, center.x), moved.y.coerceIn(center.y - cut.height * next, center.y)))
}

/** [brush] is in dp on screen, so zooming in makes it finer on the photo. */
@Composable
private fun CutCanvas(cut: Cut, tool: CutTool, brush: Float, tolerance: Int, onChanged: () -> Unit, modifier: Modifier) {
    val label = stringResource(R.string.cut_canvas)
    // Null shows the whole photo, whatever size the canvas has.
    var zoomed by remember(cut) { mutableStateOf<Spot?>(null) }
    var lasso by remember(cut) { mutableStateOf(emptyList<Offset>()) }
    var finger by remember(cut) { mutableStateOf<Offset?>(null) }
    val matrix = remember { Matrix() }

    Canvas(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .systemGestureExclusion()
            .semantics { contentDescription = label }
            .pointerInput(cut, tool, brush, tolerance) {
                val thickness = brush.dp.toPx()
                val canvas = size.toSize()
                awaitEachGesture {
                    val spot = { zoomed ?: fit(cut, canvas) }
                    val start = awaitFirstDown().position
                    var last = start
                    var drawing = true
                    val brushing = tool == CutTool.Eraser || tool == CutTool.Restore
                    fun paint(to: Offset) {
                        val a = spot().toPhoto(last)
                        val b = spot().toPhoto(to)
                        cut.stroke(a.x, a.y, b.x, b.y, thickness / spot().scale, tool == CutTool.Restore)
                    }
                    try {
                        if (brushing) paint(start)
                        if (brushing) finger = start
                        if (tool == CutTool.Lasso) lasso = listOf(spot().toPhoto(start))
                        do {
                            val event = awaitPointerEvent()
                            if (event.changes.count { it.pressed } > 1) {
                                // A second finger means zoom: take back what the first one drew.
                                if (drawing && brushing) cut.cancel()
                                drawing = false
                                lasso = emptyList()
                                finger = null
                                val middle = event.calculateCentroid(useCurrent = false)
                                zoomed = spot().pinched(cut, canvas, middle, event.calculatePan(), event.calculateZoom())
                            } else if (drawing) {
                                val now = event.changes.first().position
                                if (brushing && now != last) paint(now)
                                if (brushing) finger = now
                                if (tool == CutTool.Lasso) lasso = lasso + spot().toPhoto(now)
                                last = now
                            }
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                        if (drawing) {
                            when (tool) {
                                CutTool.Lasso -> loop(lasso, viewConfiguration.touchSlop * 3 / spot().scale)?.let(cut::keepInside)
                                CutTool.TapErase -> if ((last - start).getDistance() < viewConfiguration.touchSlop * 2) {
                                    spot().toPhoto(start).let { cut.eraseLike(it.x.toInt(), it.y.toInt(), tolerance) }
                                }
                                else -> cut.commit()
                            }
                            onChanged()
                        }
                        drawing = false
                    } finally {
                        // The system can take the touch away in the middle of a stroke.
                        if (drawing && brushing) cut.cancel()
                        lasso = emptyList()
                        finger = null
                    }
                }
            },
    ) {
        cut.stamp
        checkerboard(12.dp.toPx())
        val spot = zoomed ?: fit(cut, size)
        matrix.setScale(spot.scale, spot.scale)
        matrix.postTranslate(spot.offset.x, spot.offset.y)
        drawIntoCanvas { cut.draw(it.nativeCanvas, matrix, showRemoved = tool == CutTool.Restore) }
        if (lasso.size > 1) {
            val line = Path().apply {
                lasso.forEachIndexed { i, p -> (p * spot.scale + spot.offset).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
            }.asComposePath()
            drawPath(line, Color.White, style = Stroke(5.dp.toPx()))
            val dash = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 6.dp.toPx()))
            drawPath(line, FunColors.Purple, style = Stroke(3.dp.toPx(), pathEffect = dash))
        }
        finger?.let {
            drawCircle(Color.White, brush.dp.toPx() / 2, it, style = Stroke(3.dp.toPx()))
            drawCircle(FunColors.Purple, brush.dp.toPx() / 2, it, style = Stroke(1.5.dp.toPx()))
        }
    }
}

/** The closed lasso, or null when the finger hardly moved and would wipe the photo by accident. */
private fun loop(points: List<Offset>, least: Float): Path? {
    if (points.size < 3) return null
    val wide = points.maxOf { it.x } - points.minOf { it.x }
    val high = points.maxOf { it.y } - points.minOf { it.y }
    if (min(wide, high) < least) return null
    return Path().apply {
        points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        close()
    }
}
