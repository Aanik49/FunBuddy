package com.funbuddy.app.maker

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.funbuddy.app.R
import com.funbuddy.app.Sound
import com.funbuddy.app.data.Creation
import com.funbuddy.app.data.Creations
import com.funbuddy.app.data.MySticker
import com.funbuddy.app.data.Unfinished
import com.funbuddy.app.data.newId
import com.funbuddy.app.data.readPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream

enum class ProjectStep { Start, Edit, Ready }

/**
 * The open meme or GIF project: undo, drafts, layers and photos work the same for both. Survives rotation;
 * finished work and drafts live in [shelf]. [photoSize] is the longest side of a photo in memory. At most
 * [openFiles] photos stay open for undo; older steps that need more are forgotten.
 */
abstract class ProjectModel<P : Project<P>, C : Creation>(
    app: Application,
    val shelf: Creations<P, C>,
    private val empty: P,
    detail: Int,
    private val photoSize: Int,
    private val openFiles: Int,
    @StringRes private val openFailed: Int,
) : MakerBase(app), Board {
    protected val pictures = Pictures(app, detail)
    private val files = mutableStateMapOf<String, Bitmap>()

    /** Also the id of the finished work, so finishing it again replaces it. */
    private var id = newId()
    private var unsaved = false

    var step by mutableStateOf(ProjectStep.Start)
        private set
    var finished by mutableStateOf<C?>(null)
        private set

    private var history by mutableStateOf(History(empty, UNDO_STEPS))
    protected var moving by mutableStateOf<P?>(null)
    val project get() = moving ?: history.now
    val canUndo get() = history.canUndo
    val canRedo get() = history.canRedo

    private var pickedLayer by mutableStateOf<Int?>(null)
    override var selected
        get() = pickedLayer
        set(value) {
            pickedLayer = value
            if (value != null) shot = null
        }

    /** Number of the picked photo. Only a photo or a layer is picked, never both. */
    var shot by mutableStateOf<Int?>(null)
        protected set

    override val design get() = project.design
    override val height get() = project.height

    /** Whether a finger is moving the picked layer. */
    val dragging get() = moving != null && selected != null

    override fun parts(): List<Part> = design.layers.mapNotNull(::part)

    private fun part(layer: Layer) =
        (if (layer.kind == Kind.Own) files[layer.value] else pictures.of(layer))?.let { Part(layer, it, pictures.detail) }

    fun photo(id: String) = files[id]

    /** Every open file as it is now, for work off the main thread. */
    protected fun openPhotos() = files.toMap()

    // Moving between steps

    protected fun start(project: P) {
        files.keys.retainAll(project.files.toSet()) // photos of an earlier try that failed halfway
        history = History(project, UNDO_STEPS)
        step = ProjectStep.Edit
        touch()
    }

    protected suspend fun read(uri: Uri): Shot {
        val photo = withContext(Dispatchers.IO) { getApplication<Application>().contentResolver.readPhoto(uri, photoSize) }
        return shotOf(photo)
    }

    protected fun shotOf(photo: Bitmap) = Shot(open(photo), photo.height.toFloat() / photo.width)

    private fun open(picture: Bitmap) = newId().also { files[it] = picture }

    fun open(draft: Unfinished<P>) = work(openFailed) {
        val saved = shelf.openFiles(draft)
        reset()
        id = draft.id
        files.putAll(saved)
        history = History(draft.project, UNDO_STEPS)
        step = ProjectStep.Edit
    }

    fun deleteDraft(draft: Unfinished<P>) = work(R.string.save_failed) { inDraftOrder { shelf.deleteDraft(draft.id) } }

    override suspend fun deleteDrafts() = inDraftOrder { shelf.deleteDrafts() }

    /** Takes the project as it is now. The answer writes the finished file, off the main thread. */
    protected abstract fun export(): (OutputStream) -> Unit

    /** Takes the project as it is now. The answer draws its small picture, off the main thread. */
    protected abstract fun thumb(project: P): () -> Bitmap

    /** Makes the file and puts it with the user's finished work. */
    fun finish() = work(R.string.save_failed) {
        cancelAutosave()
        selected = null
        shot = null
        finished = shelf.add(id, project.words, project.height, export())
        inDraftOrder { shelf.deleteDraft(id) }
        unsaved = false
        step = ProjectStep.Ready
    }

    /** One step back. False when there is no earlier step, so the maker should close. */
    fun back(): Boolean {
        when (step) {
            ProjectStep.Start -> return false
            ProjectStep.Ready -> step = ProjectStep.Edit
            ProjectStep.Edit -> {
                flush()
                reset()
            }
        }
        return true
    }

    fun startOver() = reset()

    // Edit

    protected fun push(next: P) {
        history.push(next)
        touch()
    }

    override fun change(next: Design) = push(project.having(design = next))

    override fun drag(next: Design) {
        moving = project.having(design = next)
    }

    override fun drop() {
        moving?.let { if (it != history.now) push(it) }
        moving = null
    }

    fun add(kind: Kind, value: String, color: Int = 0) {
        val next = project.plus(kind, value, color)
        val layer = next.design.layers.last()
        push(next.having(design = next.design.replace(inside(layer))))
        selected = layer.id
        play(Sound.Drop)
    }

    override fun rewrite(layer: Layer, words: String) = change(design.replace(inside(layer.copy(value = words))))

    private fun inside(layer: Layer) =
        if (layer.kind == Kind.Text) layer.inside(part(layer)?.halfHeight ?: 0f, project.top, project.height) else layer

    /** Copies the sticker into the project, so deleting it later does not change the project. */
    fun add(sticker: MySticker) = work(R.string.photo_failed) {
        val picture = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(sticker.file.path) } ?: throw IOException("Unreadable sticker")
        add(Kind.Own, open(picture))
        forgetOldFiles()
    }

    protected fun forgetOldFiles() {
        fun needed(steps: List<P>) = steps.flatMap { it.files }.toSet()
        history.trim { needed(it).size <= openFiles }
        files.keys.retainAll(needed(history.all))
    }

    fun pickShot(index: Int?) {
        selected = null
        shot = index
    }

    /** Moves and grows photo [index] in its place while the finger is down. */
    fun pull(index: Int, dx: Float, dy: Float, factor: Float = 1f) {
        val now = project
        val photo = now.shots.getOrNull(index) ?: return
        val slot = now.slot(index) ?: return
        moving = now.having(shots = now.shots.toMutableList().also { it[index] = photo.pulled(slot, dx, dy, factor) })
    }

    fun undo() = step(history::undo)
    fun redo() = step(history::redo)

    private fun step(walk: () -> Unit) {
        walk()
        // The picked photo may not exist in this step.
        shot = shot?.takeIf { it < project.shots.size && project.slot(it) != null }
        touch()
    }

    override fun touch() {
        unsaved = true
        super.touch()
    }

    override fun persist() {
        if (step == ProjectStep.Start || !unsaved) return
        unsaved = false
        val id = id
        val project = history.now
        val needed = project.files.toSet()
        val photos = openPhotos().filterKeys(needed::contains)
        val draw = thumb(project)
        writeDraft { shelf.saveDraft(id, project, photos, withContext(Dispatchers.Default) { draw() }) }
    }

    protected fun reset() {
        id = newId()
        history = History(empty, UNDO_STEPS)
        moving = null
        selected = null
        shot = null
        finished = null
        unsaved = false
        files.clear()
        pictures.clear()
        step = ProjectStep.Start
    }
}
