package com.funbuddy.app.maker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MakerTest {
    private val red = 0xFFFF0000.toInt()
    private val nearRed = 0xFFF00000.toInt()
    private val blue = 0xFF0000FF.toInt()

    /** 5 x 2 picture in rows of 8 bytes: near-red and red, a blue wall, red again. */
    private val pixels = intArrayOf(red, nearRed, blue, red, red, red, red, blue, red, red)
    private fun full() = ByteArray(16) { -1 }

    @Test
    fun tapEraseClearsOnlyTheConnectedPatch() {
        val mask = full()
        assertEquals(4, floodErase(pixels, mask, 5, 2, 8, 0, 0, 30))
        assertEquals(listOf<Byte>(0, 0, -1, -1, -1), mask.slice(0..4))
        assertEquals(listOf<Byte>(0, 0, -1, -1, -1), mask.slice(8..12))
    }

    @Test
    fun tapEraseFollowsToleranceAndIgnoresUselessTaps() {
        assertEquals(3, floodErase(pixels, full(), 5, 2, 8, 0, 0, 5))
        assertEquals(10, floodErase(pixels, full(), 5, 2, 8, 0, 0, 255))
        assertEquals(0, floodErase(pixels, full(), 5, 2, 8, 5, 0, 255))
        assertEquals(0, floodErase(pixels, full(), 5, 2, 8, -1, 0, 255))
        assertEquals(0, floodErase(pixels, ByteArray(16), 5, 2, 8, 0, 0, 255))
    }

    @Test
    fun cutOutScalesAlphaAndKeepsTheColor() {
        assertEquals(red, fade(red, 255))
        assertEquals(0x00FF0000, fade(red, 0))
        assertEquals(0x80FF0000.toInt(), fade(red, 128))
        assertEquals(0x40FF0000, fade(0x80FF0000.toInt(), 128))
    }

    @Test
    fun undoAndRedoWalkTheStepsAndForgetTheOldest() {
        val history = History(0, limit = 2)
        history.undo()
        (1..3).forEach(history::push)
        repeat(5) { history.undo() }
        assertEquals(1, history.now)
        assertFalse(history.canUndo)
        repeat(5) { history.redo() }
        assertEquals(3, history.now)
        history.undo()
        history.push(9)
        assertFalse(history.canRedo)
        assertEquals(9, history.now)
    }

    @Test
    fun photoStaysAtTheBottomAndIdsAreNeverShared() {
        val design = Design().plus(Kind.Text, "হাহা").plus(Kind.Emoji, "😂").plus(Kind.Photo)
        assertEquals(listOf(Kind.Photo, Kind.Text, Kind.Emoji), design.layers.map { it.kind })
        assertEquals(3, design.layers.map { it.id }.toSet().size)
        assertEquals("হাহা", design.words)
        assertNull(design.minus(1).words)
    }

    @Test
    fun touchesFollowATurnedLayer() {
        val wide = Layer(1, Kind.Text)
        assertTrue(wide.covers(0.8f, 0.5f, 0.4f, 0.1f))
        assertFalse(wide.covers(0.5f, 0.8f, 0.4f, 0.1f))
        val upright = wide.copy(angle = 90f)
        assertFalse(upright.covers(0.8f, 0.5f, 0.4f, 0.1f))
        assertTrue(upright.covers(0.5f, 0.8f, 0.4f, 0.1f))
    }

    @Test
    fun layersCannotBeLost() {
        val layer = Layer(1, Kind.Art, x = -3f, y = 7f, scale = 99f).kept()
        assertEquals(Layer(1, Kind.Art, x = 0f, y = 1f, scale = MAX_SCALE), layer)
    }
}
