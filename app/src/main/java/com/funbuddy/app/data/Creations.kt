package com.funbuddy.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.funbuddy.app.maker.GifDesign
import com.funbuddy.app.maker.Grid
import com.funbuddy.app.maker.MemeDesign
import com.funbuddy.app.maker.Project
import com.funbuddy.app.maker.Shot
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.OutputStream

/** Unfinished work. Its photos are read only when it is opened. */
class Unfinished<P>(val id: String, val project: P, val thumb: File, val edited: Long)

/**
 * The only owner of what the user made with one maker, finished and unfinished, all in app storage.
 * [name] is "meme" or "gif" and names the folders, so it must never change.
 */
class Creations<P : Project<P>, C : Creation>(
    context: Context,
    private val name: String,
    private val extension: String,
    private val creation: (id: String, file: File, words: String?, shape: Float) -> C,
    private val toJson: (P) -> JSONObject,
    private val toProject: (JSONObject) -> P,
) : Shelf(context, "${name}s", "${name}_drafts") {
    private val index = AtomicFile(File(root, "${name}s.json"))

    /** Newest first. */
    var finished by mutableStateOf(readIndex())
        private set
    var drafts by mutableStateOf(readDrafts())
        private set

    /** Saves finished work, written by [write] off the main thread. One with the same [id] is replaced, and keeps its heart. */
    suspend fun add(id: String, words: String?, shape: Float, write: (OutputStream) -> Unit): C = change {
        // A new name each time, so no screen or app shows the older picture.
        val new = creation(id, File(folder, "$id-${System.currentTimeMillis()}.$extension"), words, shape)
        write { new.file.saveWhole(write) }
        val old = finished.filter { it.id == id }
        update(listOf(new) + (finished - old.toSet()))
        write { old.forEach { it.file.delete() } }
        new
    }

    suspend fun delete(old: Creation) = change {
        update(finished.filter { it.id != old.id })
        write { old.file.delete() }
    }

    /** [files] never change within a draft, so each is written only once. */
    suspend fun saveDraft(id: String, project: P, files: Map<String, Bitmap>, thumb: Bitmap) = change {
        val folder = File(draftFolder, id)
        write {
            folder.mkdirs()
            for ((name, picture) in files) File(folder, name).let {
                if (it.exists()) return@let
                // Photos as fine JPEG, because PNG takes seconds for a big one; stickers need see-through parts.
                if (picture.hasAlpha()) it.savePng(picture) else it.savePicture(picture, Bitmap.CompressFormat.JPEG, 97)
            }
            File(folder, THUMB).savePng(thumb)
            AtomicFile(File(folder, PROJECT)).save(toJson(project).toString().toByteArray())
            folder.listFiles().orEmpty().filter { it.name !in files && it.name != THUMB && it.name != PROJECT }.forEach { it.delete() }
        }
        drafts = listOf(Unfinished(id, project, File(folder, THUMB), System.currentTimeMillis())) + drafts.filter { it.id != id }
    }

    suspend fun openFiles(draft: Unfinished<P>): Map<String, Bitmap> = change {
        write {
            draft.project.files.toSet().associateWith {
                BitmapFactory.decodeFile(File(File(draftFolder, draft.id), it).path) ?: throw IOException("Unreadable draft picture")
            }
        }
    }

    suspend fun deleteDraft(id: String) = change {
        write { File(draftFolder, id).deleteRecursively() }
        drafts = drafts.filter { it.id != id }
    }

    override suspend fun deleteDrafts() = change {
        try {
            write { clearDraftFolder() }
        } finally {
            drafts = write { readDrafts() }
        }
    }

    private suspend fun update(next: List<C>) {
        val json = JSONObject().put("${name}s", JSONArray(next.map {
            JSONObject().put("id", it.id).put("file", it.file.name).put("words", it.words).put("shape", it.shape.toDouble())
        }))
        write { index.save(json.toString().toByteArray()) }
        finished = next
    }

    private fun readIndex(): List<C> {
        if (!index.baseFile.exists()) return emptyList()
        return try {
            JSONObject(index.readFully().decodeToString()).getJSONArray("${name}s").objects().map {
                creation(it.getString("id"), File(folder, it.getString("file")), it.optString("words").ifEmpty { null }, it.number("shape"))
            }.filter { it.file.exists() }
        } catch (e: JSONException) {
            // Keep the damaged list for repair instead of writing over it.
            Log.e("Creations", "The list of ${name}s is damaged", e)
            index.baseFile.renameTo(File(root, "${name}s.damaged.json"))
            emptyList()
        }
    }

    private fun readDrafts(): List<Unfinished<P>> = draftFolder.listFiles().orEmpty().mapNotNull { folder ->
        try {
            val json = JSONObject(AtomicFile(File(folder, PROJECT)).readFully().decodeToString())
            Unfinished(folder.name, toProject(json), File(folder, THUMB), json.getJSONObject("design").getLong("edited"))
        } catch (e: IOException) {
            Log.w("Creations", "Skipped a draft that was never fully saved", e)
            null
        } catch (e: JSONException) {
            Log.w("Creations", "Skipped a damaged draft", e)
            null
        }
    }.sortedByDescending { it.edited }

    private companion object {
        const val THUMB = "thumb.png"
        const val PROJECT = "project.json"
    }
}

fun memeShelf(context: Context) = Creations(context, "meme", "jpg", ::MyMeme, MemeDesign::toJson, JSONObject::toMeme)

fun gifShelf(context: Context) = Creations(context, "gif", "gif", ::MyGif, GifDesign::toJson, JSONObject::toGif)

private fun MemeDesign.toJson() = JSONObject()
    .put("grid", grid.name)
    .put("bar", bar)
    .put("caption", caption)
    .put("shots", shots.toJson())
    .put("design", design.toJson(cutting = false))

private fun JSONObject.toMeme() = MemeDesign(
    Grid.entries.find { it.name == getString("grid") } ?: throw JSONException("Unknown layout"),
    getBoolean("bar"), getString("caption"), toShots(), getJSONObject("design").toDesign(),
)

private fun GifDesign.toJson() = JSONObject()
    .put("shots", shots.toJson())
    .put("ground", ground)
    .put("shape", shape.toDouble())
    .put("speed", speed.toDouble())
    .put("backAndForth", backAndForth)
    .put("design", design.toJson(cutting = false))

private fun JSONObject.toGif() = GifDesign(
    toShots(), getInt("ground"), number("shape"), number("speed"), getBoolean("backAndForth"), getJSONObject("design").toDesign(),
)

private fun List<Shot>.toJson() = JSONArray(map {
    JSONObject().put("photo", it.photo).put("shape", it.shape.toDouble())
        .put("x", it.x.toDouble()).put("y", it.y.toDouble()).put("zoom", it.zoom.toDouble())
})

private fun JSONObject.toShots() =
    getJSONArray("shots").objects().map { Shot(it.getString("photo"), it.number("shape"), it.number("x"), it.number("y"), it.number("zoom")) }
