package com.funbuddy.app.data

import android.content.Context
import android.graphics.Bitmap
import android.util.AtomicFile
import com.funbuddy.app.maker.Design
import com.funbuddy.app.maker.Kind
import com.funbuddy.app.maker.Layer
import com.funbuddy.app.maker.Motion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

/**
 * Base of everything that owns saved files. Every change is written first and shown after, one at a
 * time. A failed write throws [IOException]. The folder names must never change.
 */
abstract class Shelf(context: Context, finishedName: String, draftName: String) {
    protected val root: File = context.applicationContext.filesDir
    protected val folder = File(root, finishedName).apply { mkdirs() }
    protected val draftFolder = File(root, draftName).apply { mkdirs() }
    private val gate = Mutex()

    /** Bytes of finished work. */
    suspend fun finishedSize(): Long = write { folder.size() }

    /** Bytes of unfinished work. */
    suspend fun draftSize(): Long = write { draftFolder.size() }

    /** Deletes all unfinished work, also what is too damaged to show. */
    abstract suspend fun deleteDrafts()

    protected fun clearDraftFolder() = draftFolder.clear()

    // Once started, a change finishes even if the screen that asked for it is gone.
    protected suspend fun <T> change(block: suspend () -> T): T = withContext(NonCancellable) { gate.withLock { block() } }

    protected suspend fun <T> write(block: () -> T): T = withContext(Dispatchers.IO) { block() }
}

/** Bytes of every file inside. */
internal fun File.size(): Long = walkTopDown().filter { it.isFile }.sumOf { it.length() }

/** Deletes everything inside, as far as it can. Throws [IOException] when something stays. */
internal fun File.clear() {
    val left = listFiles().orEmpty().filterNot { it.deleteRecursively() }
    if (left.isNotEmpty()) throw IOException("Could not delete ${left.size} files in $name")
}

fun newId(): String = UUID.randomUUID().toString()

internal fun File.savePng(picture: Bitmap) = savePicture(picture, Bitmap.CompressFormat.PNG, 100)

internal fun File.savePicture(picture: Bitmap, format: Bitmap.CompressFormat, quality: Int) =
    saveWhole { if (!picture.compress(format, quality, it)) throw IOException("Could not write $name") }

/** The file appears only when all of it is written. */
internal fun File.saveWhole(write: (OutputStream) -> Unit) {
    val part = File("$path.part")
    try {
        part.outputStream().buffered().use(write)
        if (!part.renameTo(this)) throw IOException("Could not write $name")
    } finally {
        part.delete() // gone already when all went well
    }
}

internal fun AtomicFile.save(bytes: ByteArray) {
    val out = startWrite()
    try {
        out.write(bytes)
        finishWrite(out)
    } catch (e: IOException) {
        failWrite(out)
        throw e
    }
}

internal fun JSONArray.objects() = List(length()) { getJSONObject(it) }

internal fun JSONObject.number(key: String) = getDouble(key).toFloat()

internal fun Design.toJson(cutting: Boolean) = JSONObject()
    .put("cutting", cutting)
    .put("edited", System.currentTimeMillis())
    .put("border", border.toDouble())
    .put("layers", JSONArray(layers.map {
        JSONObject().put("id", it.id).put("kind", it.kind.name).put("value", it.value).put("color", it.color)
            .put("x", it.x.toDouble()).put("y", it.y.toDouble()).put("scale", it.scale.toDouble()).put("angle", it.angle.toDouble())
            .put("motion", it.motion?.name) // null writes nothing
    }))

internal fun JSONObject.toDesign() = Design(
    getJSONArray("layers").objects().map {
        val kind = Kind.entries.find { kind -> kind.name == it.getString("kind") } ?: throw JSONException("Unknown layer kind")
        Layer(
            it.getInt("id"), kind, it.getString("value"), it.getInt("color"),
            it.number("x"), it.number("y"), it.number("scale"), it.number("angle"),
            it.optString("motion").ifEmpty { null }?.let { name ->
                Motion.entries.find { motion -> motion.name == name } ?: throw JSONException("Unknown motion")
            },
        )
    },
    number("border"),
)
