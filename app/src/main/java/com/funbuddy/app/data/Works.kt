package com.funbuddy.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.funbuddy.app.maker.Design
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException

/** An unfinished sticker. [cutting] is true while its photo is still being cut out. */
class Draft(val id: String, val cutting: Boolean, val design: Design, val thumb: File, val edited: Long)

/** The heavy part of a draft, read only when it is opened. */
class DraftPhoto(val photo: Bitmap, val mask: ByteArray?)

/** The only owner of the stickers, packs and unfinished stickers the user made, all in app storage. */
class Works(context: Context) : Shelf(context, "stickers", "drafts") {
    private val index = AtomicFile(File(root, "works.json"))

    /** Newest first. */
    var stickers by mutableStateOf(emptyList<MySticker>())
        private set

    /** Packs the user made, newest first. */
    var packs by mutableStateOf(emptyList<Pack>())
        private set
    var drafts by mutableStateOf(readDrafts())
        private set

    init {
        readIndex()
    }

    suspend fun addSticker(picture: Bitmap, packId: String, words: String?) = change {
        val id = newId()
        val sticker = MySticker(id, packId, File(folder, "$id.png"), words)
        write { sticker.file.savePng(picture) }
        update(listOf(sticker) + stickers, packs)
    }

    suspend fun deleteSticker(sticker: MySticker) = change {
        update(stickers - sticker, packs)
        write { sticker.file.delete() }
    }

    suspend fun addPack(name: String): Pack = change {
        Pack(newId(), packColor(packs.size), name = name).also { update(stickers, listOf(it) + packs) }
    }

    suspend fun renamePack(id: String, name: String) = change {
        update(stickers, packs.map { if (it.id == id) it.copy(name = name) else it })
    }

    /** Deletes a pack the user made, with every sticker in it. Returns the ids of those stickers. */
    suspend fun deletePack(id: String): List<String> = change {
        val gone = stickers.filter { it.packId == id }
        update(stickers - gone.toSet(), packs.filter { it.id != id })
        write { gone.forEach { it.file.delete() } }
        gone.map { it.id }
    }

    /** [photo] never changes within a draft, so it is written only once. */
    suspend fun saveDraft(id: String, cutting: Boolean, design: Design, photo: Bitmap?, mask: ByteArray?, thumb: Bitmap) = change {
        val folder = File(draftFolder, id)
        write {
            folder.mkdirs()
            if (photo != null) File(folder, PHOTO).let { if (!it.exists()) it.savePng(photo) }
            if (mask != null) AtomicFile(File(folder, MASK)).save(mask)
            File(folder, THUMB).savePng(thumb)
            AtomicFile(File(folder, PROJECT)).save(design.toJson(cutting).toString().toByteArray())
        }
        drafts = listOf(Draft(id, cutting, design, File(folder, THUMB), System.currentTimeMillis())) + drafts.filter { it.id != id }
    }

    /** Null for a text only draft. */
    suspend fun openPhoto(draft: Draft): DraftPhoto? = change {
        write {
            val folder = File(draftFolder, draft.id)
            val file = File(folder, PHOTO)
            if (!file.exists()) return@write null
            val photo = BitmapFactory.decodeFile(file.path) ?: throw IOException("Unreadable draft photo")
            DraftPhoto(photo, File(folder, MASK).takeIf { it.exists() }?.let { AtomicFile(it).readFully() })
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

    private suspend fun update(newStickers: List<MySticker>, newPacks: List<Pack>) {
        val json = JSONObject()
            .put("stickers", JSONArray(newStickers.map {
                JSONObject().put("id", it.id).put("pack", it.packId).put("words", it.words)
            }))
            .put("packs", JSONArray(newPacks.map { JSONObject().put("id", it.id).put("color", it.color).put("name", it.name) }))
        write { index.save(json.toString().toByteArray()) }
        stickers = newStickers
        packs = newPacks
    }

    private fun readIndex() {
        if (!index.baseFile.exists()) return
        try {
            val json = JSONObject(index.readFully().decodeToString())
            packs = json.getJSONArray("packs").objects().map { Pack(it.getString("id"), it.getLong("color"), name = it.getString("name")) }
            stickers = json.getJSONArray("stickers").objects().map {
                val id = it.getString("id")
                MySticker(id, it.getString("pack"), File(folder, "$id.png"), it.optString("words").ifEmpty { null })
            }.filter { it.file.exists() }
        } catch (e: JSONException) {
            // Keep the damaged list for repair instead of writing over it.
            Log.e("Works", "Sticker list is damaged", e)
            index.baseFile.renameTo(File(root, "works.damaged.json"))
        }
    }

    private fun readDrafts(): List<Draft> = draftFolder.listFiles().orEmpty().mapNotNull { folder ->
        try {
            val json = JSONObject(AtomicFile(File(folder, PROJECT)).readFully().decodeToString())
            Draft(folder.name, json.getBoolean("cutting"), json.toDesign(), File(folder, THUMB), json.getLong("edited"))
        } catch (e: IOException) {
            Log.w("Works", "Skipped a draft that was never fully saved", e)
            null
        } catch (e: JSONException) {
            Log.w("Works", "Skipped a damaged draft", e)
            null
        }
    }.sortedByDescending { it.edited }

    private companion object {
        const val PHOTO = "photo.png"
        const val MASK = "mask.bin"
        const val THUMB = "thumb.png"
        const val PROJECT = "project.json"
    }
}
