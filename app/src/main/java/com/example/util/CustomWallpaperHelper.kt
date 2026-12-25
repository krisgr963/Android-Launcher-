package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Safely copies a zero-permission Photo Picker image into private app storage
 * with memory-safe downsampling so it persists reliably without storage permissions.
 */
object CustomWallpaperHelper {

    private const val FILE_NAME = "custom_wallpaper.jpg"
    private const val MAX_DIMENSION_PX = 2048

    fun wallpaperFile(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

    suspend fun saveFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            // First pass: decode bounds only
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > MAX_DIMENSION_PX ||
                (boundsOpts.outHeight / sampleSize) > MAX_DIMENSION_PX
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val dest = wallpaperFile(appContext)
            val tmp = File(appContext.filesDir, "$FILE_NAME.tmp")
            FileOutputStream(tmp).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                out.flush()
            }
            bitmap.recycle()
            if (tmp.renameTo(dest)) {
                dest.absolutePath
            } else {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
                dest.absolutePath
            }
        }.getOrNull()
    }

    suspend fun clear(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            val file = wallpaperFile(context)
            if (file.exists()) file.delete()
        }
    }
}
