package com.funbuddy.app

import com.funbuddy.app.data.Badge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class SoundsTest {
    private val one = Progress(setOf(File("a")), setOf(Badge.Sticker))

    @Test
    fun savingSoundsAlsoWhenOldWorkIsReplaced() {
        assertEquals(Sound.Save, soundFor(one, one.copy(files = setOf(File("a"), File("b")))))
        assertEquals(Sound.Save, soundFor(one, one.copy(files = setOf(File("b")))))
    }

    @Test
    fun aNewBadgeIsHeardInsteadOfTheSave() {
        assertEquals(Sound.Badge, soundFor(Progress(emptySet(), emptySet()), one))
        assertEquals(Sound.Badge, soundFor(one, one.copy(badges = one.badges + Badge.BigHeart)))
    }

    @Test
    fun deletingWinsNothing() {
        assertNull(soundFor(one, one))
        assertNull(soundFor(one, Progress(emptySet(), emptySet())))
    }
}
