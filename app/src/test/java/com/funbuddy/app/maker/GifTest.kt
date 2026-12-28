package com.funbuddy.app.maker

import com.funbuddy.app.data.StarterGifs
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.random.Random

class GifTest {
    private fun shots(count: Int) = List(count) { Shot("photo$it", 0.75f) }
    private fun photosOf(gif: GifDesign) = gif.frames().map { it.moment.photo }

    @Test
    fun photosShowInTurnAndBackAgain() {
        val three = GifDesign(shots(3), speed = 0f)
        assertEquals(listOf(0, 1, 2), photosOf(three))
        assertEquals(listOf(100, 100, 100), three.frames().map { it.hundredths })
        assertEquals(listOf(0, 1, 2, 1), photosOf(three.copy(backAndForth = true)))
        assertEquals(listOf(0, 1), photosOf(GifDesign(shots(2), backAndForth = true)))
        assertEquals(listOf(0), photosOf(GifDesign(shots(1), backAndForth = true)))
        for (i in 0..2) assertEquals(i, three.at(three.start(i)).photo)
    }

    @Test
    fun movesGetFramesThatAddUpToTheRound() {
        for (count in listOf(0, 1, 2, 7, GIF_PHOTOS)) for (speed in listOf(0f, 0.3f, 0.5f, 1f)) for (back in listOf(false, true)) {
            val gif = GifDesign(shots(count), speed = speed, backAndForth = back).plus(Kind.Emoji, "x")
            val frames = gif.frames()
            assertTrue("${frames.size} frames", frames.size in 2..240)
            assertEquals(gif.loop / 10, frames.sumOf { it.hundredths }.toFloat(), 1f)
            // Players slow down anything shorter than two hundredths.
            assertTrue(frames.all { it.hundredths >= 2 })
            assertEquals((0 until maxOf(count, 1)).toSet(), frames.map { it.moment.photo }.toSet())
        }
    }

    @Test
    fun poseGifsShowEveryPoseAndEndOnTheirWords() {
        for (gif in StarterGifs.filter { it.posed }) {
            val beats = gif.beats
            assertEquals((0 until POSES).toSet(), beats.map { it.pose }.toSet())
            assertTrue(beats.all { it.hundredths >= 2 })
            assertEquals(1f, beats.last().words)
            var start = 0f
            for (beat in beats) {
                assertEquals(beat, beats.at(start))
                assertEquals(beat, beats.at(start + beat.hundredths - 0.5f + beats.loop))
                start += beat.hundredths
            }
        }
    }

    @Test
    fun everyMoveEndsWhereItBegan() {
        for (motion in Motion.entries) {
            val (a, b) = motion.pose(0f) to motion.pose(0.99999f)
            assertEquals(a.up, b.up, 0.001f)
            assertEquals(a.wide, b.wide, 0.001f)
            assertEquals(a.high, b.high, 0.001f)
            assertEquals(a.turn, b.turn, 0.01f)
        }
        assertEquals(Motion.Bounce, GifDesign().plus(Kind.Text, "hi").design.layers[0].motion)
        assertNull(MemeDesign().plus(Kind.Text, "hi").design.layers[0].motion)
    }

    @Test
    fun theFirstPhotoGivesTheShapeAndTwentyIsTheMost() {
        val starter = GifDesign().plus(Kind.Text, "top")
        val one = starter.with(shots(1))
        assertEquals(0.75f, one.height)
        assertEquals(starter.design.layers[0].y, one.design.layers[0].y, 0.001f)
        val more = one.with(listOf(Shot("tall", 2f)))
        assertEquals(0.75f, more.height)
        assertEquals(GIF_PHOTOS, more.with(shots(30)).shots.size)
        assertEquals(MAX_SHAPE, GifDesign().with(listOf(Shot("strip", 9f))).height)
        assertEquals(listOf("tall", "photo0"), more.moved(1, 0).shots.map { it.photo })
        assertEquals(listOf("tall"), more.without(0).shots.map { it.photo })
    }

    @Test
    fun fewColorsStayExact() {
        val colors = intArrayOf(0x35B2F2, 0xFFFFFF, 0x0B1B4D, 0x000000)
        val palette = Palette(IntArray(400) { colors[it % 4] or (0xFF shl 24) })
        assertEquals(colors.toSet(), palette.colors.toSet())
        for (color in colors) assertEquals(color, palette.colors[palette.nearest(color)])
    }

