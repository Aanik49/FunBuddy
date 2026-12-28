package com.funbuddy.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.widget.ImageView
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** A GIF from app storage, playing for ever. */
@Composable
fun GifImage(file: File, description: String, modifier: Modifier) {
    val picture by produceState<Drawable?>(null, file) {
        value = try {
            withContext(Dispatchers.IO) { readGif(file) }
        } catch (e: IOException) {
            Log.w("GifImage", "Unreadable GIF", e)
            null
        }
    }
    Box(modifier.semantics { contentDescription = description }, propagateMinConstraints = true) {
        if (picture != null) AndroidView(
            { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_XY } },
            onRelease = { (it.drawable as? Animatable)?.stop() },
        ) {
            if (it.drawable !== picture) {
                it.setImageDrawable(picture)
                (picture as? Animatable)?.start()
            }
        }
    }
}

@Throws(IOException::class)
private fun readGif(file: File): Drawable =
    if (Build.VERSION.SDK_INT >= 28) ImageDecoder.decodeDrawable(ImageDecoder.createSource(file)) else OldGif(file)

/** Android 8 has no animated drawable. Its GIF reader draws on plain bitmaps only, so each frame goes through one. */
@Suppress("DEPRECATION")
private class OldGif(file: File) : Drawable() {
    private val movie = android.graphics.Movie.decodeFile(file.path) ?: throw IOException("Unreadable GIF")
    private val frame = Bitmap.createBitmap(movie.width(), movie.height(), Bitmap.Config.ARGB_8888)
    private val pen = Canvas(frame)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)

    override fun draw(canvas: Canvas) {
        movie.setTime((SystemClock.uptimeMillis() % movie.duration().coerceAtLeast(1)).toInt())
        movie.draw(pen, 0f, 0f)
        canvas.drawBitmap(frame, null, bounds, paint)
        invalidateSelf()
    }

    override fun getIntrinsicWidth() = movie.width()
    override fun getIntrinsicHeight() = movie.height()
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(filter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}
