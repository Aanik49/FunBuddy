package com.funbuddy.app.maker

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Names are stored in drafts, so they must not change. */
enum class Kind { Photo, Text, Emoji, Art, Own }

/**
 * One thing on a sticker, meme or GIF. [value] is the words, the emoji, the starter art id or the file id of
 * the user's own sticker; [color] is for text only. [x] and [y] place its middle, in canvas widths;
 * [angle] is in degrees. [motion] is for GIFs only; null keeps still.
 */
data class Layer(
    val id: Int,
    val kind: Kind,
    val value: String = "",
    val color: Int = 0,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val scale: Float = 1f,
    val angle: Float = 0f,
    val motion: Motion? = null,
) {
    /** Keeps the layer reachable: its middle never leaves the canvas and its size stays usable. */
    fun kept(height: Float = 1f) = copy(x = x.coerceIn(0f, 1f), y = y.coerceIn(0f, height), scale = scale.coerceIn(MIN_SCALE, MAX_SCALE))

    /** Moved up or down until all of it is between [top] and [bottom]. [halfHeight] is half of its own height. */
    fun inside(halfHeight: Float, top: Float, bottom: Float): Layer {
        val half = min(halfHeight, (bottom - top) / 2)
        return copy(y = y.coerceIn(top + half, bottom - half))
    }

    /** Whether canvas point ([px], [py]) falls in the layer's turned box of the given half sizes. */
    fun covers(px: Float, py: Float, halfWidth: Float, halfHeight: Float): Boolean {
        val turn = Math.toRadians(-angle.toDouble())
        val dx = px - x
        val dy = py - y
        return abs(dx * cos(turn) - dy * sin(turn)) <= halfWidth && abs(dx * sin(turn) + dy * cos(turn)) <= halfHeight
    }
}

/** Every layer of one sticker or meme, bottom layer first. [border] is the white edge, as a part of the canvas width. */
data class Design(val layers: List<Layer> = emptyList(), val border: Float = 0.02f) {
    private val nextId get() = (layers.maxOfOrNull { it.id } ?: 0) + 1

    /** Puts a new layer on top. The photo always goes to the bottom. */
    fun plus(kind: Kind, value: String = "", color: Int = 0, y: Float = 0.5f, motion: Motion? = null): Design {
        val layer = Layer(nextId, kind, value, color, y = y, motion = motion)
        return copy(layers = if (kind == Kind.Photo) listOf(layer) + layers else layers + layer)
    }

    fun replace(layer: Layer) = copy(layers = layers.map { if (it.id == layer.id) layer else it })

    fun minus(id: Int) = copy(layers = layers.filter { it.id != id })

    /** The words on the sticker, read aloud by screen readers. Null when it has none. */
    val words get() = layers.filter { it.kind == Kind.Text }.joinToString(" ") { it.value }.ifEmpty { null }
}

const val MIN_SCALE = 0.25f
const val MAX_SCALE = 3f
const val MAX_BORDER = 0.05f
const val TEXT_MAX = 40
