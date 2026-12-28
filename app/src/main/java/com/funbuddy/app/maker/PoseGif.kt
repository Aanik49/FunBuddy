package com.funbuddy.app.maker

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.funbuddy.app.data.Gif
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min

/** Poses in a pose GIF. Its art file is one row of cells: the background, then the poses on nothing. */
const val POSES = 4

/** The art files are drawn for a square of this side. The words are drawn at twice the size, for the pop. */
private const val DRAWN_SIDE = 480f
private const val WORDS_FINER = 2f

/** Middle of the words, from the top. */
private const val WORDS_Y = 56f

/**
 * One picture of a pose GIF and how long it stays, in [hundredths] of a second. The pose jumps [up], in pixels of
 * [DRAWN_SIDE]; the words are [words] times their size, 0 for none, and turned [turn] degrees.
 */
data class Beat(val pose: Int, val hundredths: Int, val up: Float = 0f, val words: Float = 0f, val turn: Float = 0f)

/** Three poses tell the joke, the last one pops the words in and shakes with them. */
private val Joke = listOf(
    Beat(0, 45), Beat(0, 12, 3f), Beat(1, 11, 5f), Beat(1, 40, 2f), Beat(2, 11, 6f), Beat(2, 40, 2f),
) + listOf(0.35f, 0.8f, 1.12f, 1f).map { Beat(3, 7, 5f, it) } +
    List(5) { Beat(3, 15, it % 2 * 3f, 1f, it % 2 * 2f) } + Beat(3, 50, words = 1f)

/** Hops from pose to pose, the words on all the time. */
private val Dance = (listOf(0, 1, 2, 1, 0, 1, 2, 1, 3, 1, 3, 1)).flatMapIndexed { i, pose ->
    val turn = listOf(-2f, 0f, 2f, 0f)[i % 4]
    listOf(Beat(pose, 11, 8f, 1f, turn), Beat(pose, 11, 0f, 1f, turn))
}

val Gif.beats get() = if (dance) Dance else Joke

/** Length of one round, in hundredths of a second. */
val List<Beat>.loop get() = sumOf { it.hundredths }

/** The beat at [time], in hundredths of a second. The rounds repeat for ever. */
fun List<Beat>.at(time: Float): Beat {
    var left = time.mod(loop.toFloat())
    for (beat in this) {
        left -= beat.hundredths
        if (left < 0) return beat
    }
    return last()
}

/** A drawable at its full size, or [shrink] times smaller, a power of two. */
fun Resources.picture(art: Int, shrink: Int = 1): Bitmap =
    BitmapFactory.decodeResource(this, art, BitmapFactory.Options().apply { inSampleSize = shrink })

private val smooth = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

/**
 * Draws [beat] on [width] by [height] pixels. The screen and the file both use this. The background fills all of it;
 * poses and words stay in a square at the bottom middle. [row] and [words] are the two art files, equally shrunk.
 */
fun Canvas.drawBeat(row: Bitmap, words: Bitmap?, beat: Beat, width: Float, height: Float) {
    val cell = row.width / (POSES + 1)
    val finer = cell / DRAWN_SIDE
    val cover = max(width, height)
    save()
    clipRect(0f, 0f, width, height)
    drawBitmap(row, Rect(0, 0, cell, cell), RectF((width - cover) / 2, 0f, (width + cover) / 2, cover), smooth)
    val square = min(width, height)
    translate((width - square) / 2, height - square)
    scale(square / DRAWN_SIDE, square / DRAWN_SIDE)
    // Cells are a little taller than the square, so a jump shows no gap below.
    val left = cell * (beat.pose + 1)
    drawBitmap(row, Rect(left, 0, left + cell, row.height), RectF(0f, -beat.up, DRAWN_SIDE, row.height / finer - beat.up), smooth)
    if (words != null && beat.words > 0f) {
        val size = beat.words / WORDS_FINER / finer
        translate(DRAWN_SIDE / 2, WORDS_Y)
        rotate(beat.turn)
        scale(size, size)
        drawBitmap(words, -words.width / 2f, -words.height / 2f, smooth)
    }
    restore()
}

private fun square(row: Bitmap, words: Bitmap?, beat: Beat): Bitmap {
    val side = GIF_MAX.toInt()
    return Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBeat(row, words, beat, GIF_MAX, GIF_MAX) }
}

/** The poses of [gif] on its background without words, as photos to begin from. */
fun Resources.poses(gif: Gif): List<Bitmap> {
    val row = picture(gif.art)
    return List(POSES) { square(row, null, Beat(it, 0)) }
}

fun Resources.writePoses(out: OutputStream, gif: Gif) {
    val row = picture(gif.art)
    val words = picture(gif.words)
    val side = GIF_MAX.toInt()
    fun pixels(beat: Beat) = IntArray(side * side).also {
        val picture = square(row, words, beat)
        picture.getPixels(it, 0, side, 0, 0, side, side)
        picture.recycle()
    }
    // One set of colors for the whole GIF, so the background never flickers.
    val palette = Palette(gif.beats.distinctBy { it.pose }.map { pixels(it.copy(words = 1f)) }.reduce(IntArray::plus))
    val writer = GifWriter(out, side, side)
    for (beat in gif.beats) writer.add(pixels(beat), palette, beat.hundredths)
    writer.finish()
}
