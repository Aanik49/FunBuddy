package com.funbuddy.app.maker

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import com.funbuddy.app.data.Draft
import com.funbuddy.app.data.Pack
import com.funbuddy.app.data.newId
import com.funbuddy.app.data.readPhoto
import com.funbuddy.app.funBuddy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Step { Start, Cut, Decorate, Save }

/** The open sticker project. Survives rotation; saved work and drafts live in [works]. */
class MakerModel(app: Application) : MakerBase(app), Board {
    val works = app.funBuddy.works

    private val pictures = Pictures(app)
    private var id = newId()

    var step by mutableStateOf(Step.Start)
        private set

    var cut by mutableStateOf<Cut?>(null)
        private set
    private var cutImage by mutableStateOf<Bitmap?>(null)

    private var designs by mutableStateOf(History(Design(), UNDO_STEPS))
    private var moving by mutableStateOf<Design?>(null)

    override val design get() = moving ?: designs.now
    override val height get() = 1f
    override var selected by mutableStateOf<Int?>(null)
    val canUndo get() = designs.canUndo
    val canRedo get() = designs.canRedo

    override fun parts(): List<Part> = design.layers.mapNotNull(::part)

    private fun part(layer: Layer) = (if (layer.kind == Kind.Photo) cutImage else pictures.of(layer))?.let { Part(layer, it) }

    // Start

    fun pick(uri: Uri) = work(R.string.photo_failed) {
        val photo = withContext(Dispatchers.IO) { getApplication<Application>().contentResolver.readPhoto(uri) }
        reset()
        cut = Cut(photo)
        step = Step.Cut
        touch()
    }

    fun textOnly() {
        reset()
        step = Step.Decorate
    }

    fun open(draft: Draft) = work(R.string.draft_failed) {
        val saved = works.openPhoto(draft)
        reset()
        id = draft.id
        cut = saved?.let { Cut(it.photo, it.mask) }
        designs = History(draft.design, UNDO_STEPS)
        if (!draft.cutting) cutImage = cut?.let { withContext(Dispatchers.Default) { it.photo.cutOut(it.history.now) } }
        step = if (draft.cutting && cut != null) Step.Cut else Step.Decorate
    }

    fun deleteDraft(draft: Draft) = work(R.string.save_failed) { inDraftOrder { works.deleteDraft(draft.id) } }

    override suspend fun deleteDrafts() = inDraftOrder { works.deleteDrafts() }

    // Moving between steps

    fun next() {
        when (step) {
            Step.Cut -> work(R.string.save_failed) {
                val image = withContext(Dispatchers.Default) { cut?.let { it.photo.cutOut(it.history.now) } }
                if (image == null) {
                    problem = R.string.nothing_left
                    return@work
                }
                cutImage = image
                if (design.layers.none { it.kind == Kind.Photo }) designs.push(design.plus(Kind.Photo))
                step = Step.Decorate
                play(Sound.Cut)
                flush()
            }
            Step.Decorate -> {
                selected = null
                step = Step.Save
                flush()
            }
            Step.Start, Step.Save -> Unit
        }
    }

    /** One step back. False when there is no earlier step, so the maker should close. */
    fun back(): Boolean {
        selected = null
        var leave = false
        when (step) {
            Step.Start -> return false
            Step.Save -> step = Step.Decorate
            Step.Decorate -> if (cut != null) step = Step.Cut else leave = true
            Step.Cut -> leave = true
        }
        flush()
        if (leave) reset()
        return true
    }

    // Decorate

    override fun change(next: Design) {
        designs.push(next)
        touch()
    }

    fun add(kind: Kind, value: String, color: Int = 0) {
        // New words go near the top, where they do not hide the photo.
        val next = design.plus(kind, value, color, y = if (kind == Kind.Text && design.layers.isNotEmpty()) 0.2f else 0.5f)
        val layer = next.layers.last()
        change(next.replace(inside(layer)))
        selected = layer.id
        play(Sound.Drop)
    }

    override fun rewrite(layer: Layer, words: String) = change(design.replace(inside(layer.copy(value = words))))

    private fun inside(layer: Layer) = if (layer.kind == Kind.Text) layer.inside(part(layer)?.halfHeight ?: 0f, 0f, 1f) else layer

    override fun drag(next: Design) {
        moving = next
    }

    override fun drop() {
        moving?.let { if (it != designs.now) change(it) }
        moving = null
    }

    fun undo() {
        designs.undo()
        touch()
    }

    fun redo() {
        designs.redo()
        touch()
    }

    // Save and packs

    fun save(packId: String, onSaved: () -> Unit) = work(R.string.save_failed) {
        cancelAutosave()
        val parts = parts()
        val border = design.border
        val picture = withContext(Dispatchers.Default) { render(parts, border, STICKER_SIZE) }
        works.addSticker(picture, packId, design.words)
        inDraftOrder { works.deleteDraft(id) }
        reset()
        onSaved()
    }

    fun addPack(name: String, onAdded: (Pack) -> Unit) = work(R.string.save_failed) { onAdded(works.addPack(name)) }

    override fun persist() {
        val cut = cut
        val design = designs.now
        if (step == Step.Start || (cut == null && design.layers.isEmpty())) return
        val cutting = step == Step.Cut
        val id = id
        val mask = cut?.history?.now
        val parts = if (cutting) emptyList() else parts()
        writeDraft {
            val thumb = withContext(Dispatchers.Default) {
                if (cutting && cut != null && mask != null) {
                    val whole = cut.photo.cutOut(mask) ?: cut.photo
                    render(listOf(Part(Layer(0, Kind.Photo), whole)), 0f, THUMB_SIZE)
                } else {
                    render(parts, design.border, THUMB_SIZE)
                }
            }
            works.saveDraft(id, cutting, design, cut?.photo, mask, thumb)
        }
    }

    private fun reset() {
        id = newId()
        cut = null
        cutImage = null
        designs = History(Design(), UNDO_STEPS)
        moving = null
        selected = null
        pictures.clear()
        step = Step.Start
    }
}
