package com.funbuddy.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.funbuddy.app.R
import com.funbuddy.app.data.Meme
import com.funbuddy.app.data.MySticker
import com.funbuddy.app.data.StarterSticker
import com.funbuddy.app.data.Sticker
import com.funbuddy.app.maker.scenePicture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

private object Loaded : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.asAndroidBitmap().allocationByteCount
}

/**
 * Picture from app storage, read off the main thread. [version] tells rewrites of the same file apart.
 * [side] is about how many pixels the longest side needs; a bigger file is read smaller, to save memory.
 */
@Composable
fun FileImage(file: File, description: String?, modifier: Modifier, version: Long = 0, side: Int = 256) {
    LoadedImage("${file.path}:$version:$side", description, modifier) {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, options)
        options.inSampleSize = Integer.highestOneBit((max(options.outWidth, options.outHeight) / side).coerceAtLeast(1))
        options.inJustDecodeBounds = false
        BitmapFactory.decodeFile(file.path, options)
    }
}

/** A whole-scene starter meme, with its words if [worded]. The [big] one has twice the pixels each way. */
@Composable
fun SceneImage(meme: Meme, description: String?, modifier: Modifier, worded: Boolean = true, big: Boolean = false) {
    val resources = LocalContext.current.resources
    LoadedImage("${meme.id}:$worded:$big", description, modifier) { scenePicture(resources, meme, worded, if (big) 1 else 2) }
}

/** The picture [load] makes off the main thread, remembered under [key]. Null until it is there. */
@Composable
internal fun loaded(key: String, load: () -> Bitmap?): ImageBitmap? {
    val picture by produceState(Loaded[key], key) {
        value = Loaded[key] ?: withContext(Dispatchers.IO) { load()?.asImageBitmap() }?.also { Loaded.put(key, it) }
    }
    return picture
}

@Composable
private fun LoadedImage(key: String, description: String?, modifier: Modifier, load: () -> Bitmap?) {
    loaded(key, load).let {
        if (it != null) Image(it, description, modifier)
        else Box(modifier.semantics { if (description != null) contentDescription = description })
    }
}

/** Any sticker, starter or user made. */
@Composable
fun StickerImage(sticker: Sticker, modifier: Modifier, small: Boolean = true, silent: Boolean = false) = when (sticker) {
    is StarterSticker -> Image(painterResource(sticker.art), if (silent) null else stringResource(sticker.label), modifier)
    is MySticker -> FileImage(
        sticker.file, if (silent) null else sticker.words ?: stringResource(R.string.my_sticker), modifier, side = if (small) 256 else 512,
    )
}
