package com.funbuddy.app.maker

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.ColorUtils
import com.funbuddy.app.R
import com.funbuddy.app.data.Meme
import com.funbuddy.app.data.StarterArt
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Side of a finished sticker, the size chat apps ask for. */
const val STICKER_SIZE = 512

// Text and emoji are drawn for a canvas this wide: twice the finished size, so growing them stays sharp.
private const val DRAWN_FOR = 1024f
private const val TEXT_SIZE = 190f
private const val TEXT_EDGE = 30f
private const val EMOJI_SIZE = 300f
private const val BORDER_STEPS = 24
private const val NAVY = 0xFF0B1B4D.toInt()

/** A layer with its picture, ready to draw. [detail] is the one of the [Pictures] that made it. */
class Part(val layer: Layer, val picture: Bitmap, detail: Int = 1) {
    /** Canvas widths per picture pixel. */
    val unit = layer.scale * when (layer.kind) {
        Kind.Photo -> 0.86f / max(picture.width, picture.height)
        Kind.Art, Kind.Own -> 0.42f / max(picture.width, picture.height)
        Kind.Text, Kind.Emoji -> 1f / (DRAWN_FOR * detail)
    }
    val halfWidth = picture.width * unit / 2
    val halfHeight = picture.height * unit / 2
}

/**
 * Makes the picture of a text, emoji or art layer and remembers it. Use from one thread.
 * [detail] makes words and emoji that many times finer, for bigger finished pictures.
 */
class Pictures(private val context: Context, val detail: Int = 1) {
    private data class Key(val kind: Kind, val value: String, val color: Int)

    private val made = HashMap<Key, Bitmap>()
    private val bars = HashMap<String, Bitmap>()

    fun of(layer: Layer): Bitmap = made.getOrPut(Key(layer.kind, layer.value, layer.color)) {
        when (layer.kind) {
            Kind.Text -> text(layer.value, layer.color)
            Kind.Emoji -> emoji(layer.value)
            Kind.Art -> StarterArt[layer.value]?.let { BitmapFactory.decodeResource(context.resources, it) }
            Kind.Photo, Kind.Own -> null // the project holds these
        }?.trimmed() ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    }

    fun clear() {
        made.clear()
        bars.clear()
    }

    private fun lettering() = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = context.resources.getFont(R.font.baloo_da_2)
        fontVariationSettings = "'wght' 800"
    }

    private fun lines(words: String, paint: TextPaint, width: Int) = StaticLayout.Builder.obtain(words, 0, words.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(0f, 0.8f)
        .build()

    /** The white caption bar of a meme. Long captions get smaller letters, in two lines at most. */
    fun bar(words: String): Bitmap = bars.getOrPut(words) {
        val width = (DRAWN_FOR * detail).toInt()
        val height = (width * BAR).roundToInt()
        val paint = lettering().apply {
            color = NAVY
            textSize = height * 0.52f
        }
        val room = (width * 0.92f).toInt()
        var layout = lines(words, paint, room)
        while ((layout.lineCount > 2 || layout.height > height * 0.94f) && paint.textSize > height * 0.12f) {
            paint.textSize *= 0.93f
            layout = lines(words, paint, room)
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            val canvas = Canvas(it)
            canvas.drawColor(android.graphics.Color.WHITE)
            canvas.translate((width - room) / 2f, (height - layout.height) / 2f)
            layout.draw(canvas)
        }
    }

    /** Letter size that keeps [words] on one line. Below 0.6 of [biggest] a second line is fine. */
    private fun shortened(words: String, biggest: Float, width: Int): Float {
        val paint = lettering().apply { textSize = biggest }
        val typed = words.lines().size // line breaks the user made stay
        fun allowed() = if (paint.textSize >= biggest * 0.6f) typed else typed + 1
        while (lines(words, paint, width).lineCount > allowed() && paint.textSize > biggest * 0.1f) paint.textSize *= 0.94f
        return paint.textSize
    }

    private fun text(words: String, color: Int): Bitmap {
        val widest = DRAWN_FOR * detail * 0.86f
        val biggest = TEXT_SIZE * detail
        val size = shortened(words, biggest, widest.toInt())
        val outline = TEXT_EDGE * detail * size / biggest
        val paint = lettering().apply {
            textSize = size
            strokeWidth = outline
            strokeJoin = Paint.Join.ROUND
        }
        val width = ceil(min(Layout.getDesiredWidth(words, paint), widest)).toInt().coerceAtLeast(1)
        val layout = lines(words, paint, width)
        val edge = outline.toInt()
        // Tall Bangla signs may pass the line box, so the picture gets a full spare edge all round.
        val picture = Bitmap.createBitmap(width + edge * 2, layout.height + edge * 4, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        canvas.translate(edge.toFloat(), edge * 2f)
        paint.style = Paint.Style.STROKE
        paint.color = NAVY
        layout.draw(canvas)
        paint.style = Paint.Style.FILL
        paint.color = color
        layout.draw(canvas)
        return picture
    }

    private fun emoji(value: String): Bitmap {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = EMOJI_SIZE * detail }
        val box = paint.fontMetrics
        val picture = Bitmap.createBitmap(
            ceil(paint.measureText(value)).toInt().coerceAtLeast(1), ceil(box.bottom - box.top).toInt(), Bitmap.Config.ARGB_8888,
        )
        Canvas(picture).drawText(value, 0f, -box.top, paint)
        return picture
    }
}

