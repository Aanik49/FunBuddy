package com.funbuddy.app.maker

import kotlin.math.min

/** A box on the canvas. One unit is the canvas width, in both directions. */
data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width get() = right - left
    val height get() = bottom - top

    fun holds(x: Float, y: Float) = x in left..right && y in top..bottom
}

/** How photos share the picture. Names are stored in drafts, so they must not change. */
enum class Grid(val slots: Int) {
    One(1), Side(2), Stack(2), Three(3), Four(4);

    /** The slots inside [area], with a [gap] between them. */
    fun boxes(area: Box, gap: Float): List<Box> {
        val left = area.copy(right = area.left + (area.width - gap) / 2)
        val right = area.copy(left = left.right + gap)
        fun Box.halves(): List<Box> {
            val middle = top + (height - gap) / 2
            return listOf(copy(bottom = middle), copy(top = middle + gap))
        }
        return when (this) {
            One -> listOf(area)
            Side -> listOf(left, right)
            Stack -> area.halves()
            Three -> listOf(left) + right.halves()
            Four -> listOf(left.halves()[0], right.halves()[0], left.halves()[1], right.halves()[1])
        }
    }

    companion object {
        fun forCount(photos: Int) = when (photos) {
            0, 1 -> One
            2 -> Side
            3 -> Three
            else -> Four
        }
    }
}

/**
 * One photo in a slot. [photo] is its file id and [shape] its height for a width of 1. [x] and [y] are
 * the point of the photo, 0 to 1, that sits in the middle of the slot.
 */
data class Shot(val photo: String, val shape: Float, val x: Float = 0.5f, val y: Float = 0.5f, val zoom: Float = 1f) {
    /** The part of the photo that shows in [slot], in parts of the photo from 0 to 1. It always fills the slot. */
    fun window(slot: Box): Box {
        val slotShape = slot.height / slot.width
        val width = (min(1f, shape / slotShape) / zoom).coerceAtMost(1f)
        val height = (width * slotShape / shape).coerceAtMost(1f)
        val left = (x - width / 2).coerceIn(0f, 1f - width)
        val top = (y - height / 2).coerceIn(0f, 1f - height)
        return Box(left, top, left + width, top + height)
    }

    /** The photo after a finger moved it by ([dx], [dy]) canvas widths and grew it [factor] times. */
    fun pulled(slot: Box, dx: Float, dy: Float, factor: Float = 1f): Shot {
        val from = window(slot)
        val grown = copy(
            x = (from.left + from.right) / 2 - dx / slot.width * from.width,
            y = (from.top + from.bottom) / 2 - dy / slot.height * from.height,
            zoom = (zoom * factor).coerceIn(1f, MAX_ZOOM),
        )
        // Stops at the edge of the photo, so the way back answers at once.
        val now = grown.window(slot)
        return grown.copy(x = (now.left + now.right) / 2, y = (now.top + now.bottom) / 2)
    }
}

/**
 * One meme: photos in a [grid], an optional white [bar] with a [caption] on top, and the layers of
 * [design] over it all. More [shots] than slots are kept, so going back to a bigger grid shows them again.
 */
data class MemeDesign(
    val grid: Grid = Grid.One,
    val bar: Boolean = false,
    val caption: String = "",
    override val shots: List<Shot> = emptyList(),
    override val design: Design = Design(border = 0f),
) : Project<MemeDesign> {
    override val top get() = if (bar) BAR else 0f

    /** Height for a width of 1. A single photo keeps its own shape, several share a square. */
    override val height get() = if (grid == Grid.One) top + (shots.firstOrNull()?.shape ?: 1f).coerceIn(MIN_SHAPE, MAX_SHAPE) else 1f
    val slots get() = grid.boxes(Box(0f, top, 1f, height), GAP)
    val full get() = shots.size >= grid.slots

    override val words get() = listOfNotNull(caption.takeIf { bar && it.isNotEmpty() }, design.words).joinToString(" ").ifEmpty { null }

    override fun slot(index: Int) = slots.getOrNull(index)

    override fun having(design: Design, shots: List<Shot>) = copy(design = design, shots = shots)

    /** Puts [shot] in slot [index]. One past the last visible slot opens a bigger grid. */
    fun with(shot: Shot, index: Int): MemeDesign {
        val swap = index < min(shots.size, grid.slots)
        val at = min(index, shots.size)
        val next = (shots.take(at) + shot + shots.drop(if (swap) at + 1 else at)).take(Grid.Four.slots)
        return reshaped(copy(grid = if (at < grid.slots) grid else Grid.forCount(at + 1), shots = next))
    }
}

/** Height of the caption bar, for a canvas width of 1. */
const val BAR = 0.18f
const val MAX_ZOOM = 4f
const val CAPTION_MAX = 80
private const val GAP = 0.012f
