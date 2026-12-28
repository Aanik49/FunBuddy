package com.funbuddy.app.maker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemeTest {
    private val square = Box(0f, 0f, 1f, 1f)
    private fun shots(count: Int) = List(count) { Shot("photo$it", 0.5f) }

    @Test
    fun everyGridFillsTheAreaWithoutOverlap() {
        val area = Box(0f, 0.2f, 1f, 1f)
        for (grid in Grid.entries) {
            val boxes = grid.boxes(area, 0.02f)
            assertEquals(grid.slots, boxes.size)
            assertEquals(area, Box(boxes.minOf { it.left }, boxes.minOf { it.top }, boxes.maxOf { it.right }, boxes.maxOf { it.bottom }))
            for (a in boxes) assertEquals(1, boxes.count { it.holds((a.left + a.right) / 2, (a.top + a.bottom) / 2) })
        }
    }

    @Test
    fun aPhotoAlwaysCoversItsSlot() {
        val wide = Shot("a", 0.5f)
        assertEquals(Box(0.25f, 0f, 0.75f, 1f), wide.window(square))
        val pulled = wide.pulled(square, 9f, 9f)
        assertEquals(Box(0f, 0f, 0.5f, 1f), pulled.window(square))
        // The way back starts at the edge, not where the finger went.
        assertEquals(0.25f, pulled.pulled(square, -0.5f, 0f).window(square).left, 0.001f)
        val zoomed = wide.pulled(square, 0f, 0f, 99f)
        assertEquals(MAX_ZOOM, zoomed.zoom)
        assertEquals(0.125f, zoomed.window(square).width, 0.001f)
        assertEquals(1f, zoomed.pulled(square, 0f, 0f, 0.001f).zoom)
        for (shape in listOf(0.1f, 0.3333f, 1f, 1.7777f, 9f)) for (slot in Grid.Three.boxes(square, 0.012f)) {
            val seen = Shot("a", shape, 2f, -1f, 1.3f).window(slot)
            assertTrue(seen.left >= 0f && seen.top >= 0f && seen.right <= 1.0001f && seen.bottom <= 1.0001f)
            assertEquals(slot.height / slot.width, seen.height * shape / seen.width, 0.001f)
        }
    }

    @Test
    fun onePhotoKeepsItsShapeAndSeveralShareASquare() {
        val one = MemeDesign(shots = shots(1))
        assertEquals(0.5f, one.height)
        assertEquals(0.5f + BAR, one.copy(bar = true).height)
        assertEquals(1f, one.copy(grid = Grid.Side, bar = true).height)
    }

    @Test
    fun wordsKeepTheirDistanceToTheNearestEdge() {
        val meme = MemeDesign(shots = shots(1)).plus(Kind.Text, "top").plus(Kind.Text, "bottom")
        val (top, bottom) = meme.design.layers.map { it.y }
        assertTrue(top < 0.25f && bottom > 0.25f)
        val barred = meme.reshaped(meme.copy(bar = true))
        assertEquals(listOf(top + BAR, bottom + BAR), barred.design.layers.map { it.y })
        val split = meme.reshaped(meme.copy(grid = Grid.Side))
        assertEquals(top, split.design.layers[0].y, 0.001f)
        assertEquals(0.5f - bottom, 1f - split.design.layers[1].y, 0.001f)
    }

    @Test
    fun tallWordsMoveBackOntoThePhotos() {
        val meme = MemeDesign(bar = true, shots = shots(1)).plus(Kind.Text, "top").plus(Kind.Text, "bottom")
        val (top, bottom) = meme.design.layers.map { it.inside(0.2f, meme.top, meme.height).y }
        assertEquals(BAR + 0.2f, top, 0.001f)
        assertEquals(BAR + 0.3f, bottom, 0.001f)
        // Taller than the photos: as good as it gets, in the middle.
        assertEquals(BAR + 0.25f, meme.design.layers[0].inside(9f, meme.top, meme.height).y, 0.001f)
    }

    @Test
    fun photosAreSwappedAddedAndNeverMoreThanFour() {
        val new = Shot("new", 1f)
        val two = MemeDesign(Grid.Side, shots = shots(2))
        assertEquals(listOf("photo0", "new"), two.with(new, 1).shots.map { it.photo })
        val three = two.with(new, 2)
        assertEquals(Grid.Three, three.grid)
        assertEquals(listOf("photo0", "photo1", "new"), three.shots.map { it.photo })
        // An empty slot keeps the grid the user chose.
        assertEquals(Grid.Four, two.copy(grid = Grid.Four).with(new, 2).grid)
        // Photos hidden by a small grid come back behind the new one.
        val hidden = MemeDesign(Grid.One, shots = shots(4)).with(new, 1)
        assertEquals(listOf("photo0", "new", "photo1", "photo2"), hidden.shots.map { it.photo })
        assertEquals(Grid.Side, hidden.grid)
    }

    @Test
    fun hiddenCaptionIsNotReadAloud() {
        val meme = MemeDesign(bar = true, caption = "আমি তো ঘুমাচ্ছি").plus(Kind.Text, "WOW")
        assertEquals("আমি তো ঘুমাচ্ছি WOW", meme.words)
        assertEquals("WOW", meme.copy(bar = false).words)
    }

    @Test
    fun oldStepsAreForgottenUntilTheRestFits() {
        val history = History(0, limit = 9)
        (1..5).forEach(history::push)
        history.undo()
        assertEquals(listOf(0, 1, 2, 3, 4, 5), history.all)
        history.trim { it.size <= 3 }
        assertEquals(listOf(3, 4, 5), history.all)
        history.trim { false }
        assertEquals(4, history.now)
    }
}
