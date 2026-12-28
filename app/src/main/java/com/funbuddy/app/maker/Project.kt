package com.funbuddy.app.maker

/** Heights a canvas may have for a width of 1. Longer photos are cropped. */
const val MIN_SHAPE = 0.4f
const val MAX_SHAPE = 2.2f

private const val TEXT_ROOM = 0.11f

/** One meme or GIF being made: photos below, the layers of [design] over them. Never changed in place. */
interface Project<P : Project<P>> {
    val shots: List<Shot>
    val design: Design

    /** Where the photos begin and end, for a canvas width of 1. */
    val top get() = 0f
    val height: Float

    /** How a new layer moves. */
    val newMotion: Motion? get() = null

    /** Ids of every photo and own sticker the project needs. */
    val files get() = shots.map { it.photo } + design.layers.filter { it.kind == Kind.Own }.map { it.value }

    /** All words on the picture, read aloud by screen readers. Null when it has none. */
    val words get() = design.words

    /** The place photo [index] fills, or null when it does not show. */
    fun slot(index: Int): Box?

    fun having(design: Design = this.design, shots: List<Shot> = this.shots): P
}

/** The project [next] made from this one. Its layers keep their distance to the nearer edge of the photos. */
fun <P : Project<P>> P.reshaped(next: P): P {
    val middle = (top + height) / 2
    return next.having(design = next.design.copy(layers = next.design.layers.map {
        it.copy(y = if (it.y < middle) it.y - top + next.top else it.y - height + next.height).kept(next.height)
    }))
}

/** Adds a layer. The first words go to the top and the next to the bottom, as memes do. */
fun <P : Project<P>> P.plus(kind: Kind, value: String, color: Int = 0): P {
    val y = if (kind != Kind.Text) (top + height) / 2 else when (design.layers.count { it.kind == Kind.Text }) {
        0 -> top + TEXT_ROOM
        1 -> height - TEXT_ROOM
        else -> (top + height) / 2
    }
    return having(design = design.plus(kind, value, color, y, newMotion))
}
