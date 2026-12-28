package com.funbuddy.app.maker

import java.io.OutputStream

/** Colors one GIF picture may use. The last place of its 256 is kept for "see-through". */
private const val MOST_COLORS = 255

// How much the eye notices red, green and blue.
private val Weights = intArrayOf(3, 6, 1)

/**
 * Up to 255 colors that together look most like [pixels], which are ARGB and have no see-through parts.
 * Colors are first counted in small groups of near-equal ones. Then the group of groups with the biggest
 * differences is cut in two, again and again, and each piece gives its average color.
 */
class Palette(pixels: IntArray) {
    val colors: IntArray

    /** Place in [colors] plus one for each small group, 0 while not known. */
    private val places = ShortArray(1 shl 18)

    private class Piece(val from: Int, val to: Int, val axis: Int, val cut: Int, val error: Double)

    init {
        val count = IntArray(1 shl 18)
        val sums = Array(3) { IntArray(1 shl 18) }
        for (pixel in pixels) {
            val key = key(pixel)
            count[key]++
            for (axis in 0..2) sums[axis][key] += channel(pixel, axis)
        }
        val keys = count.indices.filter { count[it] > 0 }.toIntArray()
        fun place(key: Int, axis: Int) = key shr (12 - axis * 6) and 63

        fun measure(from: Int, to: Int): Piece {
            var worst = Piece(from, to, 0, 0, 0.0)
            for (axis in 0..2) {
                var n = 0L
                var sum = 0L
                var squares = 0L
                for (i in from until to) {
                    val many = count[keys[i]]
                    val at = place(keys[i], axis)
                    n += many
                    sum += many.toLong() * at
                    squares += many.toLong() * at * at
                }
                val error = (n * squares - sum * sum).toDouble() / n * Weights[axis]
                if (error > worst.error) worst = Piece(from, to, axis, (sum / n).toInt(), error)
            }
            return worst
        }

        val pieces = mutableListOf(measure(0, keys.size))
        while (pieces.size < MOST_COLORS) {
            val piece = pieces.maxBy { it.error }
            if (piece.error == 0.0) break // every color left has its own place
            var middle = piece.from
            for (i in piece.from until piece.to) if (place(keys[i], piece.axis) <= piece.cut) {
                keys[i] = keys[middle].also { keys[middle] = keys[i] }
                middle++
            }
            pieces -= piece
            pieces += measure(piece.from, middle)
            pieces += measure(middle, piece.to)
        }
        fun average(from: Int, to: Int): Int {
            val n = (from until to).sumOf { count[keys[it]].toLong() }
            return (0..2).fold(0) { color, axis -> color shl 8 or ((from until to).sumOf { sums[axis][keys[it]].toLong() } / n).toInt() }
        }
        colors = IntArray(pieces.size) { average(pieces[it].from, pieces[it].to) }
        // A group follows its average, not whichever of its colors happens to come first.
        for (i in keys.indices) places[keys[i]] = search(average(i, i + 1))
    }

    /** Place in [colors] of the one nearest to [color]. */
    fun nearest(color: Int): Int {
        val key = key(color)
        if (places[key] == 0.toShort()) places[key] = search(color)
        return places[key] - 1
    }

    /** What [places] holds for [color]. */
    private fun search(color: Int): Short {
        var best = 0
        var least = Int.MAX_VALUE
        for (i in colors.indices) {
            var far = 0
            for (axis in 0..2) (channel(color, axis) - channel(colors[i], axis)).let { far += it * it * Weights[axis] }
            if (far < least) {
                least = far
                best = i
            }
        }
        return (best + 1).toShort()
    }

    private fun channel(color: Int, axis: Int) = color shr (16 - axis * 8) and 255
    private fun key(color: Int) = (color shr 18 and 63 shl 12) or (color shr 10 and 63 shl 6) or (color shr 2 and 63)
}

/**
 * Writes an animated GIF that repeats for ever, one picture at a time (GIF89a). After the first picture only
 * the part that changed is written.
 */
