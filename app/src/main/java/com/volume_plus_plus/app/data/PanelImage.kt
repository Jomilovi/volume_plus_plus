package com.volume_plus_plus.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

/** The picture the user chose as panel texture, copied (and downscaled) into app storage. */
object PanelImage {
    private const val MAX_SIDE = 1440
    private var cached: Bitmap? = null
    private var cachedStamp = 0L

    private fun file(context: Context) = File(context.filesDir, "panel_image.png")

    fun exists(context: Context): Boolean = file(context).exists()

    fun load(context: Context): Bitmap? {
        val f = file(context)
        if (!f.exists()) return null
        if (cached == null || cachedStamp != f.lastModified()) {
            cached = runCatching { BitmapFactory.decodeFile(f.path) }.getOrNull()
            cachedStamp = f.lastModified()
        }
        return cached
    }

    fun delete(context: Context) {
        file(context).delete()
        cached = null
    }

    fun save(context: Context, uri: Uri): Boolean = runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, options) }!!
        file(context).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        cached = null
    }.isSuccess
}
