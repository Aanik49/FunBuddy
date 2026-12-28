package com.funbuddy.app.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

/** Longest side of a photo in the Sticker Maker: twice a finished sticker, and about 4 MB in memory. */
const val PHOTO_MAX = 1024

/** Reads a picked photo upright and already scaled down, so a huge camera file never fills the memory. */
@Throws(IOException::class)
fun ContentResolver.readPhoto(uri: Uri, longest: Int = PHOTO_MAX): Bitmap =
    if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(this, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE // the cutout reads single pixels
            val shrink = longest.toFloat() / max(info.size.width, info.size.height)
            if (shrink < 1f) {
                decoder.setTargetSize(
                    (info.size.width * shrink).roundToInt().coerceAtLeast(1), (info.size.height * shrink).roundToInt().coerceAtLeast(1),
                )
            }
        }.let { if (it.config == Bitmap.Config.ARGB_8888) it else it.copy(Bitmap.Config.ARGB_8888, false) }
    } else {
        readPhotoOld(uri, longest)
    }

/** Android 8 has no ImageDecoder: the photo is read in a rough size, then scaled and turned by hand. */
private fun ContentResolver.readPhotoOld(uri: Uri, wanted: Int): Bitmap {
    fun open() = openInputStream(uri) ?: throw IOException("No access to the photo")
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open().use { BitmapFactory.decodeStream(it, null, options) }
    val longest = max(options.outWidth, options.outHeight)
    options.inJustDecodeBounds = false
    options.inSampleSize = Integer.highestOneBit((longest / wanted).coerceAtLeast(1))
    val rough = open().use { BitmapFactory.decodeStream(it, null, options) } ?: throw IOException("Not a readable picture")
    val degrees = when (open().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0) }) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    val shrink = (wanted.toFloat() / max(rough.width, rough.height)).coerceAtMost(1f)
    val fix = Matrix().apply {
        postScale(shrink, shrink)
        postRotate(degrees)
    }
    return Bitmap.createBitmap(rough, 0, 0, rough.width, rough.height, fix, true)
}