private val plain = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
private val white = Paint(plain).apply { colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN) }

/**
 * Draws a sticker on a square of [side] pixels. The screen and the saved file both use this, so what
 * you see is what you get. The white edge is every layer in white, drawn around a small circle.
 * [phase], 0 to 1, is how far moving layers are in their move; null draws them at rest.
 */
fun Canvas.drawSticker(parts: List<Part>, border: Float, side: Float, phase: Float? = null) {
    if (border > 0f) repeat(BORDER_STEPS) { step ->
        val turn = step * 2 * PI / BORDER_STEPS
        val dx = (cos(turn) * border * side).toFloat()
        val dy = (sin(turn) * border * side).toFloat()
        parts.forEach { drawPart(it, side, dx, dy, white) }
    }
    parts.forEach { drawPart(it, side, 0f, 0f, plain, phase) }
}

private fun Canvas.drawPart(part: Part, side: Float, dx: Float, dy: Float, paint: Paint, phase: Float? = null) {
    save()
    translate(part.layer.x * side + dx, part.layer.y * side + dy)
    rotate(part.layer.angle)
    scale(part.unit * side, part.unit * side)
    if (phase != null) part.layer.motion?.pose(phase)?.let {
        // Layers stand on their lower edge, so they turn and stretch from there.
        val foot = part.picture.height / 2f
        translate(0f, foot - it.lift(part.picture.width.toFloat(), part.picture.height.toFloat()))
        rotate(it.turn)
        scale(it.wide, it.high)
        translate(0f, -foot)
    }
    drawBitmap(part.picture, -part.picture.width / 2f, -part.picture.height / 2f, paint)
    restore()
}

fun render(parts: List<Part>, border: Float, side: Int): Bitmap =
    Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888).also { Canvas(it).drawSticker(parts, border, side.toFloat()) }

/**
 * Draws a meme [side] pixels wide. The screen and the saved file both use this. A slot whose photo is
 * missing is grey, and [bar] is the caption bar's picture when the meme has one.
 */
fun Canvas.drawMeme(meme: MemeDesign, photo: (String) -> Bitmap?, bar: Bitmap?, parts: List<Part>, side: Float) {
    drawColor(android.graphics.Color.WHITE)
    if (bar != null) drawBitmap(bar, null, RectF(0f, 0f, side, BAR * side), plain)
    meme.slots.forEachIndexed { i, slot ->
        drawShot(meme.shots.getOrNull(i), slot, photo, side)
    }
    drawSticker(parts, 0f, side)
}

