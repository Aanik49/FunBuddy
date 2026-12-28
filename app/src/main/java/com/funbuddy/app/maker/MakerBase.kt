package com.funbuddy.app.maker

import android.app.Application
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import com.funbuddy.app.funBuddy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

internal const val UNDO_STEPS = 60
internal const val THUMB_SIZE = 256
private const val AUTOSAVE_MS = 700L

/** What the layer canvas needs from an open project. */
interface Board {
    /** What the canvas shows now, also while a finger still moves something. */
    val design: Design

    /** Canvas height for a width of 1. */
    val height: Float
    var selected: Int?

    fun parts(): List<Part>

    /** Gives a text layer other words. Taller ones may move it, so they stay on the picture. */
    fun rewrite(layer: Layer, words: String)
    fun change(next: Design)

    /** Shows a change while the finger is down. [drop] makes it one undo step. */
    fun drag(next: Design)
    fun drop()

    fun delete(layer: Layer) {
        change(design.minus(layer.id))
        selected = null
    }
}

/** What every maker does the same way: one job at a time, problems told once, and drafts that save themselves. */
abstract class MakerBase(app: Application) : AndroidViewModel(app) {
    // Not tied to the screen, so the last autosave still finishes when the user leaves the app.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    // Draft writes wait their turn, so an older one never lands after a newer one or a delete.
    private val draftGate = Mutex()
    private var autosave: Job? = null

    protected fun play(sound: Sound) = getApplication<Application>().funBuddy.sounds.play(sound)

    var busy by mutableStateOf(false)
        private set

    /** A message to show once; the screen sets it back to null. */
    @get:StringRes
    var problem by mutableStateOf<Int?>(null)

    /** Runs a change to saved work and tells the user when it fails. */
    fun work(@StringRes failed: Int, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
            } catch (e: IOException) {
                Log.w("Maker", "Work failed", e)
                problem = failed
            } catch (e: SecurityException) { // the photo is no longer shared with the app
                Log.w("Maker", "Work failed", e)
                problem = failed
            } finally {
                busy = false
            }
        }
    }

    /** Call after every change to the project: the draft is saved a moment later. */
    open fun touch() {
        autosave?.cancel()
        autosave = scope.launch {
            delay(AUTOSAVE_MS)
            persist()
        }
    }

    /** Saves the draft now: the app may be about to go away. */
    fun flush() {
        autosave?.cancel()
        persist()
    }

    protected fun cancelAutosave() = autosave?.cancel()

    /** Takes the state as it is now, then writes it with [writeDraft]. */
    protected abstract fun persist()

    /** Deletes every unfinished project of this maker, after any draft still being written. */
    abstract suspend fun deleteDrafts()

    /** Cancelling the autosave never stops a write that has begun. */
    protected fun writeDraft(block: suspend () -> Unit) {
        scope.launch {
            try {
                inDraftOrder(block)
            } catch (e: IOException) {
                Log.w("Maker", "Draft not saved", e)
                problem = R.string.save_failed
            }
        }
    }

    protected suspend fun inDraftOrder(block: suspend () -> Unit) = draftGate.withLock { block() }
}