class GifWriter(private val out: OutputStream, private val width: Int, private val height: Int) {
    private var before: IntArray? = null

    init {
        out.write("GIF89a".toByteArray())
        short(width)
        short(height)
        bytes(0x70, 0, 0) // no shared colors: each picture brings its own
        bytes(0x21, 0xFF, 11)
        out.write("NETSCAPE2.0".toByteArray())
        bytes(3, 1, 0, 0, 0) // repeat for ever
    }

    /** [pixels] are ARGB, row by row, and stay on screen for [hundredths] of a second. */
    fun add(pixels: IntArray, palette: Palette, hundredths: Int) {
        val old = before
        fun same(at: Int) = old != null && old[at] == pixels[at]
        var left = width
        var right = -1
        var top = height
        var bottom = -1
        for (y in 0 until height) for (x in 0 until width) if (!same(y * width + x)) {
            if (x < left) left = x
            if (x > right) right = x
            if (y < top) top = y
            bottom = y
        }
        if (right < 0) { // nothing changed, but its time still counts
            left = 0; right = 0; top = 0; bottom = 0
        }
        val clear = palette.colors.size
        var bits = 2
        while (1 shl bits <= clear) bits++

        bytes(0x21, 0xF9, 4, 0b101) // leave this picture in place under the next one; one color is see-through
        short(hundredths)
        bytes(clear, 0)
        bytes(0x2C)
        short(left)
        short(top)
        short(right - left + 1)
        short(bottom - top + 1)
        bytes(0x80 or (bits - 1))
        for (i in 0 until (1 shl bits)) palette.colors.getOrElse(i) { 0 }.let { bytes(it shr 16, it shr 8, it) }

        val places = ByteArray((right - left + 1) * (bottom - top + 1))
        var i = 0
        for (y in top..bottom) for (x in left..right) {
            val at = y * width + x
            places[i++] = (if (same(at)) clear else palette.nearest(pixels[at])).toByte()
        }
        squeeze(places, bits)
        before = before?.also { pixels.copyInto(it) } ?: pixels.copyOf()
    }

    fun finish() = bytes(0x3B)

    // LZW: a run of places seen before is written as one code. Codes grow from bits + 1 to 12 bits.

    private val longer = ShortArray(LAST_CODE shl 8) // code of (a known run, the place after it); 0 when new
    private val block = ByteArray(255)
    private var filled = 0
    private var held = 0
    private var heldBits = 0

    private fun squeeze(places: ByteArray, bits: Int) {
        val restart = 1 shl bits
        var next = restart + 2
        var size = bits + 1
        longer.fill(0)
        bytes(bits)
        code(restart, size)
        var run = places[0].toInt() and 255
        for (i in 1 until places.size) {
            val place = places[i].toInt() and 255
            val known = longer[run shl 8 or place].toInt()
            if (known != 0) {
                run = known
                continue
            }
            code(run, size)
            if (next == LAST_CODE) {
                code(restart, size)
                longer.fill(0)
                next = restart + 2
                size = bits + 1
            } else {
                if (next == 1 shl size) size++
                longer[run shl 8 or place] = next++.toShort()
            }
            run = place
        }
        code(run, size)
        if (next == 1 shl size && size < 12) size++ // the reader has learned one more run by now
        code(restart + 1, size)
        if (heldBits > 0) byte(held)
        held = 0
        heldBits = 0
        send()
        bytes(0)
    }

    private fun code(code: Int, size: Int) {
        held = held or (code shl heldBits)
        heldBits += size
        while (heldBits >= 8) {
            byte(held)
            held = held ushr 8
            heldBits -= 8
        }
    }

    private fun byte(value: Int) {
        block[filled++] = value.toByte()
        if (filled == block.size) send()
    }

    private fun send() {
        if (filled == 0) return
        bytes(filled)
        out.write(block, 0, filled)
        filled = 0
    }

    private fun bytes(vararg values: Int) = values.forEach(out::write)
    private fun short(value: Int) = bytes(value, value shr 8)

    private companion object {
        const val LAST_CODE = 4096
    }
}
