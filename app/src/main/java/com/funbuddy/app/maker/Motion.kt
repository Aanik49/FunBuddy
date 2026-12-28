package com.funbuddy.app.maker

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** How a layer stands at one moment: moved [up] by parts of its size, stretched, and turned by degrees. */
class Pose(val up: Float = 0f, val wide: Float = 1f, val high: Float = 1f, val turn: Float = 0f) {
    /** How far up something of this size goes. Long words jump by their height, so they stay on the picture. */
    fun lift(width: Float, height: Float) = up * min(max(width, height), height * 2)
}

/** Ways a layer can move. Names are stored in drafts, so they must not change. */
enum class Motion {
    Bounce, Wiggle, Pulse, Sway;

    /** The pose at [phase], 0 to 1. It ends where it began, so it can repeat for ever. */
    fun pose(phase: Float): Pose {
        val s = sin(phase * 2 * PI).toFloat()
        return when (this) {
            Bounce -> abs(s).let { Pose(up = (it - 0.25f) * 0.13f, wide = 1.08f - it * 0.12f, high = 0.92f + it * 0.12f) }
            Wiggle -> Pose(turn = sin(phase * 4 * PI).toFloat() * 6f)
            Pulse -> Pose(wide = 1f + s * 0.07f, high = 1f + s * 0.07f)
            Sway -> Pose(turn = s * 9f)
        }
    }
}