    @Test
    fun manyColorsStayClose() {
        val shades = IntArray(256 * 64) { (it % 256 shl 16) or (it % 256 shl 8) or (it / 256 * 4) }
        val palette = Palette(shades)
        assertTrue(palette.colors.size in 200..255)
        val off = shades.map { shade ->
            val near = palette.colors[palette.nearest(shade)]
            abs((shade shr 8 and 255) - (near shr 8 and 255))
        }
        assertTrue("off by ${off.average()}", off.average() < 6)
    }

    @Test
    fun aWrittenFileReadsBackTheSame() {
        val width = 97
        val height = 61
        val random = Random(1)
        // Noise fills the code table many times over; the later pictures change a part, nothing, and one corner.
        val noise = IntArray(width * height) { gray(random.nextInt(250)) }
        val part = noise.copyOf().also { for (y in 20..30) for (x in 5..60) it[y * width + x] = gray(255) }
        val corner = part.copyOf().also { it[it.lastIndex] = gray(3) }
        val flat = IntArray(width * height) { gray(77) }
        val pictures = listOf(noise, part, part, corner, flat)
        val out = ByteArrayOutputStream()
        val writer = GifWriter(out, width, height)
        pictures.forEachIndexed { i, it -> writer.add(it, Palette(it), 7 + i * 100) }
        writer.finish()

        val read = GifReader(out.toByteArray())
        assertEquals(listOf(7, 107, 207, 307, 407), read.delays)
        pictures.zip(read.pictures).forEach { (a, b) ->
            assertEquals(a.size, b.size)
            for (i in a.indices) assertEquals("pixel $i", (a[i] and 255).toFloat(), (b[i] and 255).toFloat(), 4f)
        }
        assertArrayEquals(flat, read.pictures.last())
    }

    private fun gray(value: Int) = (0xFF shl 24) or value * 0x010101

    /** As small a reader as this file needs, written from the format's description and not from the writer. */
    private class GifReader(private val data: ByteArray) {
        private var at = 0
        val pictures = mutableListOf<IntArray>()
        val delays = mutableListOf<Int>()

        private fun byte() = data[at++].toInt() and 255
        private fun short() = byte() or (byte() shl 8)
        private fun blocks() = ByteArrayOutputStream().also {
            while (true) {
                val size = byte()
                if (size == 0) break
                it.write(data, at, size)
                at += size
            }
        }.toByteArray()

        init {
            assertEquals("GIF89a", String(data, 0, 6))
            at = 6
            val width = short()
            val screen = IntArray(width * short())
            at += 3
            var clear = -1
            while (true) when (byte()) {
                0x21 -> if (byte() == 0xF9) {
                    val control = blocks()
                    delays += (control[1].toInt() and 255) or (control[2].toInt() and 255 shl 8)
                    clear = control[3].toInt() and 255
                } else blocks()
                0x2C -> {
                    val (x, y, w, h) = List(4) { short() }
                    val colors = IntArray(2 shl (byte() and 7)) { (0xFF shl 24) or (byte() shl 16) or (byte() shl 8) or byte() }
                    val places = unpack(byte(), blocks())
                    assertEquals(w * h, places.size)
                    places.forEachIndexed { i, place -> if (place != clear) screen[(y + i / w) * width + x + i % w] = colors[place] }
                    pictures += screen.copyOf()
                }
                0x3B -> break
                else -> error("Unknown block")
            }
            assertEquals(data.size, at)
        }

        private fun unpack(bits: Int, packed: ByteArray): List<Int> {
            val out = mutableListOf<Int>()
            val runs = ArrayList<List<Int>>()
            fun restart() {
                runs.clear()
                repeat(1 shl bits) { runs += listOf(it) }
                repeat(2) { runs += emptyList<Int>() }
            }
            var bit = 0
            var size = bits + 1
            var last: List<Int>? = null
            while (true) {
                var code = 0
                repeat(size) { i -> code = code or ((packed[(bit + i) / 8].toInt() shr ((bit + i) % 8) and 1) shl i) }
                bit += size
                if (code == 1 shl bits) {
                    restart()
                    size = bits + 1
                    last = null
                    continue
                }
                if (code == (1 shl bits) + 1) return out
                val before = last
                val run = if (code < runs.size) runs[code] else before!! + before[0]
                out += run
                if (before != null && runs.size < 4096) runs += before + run[0]
                if (runs.size == 1 shl size && size < 12) size++
                last = run
            }
        }
    }
}
