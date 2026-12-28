package com.funbuddy.app.maker

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.nio.ByteBuffer

private const val MASK_STEPS = 12 // each one holds up to 1 MB
private const val GHOST = 70

/** A photo and the mask that says which parts stay. All positions are photo pixels. */
class Cut(val photo: Bitmap, savedMask: ByteArray? = null) {
    val width get() = photo.width
    val height get() = photo.height

    private val mask = Bitmap.createBitmap(width, height, Bitmap.Config.ALPHA_8)
    private val canvas = Canvas(mask)
    private val pixels by lazy { IntArray(width * height).also { photo.getPixels(it, 0, width, 0, 0, width, height) } }
    private val smooth = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val ghost = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = GHOST }
    private val keepMask = Paint(smooth).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    private val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    /** Grows on every change, so a canvas that reads it draws again. */
    var stamp by mutableIntStateOf(0)
        private set

    val history: History<ByteArray>

    init {
        if (savedMask != null && savedMask.size == mask.byteCount) mask.copyPixelsFromBuffer(ByteBuffer.wrap(savedMask))
        else canvas.drawColor(Color.BLACK)
        history = History(read(), MASK_STEPS)
    }

    /** One piece of an eraser or restore stroke. Call [commit] when the finger lifts. */
    fun stroke(fromX: Float, fromY: Float, toX: Float, toY: Float, thickness: Float, restore: Boolean) {
        brush.strokeWidth = thickness
        brush.xfermode = if (restore) null else clear.xfermode
        canvas.drawLine(fromX, fromY, toX, toY, brush)
        stamp++
    }

    fun commit() = history.push(read())

    /** Drops a stroke that has not been committed. */
    fun cancel() = show(history.now)

    /** Removes everything outside the closed [loop]. */
    fun keepInside(loop: Path) {
        canvas.drawPath(Path(loop).apply { fillType = Path.FillType.INVERSE_WINDING }, clear)
        stamp++
        commit()
    }

    fun eraseLike(x: Int, y: Int, tolerance: Int) {
        val next = history.now.copyOf()
        if (floodErase(pixels, next, width, height, mask.rowBytes, x, y, tolerance) == 0) return
        history.push(next)
        show(next)
    }

    fun undo() {
        history.undo()
        show(history.now)
    }

    fun redo() {
        history.redo()
        show(history.now)
    }

    /** Draws the kept part. With [showRemoved] the removed part shows faintly, to guide the restore brush. */
    fun draw(target: Canvas, place: Matrix, showRemoved: Boolean = false) {
        if (showRemoved) target.drawBitmap(photo, place, ghost)
        val layer = target.saveLayer(null, null)
        target.concat(place)
        target.drawBitmap(photo, 0f, 0f, smooth)
        target.drawBitmap(mask, 0f, 0f, keepMask)
        target.restoreToCount(layer)
    }

    private fun show(bytes: ByteArray) {
        mask.copyPixelsFromBuffer(ByteBuffer.wrap(bytes))
        stamp++
    }

    private fun read() = ByteArray(mask.byteCount).also { mask.copyPixelsToBuffer(ByteBuffer.wrap(it)) }
}

/**
 * The part of this photo that [mask] keeps, trimmed to its edges. Null when nothing is left.
 * Done by hand: an off-screen Canvas ignores the empty parts of an ALPHA_8 mask, unlike the screen.
 */
fun Bitmap.cutOut(mask: ByteArray): Bitmap? {
    val stride = mask.size / height
    val kept = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val row = IntArray(width)
    for (y in 0 until height) {
        getPixels(row, 0, width, 0, y, width, 1)
        for (x in 0 until width) row[x] = fade(row[x], mask[y * stride + x].toInt() and 255)
        kept.setPixels(row, 0, width, 0, y, width, 1)
    }
    return kept.trimmed()
}

/** The same color with its alpha scaled by [keep], 0..255. */
internal fun fade(color: Int, keep: Int) = ((color ushr 24) * keep / 255 shl 24) or (color and 0xFFFFFF)

/** Cuts away empty edges. Null when the picture is fully see-through. */
fun Bitmap.trimmed(): Bitmap? {
    val row = IntArray(width)
    var left = width
    var right = -1
    var top = -1
    var bottom = -1
    for (y in 0 until height) {
        getPixels(row, 0, width, 0, y, width, 1)
        val first = row.indexOfFirst { it ushr 24 > FAINT }
        if (first < 0) continue
        left = minOf(left, first)
        right = maxOf(right, row.indexOfLast { it ushr 24 > FAINT })
        if (top < 0) top = y
        bottom = y
    }
    return if (top < 0) null else Bitmap.createBitmap(this, left, top, right - left + 1, bottom - top + 1)
}

private const val FAINT = 8
