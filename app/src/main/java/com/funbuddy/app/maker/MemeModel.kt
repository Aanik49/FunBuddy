package com.funbuddy.app.maker

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.funbuddy.app.R
import com.funbuddy.app.data.Meme
import com.funbuddy.app.data.MyMeme
import com.funbuddy.app.data.saveWhole
import com.funbuddy.app.data.sharedFolder
import com.funbuddy.app.funBuddy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Longest side of a finished meme and of each photo in it. */
private const val MEME_MAX = 2048
private const val MEME_MIN_WIDTH = 1080

class MemeModel(app: Application) :
    ProjectModel<MemeDesign, MyMeme>(app, app.funBuddy.memes, MemeDesign(), detail = 2, MEME_MAX, openFiles = 10, R.string.meme_failed) {
    val meme get() = project

    fun bar(): Bitmap? = if (meme.bar) pictures.bar(meme.caption) else null

    fun pick(uris: List<Uri>) = work(R.string.photo_failed) { begin(uris.take(Grid.Four.slots).map { read(it) }) }

    fun startWith(starter: Meme) = work(R.string.photo_failed) {
        begin(listOf(shotOf(withContext(Dispatchers.Default) { starterPicture(getApplication<Application>().resources, starter) })))
    }

    private fun begin(shots: List<Shot>) = start(MemeDesign(Grid.forCount(shots.size), shots = shots))

    override fun export(): (OutputStream) -> Unit {
        val meme = meme
        val bar = bar()
        val parts = parts()
        val photos = openPhotos()
        return { out ->
            writeMeme(renderMeme(meme, photos::get, bar, parts, exportWidth(meme, photos)), out)
        }
    }

    override fun thumb(project: MemeDesign): () -> Bitmap {
        val bar = bar()
        val parts = parts()
        val photos = openPhotos()
        return { renderMeme(project, photos::get, bar, parts, THUMB_SIZE) }
    }

    /** Puts a photo in slot [index]: an empty one, a filled one, or one past the last for a bigger layout. */
    fun place(uri: Uri, index: Int) = work(R.string.photo_failed) {
        val new = read(uri)
        pickShot(null)
        push(meme.with(new, index))
        forgetOldFiles()
    }

    fun use(grid: Grid) {
        if (grid != meme.grid) push(meme.reshaped(meme.copy(grid = grid)))
    }

    fun caption(words: String) = push(meme.reshaped(meme.copy(bar = true, caption = words)))

    fun showBar(on: Boolean) = push(meme.reshaped(meme.copy(bar = on)))
}

/** A single photo keeps its own pixels, up to [MEME_MAX] on the longest side of the meme. */
private fun exportWidth(meme: MemeDesign, photos: Map<String, Bitmap>): Int {
    val widest = meme.shots.take(meme.grid.slots).maxOfOrNull { photos[it.photo]?.width ?: 0 } ?: 0
    val wanted = max(MEME_MIN_WIDTH, if (meme.grid == Grid.One) widest else min(widest * 2, MEME_MAX))
    return min(wanted.toFloat(), MEME_MAX / max(1f, meme.height)).roundToInt()
}

/** A starter meme as a real file, made the first time it is asked for. */
suspend fun Context.fileOf(starter: Meme): MyMeme = withContext(Dispatchers.IO) {
    val file = File(sharedFolder, "${starter.id}.jpg")
    val design = MemeDesign(bar = !starter.scene, caption = starter.caption, shots = listOf(Shot(starter.id, 1f)))
    if (!file.exists()) {
        val picture = if (starter.scene) scenePicture(resources, starter)
        else starterPicture(resources, starter).let { art -> renderMeme(design, { art }, Pictures(this@fileOf, 2).bar(starter.caption), emptyList(), MEME_MIN_WIDTH) }
        file.saveWhole { writeMeme(picture, it) }
    }
    MyMeme(starter.id, file, starter.caption, design.height)
}

private fun writeMeme(picture: Bitmap, out: OutputStream) {
    if (!picture.compress(Bitmap.CompressFormat.JPEG, 95, out)) throw IOException("Could not write the meme")
}
