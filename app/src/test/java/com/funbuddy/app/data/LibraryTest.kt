package com.funbuddy.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryTest {
    @Test
    fun thereAreTenStartersOfEachKindAndNoIdIsUsedTwice() {
        assertEquals(listOf(10, 10, 10), listOf(StarterStickers.size, StarterMemes.size, StarterGifs.size))
        val ids = (StarterStickers + StarterMemes + StarterGifs).map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun filtersShowTheRightThings() {
        val mine = listOf(StarterMemes[9])
        val starters = StarterMemes.take(3)
        assertEquals(4, visible(starters, mine, Filter.All, emptySet()).size)
        assertEquals(mine, visible(starters, mine, Filter.Mine, emptySet()))
        assertEquals(listOf(starters[1]), visible(starters, mine, Filter.Favorites, setOf(starters[1].id, "gone")))
    }

    @Test
    fun badgesStartLockedAndOpenWhenEarned() {
        assertTrue(Badge.entries.none { it.earned(Made(), 4) })
        assertTrue(Badge.BigHeart.earned(Made(), 5))
        assertTrue(Badge.Gif.earned(Made(gifs = 1), 0))
        assertFalse(Badge.Meme.earned(Made(gifs = 1), 0))
    }

    @Test
    fun namesAreTidiedAndBlankOnesRefused() {
        assertEquals("Buddy Fan", cleanName("  Buddy \n Fan "))
        assertEquals(NAME_MAX, cleanName("x".repeat(50))?.length)
        assertNull(cleanName("  \n "))
    }

    @Test
    fun recentStickersKeepOrderWithoutRepeats() {
        assertEquals(listOf("b", "a", "c"), withNewest(listOf("a", "b", "c"), "b"))
        val many = (1..40).fold(emptyList<String>()) { recent, i -> withNewest(recent, "$i") }
        assertEquals(24, many.size)
        assertEquals("40", many.first())
    }

    @Test
    fun onlyAppsThatTakePngGetStickers() {
        assertTrue(takesStickers(arrayOf("image/gif", "image/png")))
        assertTrue(takesStickers(arrayOf("image/*")))
        assertFalse(takesStickers(arrayOf("image/gif", "video/*")))
        assertFalse(takesStickers(emptyArray()))
        assertFalse(takesStickers(null))
    }
}
