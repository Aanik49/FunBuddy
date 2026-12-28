package com.funbuddy.app.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

const val STICKER_TYPE = "image/png"
const val MEME_TYPE = "image/jpeg"
const val GIF_TYPE = "image/gif"

/** Whether an app that takes these kinds of content takes our stickers. */
fun takesStickers(types: Array<String>?) = types.orEmpty().any { it == STICKER_TYPE || it == "image/*" || it == "*/*" }

/** Copies made for other apps to read. Only these are ours in the cache: Android keeps files of its own there. */
val Context.sharedFolder get() = File(cacheDir, "shared").apply { mkdirs() }

/** Address other apps can read this one sticker from. Starter art is copied to a file the first time. */
suspend fun Context.stickerUri(sticker: Sticker): Uri = withContext(Dispatchers.IO) {
    val file = when (sticker) {
        is MySticker -> sticker.file
        is StarterSticker -> File(sharedFolder, "${sticker.id}.png").also {
            if (!it.exists()) it.savePng(BitmapFactory.decodeResource(resources, sticker.art))
        }
    }
    fileUri(file)
}

fun Context.fileUri(file: File): Uri = FileProvider.getUriForFile(this, "$packageName.files", file)

/** Android's share menu for one picture. */
fun sharePicture(uri: Uri, type: String): Intent = Intent.createChooser(
    Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        .apply { clipData = ClipData.newRawUri(null, uri) }, // carries the read permission through the menu
    null,
)
