package com.funbuddy.app.maker

import com.funbuddy.app.data.Gif
import com.funbuddy.app.data.StarterArt
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/** Longest side of a finished GIF. */
const val GIF_MAX = 480f
const val GIF_PHOTOS = 20

/** Time between two frames while something moves. A long GIF gets longer steps, so its file stays small enough to send. */
private const val STEP_MS = 70f
private const val MOST_FRAMES = 160

/** What shows at one time: photo number [photo], and how far moving layers are in their move, 0 to 1. */
data class Moment(val photo: Int, val phase: Float)

/** One picture of the finished file and how long it stays, in hundredths of a second as GIF files count. */
data class Frame(val moment: Moment, val hundredths: Int)

/**
 * One GIF: [shots] shown in turn, or a flat [ground] color when there are none, and moving layers over them.
 * [shape] is the height for a width of 1. [speed] goes from 0, slow, to 1, fast.
 */
data class GifDesign(
    override val shots: List<Shot> = emptyList(),
    val ground: Int = 0xFFFFFFFF.toInt(),
    val shape: Float = 1f,
    val speed: Float = 0.5f,
    val backAndForth: Boolean = false,
    override val design: Design = Design(border = 0f),
) : Project<GifDesign> {
    override val height get() = shape
    override val newMotion get() = Motion.Bounce
    val area get() = Box(0f, 0f, 1f, shape)

    override fun slot(index: Int) = area

    override fun having(design: Design, shots: List<Shot>) = copy(design = design, shots = shots)

    /** Adds photos at the end, up to [GIF_PHOTOS]. The very first one gives the GIF its shape. */
    fun with(new: List<Shot>): GifDesign {
        val next = copy(shots = (shots + new).take(GIF_PHOTOS))
        return if (shots.isEmpty() && new.isNotEmpty()) reshaped(next.copy(shape = new[0].shape.coerceIn(MIN_SHAPE, MAX_SHAPE))) else next
    }

    fun without(index: Int) = copy(shots = shots.filterIndexed { i, _ -> i != index })

    fun moved(from: Int, to: Int) = copy(shots = shots.toMutableList().apply { add(to, removeAt(from)) })

    // Time. All in milliseconds.

    private val moves get() = design.layers.any { it.motion != null }

    /** Photo numbers in the order they show. The way back leaves out both ends, so none shows twice in a row. */
    private val order: List<Int>
        get() {
            val there = List(shots.size.coerceAtLeast(1)) { it }
            return if (backAndForth) there + there.drop(1).dropLast(1).reversed() else there
        }

    /** One full move takes 2200 to 550. */
    private val move get() = 2200f * 0.25f.pow(speed)

    /** Each photo stays 1000 to 100. A single picture stays for one full move. */
    private val hold get() = if (shots.size > 1) 1000f * 0.1f.pow(speed) else move

    /** Length of one round. */
    val loop get() = hold * order.size

    /** The screen plays by this and the file is made from it, so they look the same. */
    fun at(time: Float): Moment {
        val now = time.mod(loop)
        // A whole number of moves in each round, so the end meets the beginning.
        val rounds = (loop / move).roundToInt().coerceAtLeast(1)
        return Moment(order[(now / hold).toInt().coerceAtMost(order.lastIndex)], (now / loop * rounds).mod(1f))
    }

    /** When photo [index] first shows. */
    fun start(index: Int) = hold * index

    fun frames(): List<Frame> {
        val steps = if (moves) (hold / max(STEP_MS, loop / MOST_FRAMES)).roundToInt().coerceAtLeast(1) else 1
        val step = hold / steps
        fun mark(i: Int) = (i * step / 10).roundToInt()
        // Half a step in, so rounding never picks the photo before.
        return List(order.size * steps) { i -> Frame(at((i + 0.5f) * step), mark(i + 1) - mark(i)) }
    }
}

/** A starter GIF of one moving character as a project, to change or to write to a file. */
fun Gif.design() = GifDesign(
    ground = color.toInt(),
    design = Design(listOf(Layer(1, Kind.Art, StarterArt.entries.first { it.value == art }.key, scale = 1.7f, motion = motion)), border = 0f),
)
