package com.funbuddy.app.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore.Images.Media
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ALBUM = "Fun Buddy"

/** Android 8 and 9 let an app add to the gallery only with the storage permission. */
val galleryNeedsPermission get() = Build.VERSION.SDK_INT < 29

/** Copies a finished picture into the phone's gallery as it is. */
suspend fun Context.saveToGallery(file: File, type: String): Unit = withContext(Dispatchers.IO) {
    val name = "FunBuddy_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.${file.extension}"
    if (Build.VERSION.SDK_INT < 29) {
        @Suppress("DEPRECATION")
        val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), ALBUM)
        folder.mkdirs()
        val copy = file.copyTo(File(folder, name))
        MediaScannerConnection.scanFile(this@saveToGallery, arrayOf(copy.path), arrayOf(type), null)
        return@withContext
    }
    val details = ContentValues().apply {
        put(Media.DISPLAY_NAME, name)
        put(Media.MIME_TYPE, type)
        put(Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$ALBUM")
        put(Media.IS_PENDING, 1) // hidden until it is complete
    }
    val uri = contentResolver.insert(Media.EXTERNAL_CONTENT_URI, details) ?: throw IOException("Gallery refused the picture")
    try {
        (contentResolver.openOutputStream(uri) ?: throw IOException("Gallery gave no file")).use { out -> file.inputStream().use { it.copyTo(out) } }
        contentResolver.update(uri, ContentValues().apply { put(Media.IS_PENDING, 0) }, null, null)
    } catch (e: IOException) {
        contentResolver.delete(uri, null, null)
        throw e
    }
}
