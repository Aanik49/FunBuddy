package com.funbuddy.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LibraryTest {
    @Test
    fun everyStarterIsThereAndNoIdIsUsedTwice() {
        assertEquals(listOf(71, 30, 20), listOf(StarterStickers.size, StarterMemes.size, StarterGifs.size))
        val ids = (StarterStickers + StarterMemes + StarterGifs).map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(listOf(6, 15, 15, 15, 16, 2, 2), StarterPacks.map { pack -> StarterStickers.count { it.packId == pack.id } })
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
    fun bigHeartFillsStepByStep() {
        assertEquals(3, Badge.BigHeart.count(Made(), 3))
        assertEquals(5, Badge.BigHeart.count(Made(), 9))
        assertEquals(0, Badge.Sticker.count(Made(), 9))
        assertTrue(Badge.StickerKing.earned(Made(stickers = 10), 0))
        assertEquals(24, Badge.Legend.count(Made(10, 9, 5), 9))
        assertTrue(Badge.Legend.earned(Made(10, 9, 6), 0))
    }

    @Test
    fun earnedBadgesStandFirstOnTheRoad() {
        assertEquals(Badge.Sticker, badgeRoad(Made(), 4).first())
        assertEquals(listOf(Badge.Gif, Badge.BigHeart, Badge.Sticker, Badge.Meme, Badge.StickerKing, Badge.Legend), badgeRoad(Made(gifs = 2), 5))
    }

    @Test
    fun latestMixesAllKindsNewestFirst() {
        fun file(age: Long) = File.createTempFile("made", null).apply {
            deleteOnExit()
            setLastModified(1_700_000_000_000 - age * 60_000)
        }
        val stickers = listOf(MySticker("s1", "buddy", file(1), null), MySticker("s4", "buddy", file(4), null))
        val creations = listOf(MyMeme("m3", file(3), null, 1f), MyGif("g2", file(2), null, 1f))
        assertEquals(listOf("s1", "g2", "m3"), latest(stickers, creations, 3).map { it.id })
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
