package com.funbuddy.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StorageTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun oneBallIsTwoMegabytesUntilTheJarIsFull() {
        assertEquals(listOf(0, 0, 0, 0, 0), balls(listOf(0, 0, 0, 0, 0)))
        assertEquals(listOf(6, 9, 5, 4, 0), balls(listOf(12_000_000, 18_000_000, 10_000_000, 8_000_000, 0)))
        assertEquals(listOf(1, 0, 0, 0, 1), balls(listOf(1, 0, 0, 0, 900_000)))
    }

    @Test
    fun aFullJarShowsSharesAndNeverOverflows() {
        val balls = balls(listOf(5_000_000_000, 1, 1, 1, 1))
        assertEquals(listOf(38, 1, 1, 1, 1), balls)
        assertTrue(balls.sum() <= 44) // eight rows of six and five
    }

    @Test
    fun sizeCountsEveryFileAndClearKeepsOnlyTheFolder() {
        val root = folder.root
        File(root, "a.png").writeBytes(ByteArray(10))
        File(root, "draft/deep").mkdirs()
        File(root, "draft/deep/photo.jpg").writeBytes(ByteArray(5))
        assertEquals(15L, root.size())
        root.clear()
        assertTrue(root.isDirectory)
        assertEquals(0, root.listFiles()?.size)
        assertEquals(0L, File(root, "missing").size())
    }
}
