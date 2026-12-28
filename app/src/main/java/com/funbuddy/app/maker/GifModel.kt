package com.funbuddy.app.maker

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.funbuddy.app.R
import com.funbuddy.app.data.Gif
import com.funbuddy.app.data.MyGif
import com.funbuddy.app.data.saveWhole
import com.funbuddy.app.data.sharedFolder
import com.funbuddy.app.funBuddy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream

/** Photos stay a little bigger than the finished GIF, so zooming in keeps them sharp. */
private const val PHOTO_SIDE = 800

class GifModel(app: Application) :
    ProjectModel<GifDesign, MyGif>(app, app.funBuddy.gifs, GifDesign(), detail = 1, PHOTO_SIDE, openFiles = GIF_PHOTOS * 2, R.string.gif_failed) {
    val gif get() = project

    fun pick(uris: List<Uri>) = work(R.string.photo_failed) { start(GifDesign().with(readAll(uris, GIF_PHOTOS))) }

    fun startWith(starter: Gif) = if (!starter.posed) start(starter.design()) else work(R.string.gif_failed) {
        val poses = withContext(Dispatchers.IO) { getApplication<Application>().resources.poses(starter) }
        start(GifDesign(speed = if (starter.dance) 0.65f else 0.4f).with(poses.map(::shotOf)))
    }

    fun addPhotos(uris: List<Uri>) = work(R.string.photo_failed) {
        val new = readAll(uris, GIF_PHOTOS - gif.shots.size)
        push(gif.with(new))
        pickShot(null)
        forgetOldFiles()
    }

    private suspend fun readAll(uris: List<Uri>, room: Int): List<Shot> {
        if (uris.size > room) problem = R.string.gif_full
        return uris.take(room).map { read(it) }
    }

    fun removePhoto(index: Int) = push(gif.without(index))

    fun movePhoto(from: Int, to: Int) = push(gif.moved(from, to))

    /** Shows a speed while the finger is down; [drop] keeps it. */
    fun speed(value: Float) {
        moving = gif.copy(speed = value)
    }

    fun backAndForth(on: Boolean) = push(gif.copy(backAndForth = on))

    fun move(layer: Layer, motion: Motion?) = change(design.replace(layer.copy(motion = motion)))

    override fun export(): (OutputStream) -> Unit {
        val gif = gif
        val parts = parts()
        val photos = openPhotos()
        return { out -> writeGif(out, gif, photos::get, parts) }
    }

    override fun thumb(project: GifDesign): () -> Bitmap {
        val parts = parts()
        val photos = openPhotos()
        return { renderGifStill(project, photos::get, parts, THUMB_SIZE) }
    }
}

/** A starter GIF as a real file, made the first time it is asked for. */
suspend fun Context.fileOf(starter: Gif): MyGif = withContext(Dispatchers.IO) {
    val file = File(sharedFolder, "${starter.id}.gif")
    if (!file.exists()) {
        if (starter.posed) file.saveWhole { resources.writePoses(it, starter) }
        else {
            val design = starter.design()
            val pictures = Pictures(this@fileOf)
            file.saveWhole { writeGif(it, design, { null }, design.design.layers.map { layer -> Part(layer, pictures.of(layer)) }) }
        }
    }
    MyGif(starter.id, file, null, 1f)
}