private fun Canvas.drawShot(shot: Shot?, slot: Box, photo: (String) -> Bitmap?, side: Float) {
    val picture = shot?.let { photo(it.photo) }
    val place = RectF(slot.left * side, slot.top * side, slot.right * side, slot.bottom * side)
    if (picture == null) drawRect(place, empty)
    else shot.window(slot).let {
        val w = picture.width
        val h = picture.height
        val part = Rect((it.left * w).roundToInt(), (it.top * h).roundToInt(), (it.right * w).roundToInt(), (it.bottom * h).roundToInt())
        drawBitmap(picture, part, place, plain)
    }
}

/** Draws a GIF as it is at [moment], [side] pixels wide. [still] keeps the layers at rest, for a finger to move them. */
fun Canvas.drawGif(gif: GifDesign, moment: Moment, photo: (String) -> Bitmap?, parts: List<Part>, side: Float, still: Boolean = false) {
    if (gif.shots.isEmpty()) drawColor(gif.ground) else gif.shots.getOrNull(moment.photo)?.let { drawShot(it, gif.area, photo, side) }
    drawSticker(parts, 0f, side, moment.phase.takeUnless { still })
}

fun renderGifStill(gif: GifDesign, photo: (String) -> Bitmap?, parts: List<Part>, width: Int): Bitmap =
    Bitmap.createBitmap(width, (width * gif.height).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        .also { Canvas(it).drawGif(gif, gif.at(0f), photo, parts, width.toFloat()) }

/** Draws and writes one frame at a time, so a long GIF needs no more memory than a short one. */
fun writeGif(out: OutputStream, gif: GifDesign, photo: (String) -> Bitmap?, parts: List<Part>) {
    val width = (GIF_MAX / max(1f, gif.height)).roundToInt()
    val height = (width * gif.height).roundToInt()
    val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(picture)
    val pixels = IntArray(width * height)
    val writer = GifWriter(out, width, height)
    // One set of colors per photo, so what stays in place never flickers.
    val palettes = HashMap<Int, Palette>()
    for (frame in gif.frames()) {
        canvas.drawGif(gif, frame.moment, photo, parts, width.toFloat())
        picture.getPixels(pixels, 0, width, 0, 0, width, height)
        writer.add(pixels, palettes.getOrPut(frame.moment.photo) { Palette(pixels) }, frame.hundredths)
    }
    writer.finish()
    picture.recycle()
}

private val empty = Paint().apply { color = 0xFFE9E4DA.toInt() }

fun renderMeme(meme: MemeDesign, photo: (String) -> Bitmap?, bar: Bitmap?, parts: List<Part>, width: Int): Bitmap =
    Bitmap.createBitmap(width, (width * meme.height).roundToInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        .also { Canvas(it).drawMeme(meme, photo, bar, parts, width.toFloat()) }

/** A whole-scene starter meme, with its words if [worded]. A bigger [shrink], a power of two, makes it smaller. */
fun scenePicture(resources: Resources, meme: Meme, worded: Boolean = true, shrink: Int = 1): Bitmap {
    val options = BitmapFactory.Options().apply {
        inMutable = true
        inSampleSize = shrink
    }
    val picture = BitmapFactory.decodeResource(resources, meme.art, options)
    if (worded) {
        val words = BitmapFactory.decodeResource(resources, meme.words, options)
        Canvas(picture).drawBitmap(words, 0f, 0f, plain)
        words.recycle()
    }
    return picture
}

/** A starter meme's picture without its words, as a photo to begin from. */
fun starterPicture(resources: Resources, meme: Meme): Bitmap {
    if (meme.scene) return scenePicture(resources, meme, worded = false)
    val side = 1080
    val picture = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val color = meme.color.toInt()
    val light = ColorUtils.blendARGB(color, android.graphics.Color.WHITE, 0.35f)
    val canvas = Canvas(picture)
    canvas.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, side.toFloat(), light, color, Shader.TileMode.CLAMP) })
    val art = BitmapFactory.decodeResource(resources, meme.art)
    val half = side * 0.33f
    val shrink = 2 * half / max(art.width, art.height)
    val w = art.width * shrink / 2
    val h = art.height * shrink / 2
    canvas.drawBitmap(art, null, RectF(side / 2f - w, side / 2f - h, side / 2f + w, side / 2f + h), plain)
    return picture
}
