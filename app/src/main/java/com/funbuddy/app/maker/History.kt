package com.funbuddy.app.maker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Undo and redo over values that are never changed in place. Keeps the last [limit] steps. */
class History<T>(start: T, private val limit: Int) {
    private val past = mutableStateListOf<T>()
    private val future = mutableStateListOf<T>()

    var now by mutableStateOf(start)
        private set

    val canUndo get() = past.isNotEmpty()
    val canRedo get() = future.isNotEmpty()

    fun push(value: T) {
        past += now
        if (past.size > limit) past.removeAt(0)
        future.clear()
        now = value
    }

    /** Every step, oldest first. */
    val all: List<T> get() = past + now + future.reversed()

    /** Forgets the oldest steps until [fits] is happy with the rest. */
    fun trim(fits: (List<T>) -> Boolean) {
        while (canUndo && !fits(all)) past.removeAt(0)
    }

    fun undo() {
        if (!canUndo) return
        future += now
        now = past.removeAt(past.lastIndex)
    }

    fun redo() {
        if (!canRedo) return
        past += now
        now = future.removeAt(future.lastIndex)
    }
}
