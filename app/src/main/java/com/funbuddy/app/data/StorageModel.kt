package com.funbuddy.app.data

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.funbuddy.app.funBuddy
import com.funbuddy.app.maker.MakerBase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.roundToInt

/** Bytes the app holds on this phone. [temporary] files are copies made for sharing; the app makes them again. */
data class Use(val stickers: Long, val memes: Long, val gifs: Long, val unfinished: Long, val temporary: Long) {
    val parts get() = listOf(stickers, memes, gifs, unfinished, temporary)
    val total get() = parts.sum()
}

private const val JAR_BALLS = 38
private const val BALL_BYTES = 2_000_000L

/**
 * Balls in the jar for each of [parts]. One ball is 2 MB until the jar is full; from there the balls show
 * shares. Everything that takes space gets at least one, so up to one more ball for each part.
 */
fun balls(parts: List<Long>): List<Int> {
    val each = maxOf(BALL_BYTES, parts.sum() / JAR_BALLS).toDouble()
    return parts.map { if (it == 0L) 0 else (it / each).roundToInt().coerceAtLeast(1) }
}

/** Measures what the app stores and cleans it up. */
class StorageModel(app: Application) : AndroidViewModel(app) {
    /** Null until measured. */
    var use by mutableStateOf<Use?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    /** Bytes the last clean up gave back, to show once; the screen sets it back to null. */
    var freed by mutableStateOf<Long?>(null)

    /** The last clean up left something behind. Shown once, like [freed]. */
    var failed by mutableStateOf(false)

    fun measure() {
        viewModelScope.launch { use = measured() }
    }

    /** Deletes the unfinished work of [makers], the [temporary] files, or both. Finished work always stays. */
    fun clean(makers: List<MakerBase>, temporary: Boolean) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            val before = measured().total
            try {
                makers.forEach { it.deleteDrafts() }
                if (temporary) withContext(Dispatchers.IO) { getApplication<Application>().sharedFolder.clear() }
                freed = before - measured().total
            } catch (e: IOException) {
                Log.w("Storage", "Clean up stopped", e)
                failed = true
            } finally {
                use = measured()
                busy = false
            }
        }
    }

    private suspend fun measured(): Use {
        val app = getApplication<Application>().funBuddy
        val shelves = listOf(app.works, app.memes, app.gifs)
        return Use(
            app.works.finishedSize(), app.memes.finishedSize(), app.gifs.finishedSize(),
            shelves.sumOf { it.draftSize() }, withContext(Dispatchers.IO) { app.sharedFolder.size() },
        )
    }
}
