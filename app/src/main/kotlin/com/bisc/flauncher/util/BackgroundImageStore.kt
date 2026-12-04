package com.bisc.flauncher.util

import androidx.core.graphics.scale
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

/** Storage of background images in app-private files, with an in-memory cache. */
object BackgroundImageStore {
    // Was 1440 - bigger than most phones actually need (portrait screens are commonly ~1080-1200px
    // wide) and, more importantly, bigger than it needs to be for what this is used for: two of these
    // get alpha-blended over each other for ~220ms during a page-background crossfade. A flat color
    // costs Skia essentially nothing to blend; a large decoded photo bitmap is real per-frame GPU/CPU
    // work, and that gap - invisible for solid colors, real for custom images - matches exactly what
    // was reported (color-to-color transitions stayed smooth, image transitions kept flickering no
    // matter how the crossfade's own timing logic was rewritten). Smaller source bitmaps blend cheaper.
    private const val MAX_DIMENSION = 1080

    /** [wide]: kept up to [WIDE_HEIGHT] high and [WIDE_WIDTH] wide, so a panorama stays sharp. */
    fun save(context: Context, uri: Uri, key: String, wide: Boolean = false): String? {
        return runCatching {
            val bitmap = (if (wide) decodeWide(context, uri) else decodeSampled(context, uri)) ?: return null
            val path = writeToStore(context, bitmap, key)
            // The freshly-picked bitmap is right here in memory - caching it under its final path now
            // means the very first time a page with this background renders, it already has both the
            // image and its luminance (used to decide icon/widget contrast) instead of showing blank
            // until an async decode-from-disk finishes. That blank-then-pop-in was the flicker seen when
            // switching between pages with different, just-picked custom backgrounds.
            cache(path, bitmap)
            path
        }.getOrNull()
    }

    private fun decodeFull(path: String): Bitmap? = BitmapFactory.decodeFile(path)

    /** [path] as stored, or - when that file isn't there - the same file name in this app's own
     *  backgrounds folder. Stored paths are absolute, so ones written under a different app id
     *  (a backup from before the rename) point into a folder this app can't read. */
    fun resolve(context: Context, path: String): String {
        if (File(path).exists()) return path
        val local = File(backgroundsDir(context), File(path).name)
        return if (local.exists()) local.absolutePath else path
    }

    private fun writeToStore(context: Context, bitmap: Bitmap, key: String): String {
        val dir = backgroundsDir(context)
        dir.mkdirs()
        // A new file name per save changes the stored path, which is what makes the UI reload the image.
        val file = File(dir, "${key}_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        filesOf(context, key).filter { it != file }.forEach { it.delete() }
        return file.absolutePath
    }

    private fun cache(path: String, bitmap: Bitmap) {
        val key = cacheKey(path)
        luminanceCache[key] = averageLuminance(bitmap)
        columnCache[key] = columnLuminance(bitmap)
        bitmapCache.put(key, bitmap.asImageBitmap())
    }

    private val bitmapCache = android.util.LruCache<String, ImageBitmap>(
        (Runtime.getRuntime().maxMemory() / 1024L / 6L).toInt().coerceIn(24 * 1024, 96 * 1024)
    ).also { }

    private val luminanceCache = java.util.concurrent.ConcurrentHashMap<String, Float>()

    /** Luminance of [COLUMNS] vertical strips, left to right, for a panorama's parts. */
    private val columnCache = java.util.concurrent.ConcurrentHashMap<String, FloatArray>()

    private fun cacheKey(path: String) = "$path@${File(path).lastModified()}"

    fun peek(path: String): ImageBitmap? = bitmapCache.get(cacheKey(path))

    fun peekLuminance(path: String): Float? = luminanceCache[cacheKey(path)]

    /** Average luminance between [from] and [to] (0 = left edge, 1 = right edge); null = not loaded. */
    fun peekLuminance(path: String, from: Float, to: Float): Float? {
        val columns = columnCache[cacheKey(path)] ?: return null
        val first = (from * COLUMNS).toInt().coerceIn(0, COLUMNS - 1)
        val last = (to * COLUMNS).toInt().coerceIn(first, COLUMNS - 1)
        return (first..last).map { columns[it] }.average().toFloat()
    }

    fun load(context: Context, path: String): ImageBitmap? {
        val key = cacheKey(path)
        bitmapCache.get(key)?.let { return it }
        val bitmap = runCatching { decodeFull(path) }.getOrNull() ?: return null
        luminanceCache[key] = averageLuminance(bitmap)
        columnCache[key] = columnLuminance(bitmap)
        return bitmap.asImageBitmap().also { bitmapCache.put(key, it) }
    }

    private fun averageLuminance(bitmap: Bitmap): Float {
        val small = bitmap.scale(16, 16, true)
        val pixels = IntArray(16 * 16)
        small.getPixels(pixels, 0, 16, 0, 0, 16, 16)
        if (small !== bitmap) small.recycle()
        return pixels.map { androidx.core.graphics.ColorUtils.calculateLuminance(it).toFloat() }.average().toFloat()
    }

    private fun columnLuminance(bitmap: Bitmap): FloatArray {
        val small = bitmap.scale(COLUMNS, 8, true)
        val pixels = IntArray(COLUMNS * 8)
        small.getPixels(pixels, 0, COLUMNS, 0, 0, COLUMNS, 8)
        if (small !== bitmap) small.recycle()
        return FloatArray(COLUMNS) { x -> (0 until 8).map { y -> androidx.core.graphics.ColorUtils.calculateLuminance(pixels[y * COLUMNS + x]) }.average().toFloat() }
    }

    /** A copy of the stored image at [path] under [key], so the two can change apart. */
    fun copy(context: Context, path: String, key: String): String? = runCatching {
        val dir = backgroundsDir(context)
        dir.mkdirs()
        val file = File(dir, "${key}_${System.currentTimeMillis()}.jpg")
        File(path).copyTo(file, overwrite = true)
        filesOf(context, key).filter { it != file }.forEach { it.delete() }
        file.absolutePath
    }.getOrNull()

    fun delete(context: Context, key: String) {
        runCatching { filesOf(context, key).forEach { it.delete() } }
    }

    private fun backgroundsDir(context: Context): File = File(context.filesDir, "backgrounds")

    private fun filesOf(context: Context, key: String): List<File> {
        val timestamped = Regex("^" + Regex.escape(key) + "_[0-9]+[.]jpg$")
        return backgroundsDir(context).listFiles()?.filter { it.name == "$key.jpg" || timestamped.matches(it.name) }.orEmpty()
    }

    private fun decodeSampled(context: Context, uri: Uri): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // decodeStream() always returns null in inJustDecodeBounds mode by design (it only fills
        // outWidth/outHeight) - the `?: return null` below has to key off whether the stream actually
        // opened, not off decodeStream's return value, or this bails out on every single image.
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, boundsOptions)
            true
        } ?: return null

        var sampleSize = 1
        val (width, height) = boundsOptions.outWidth to boundsOptions.outHeight
        while (width / (sampleSize * 2) >= MAX_DIMENSION || height / (sampleSize * 2) >= MAX_DIMENSION) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOptions)
        }
    }

    private const val COLUMNS = 32
    private const val WIDE_HEIGHT = 1440
    private const val WIDE_WIDTH = 4320

    private fun decodeWide(context: Context, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds); true } ?: return null
        val (width, height) = bounds.outWidth to bounds.outHeight
        if (width <= 0 || height <= 0) return null
        var sampleSize = 1
        // Halved while still at least as big as the final size, then scaled exactly.
        val target = minOf(1f, WIDE_HEIGHT.toFloat() / height, WIDE_WIDTH.toFloat() / width)
        while (sampleSize * 2 * target <= 1f) sampleSize *= 2
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
        } ?: return null
        val factor = minOf(1f, WIDE_HEIGHT.toFloat() / decoded.height, WIDE_WIDTH.toFloat() / decoded.width)
        if (factor >= 1f) return decoded
        val scaled = decoded.scale((decoded.width * factor).toInt().coerceAtLeast(1), (decoded.height * factor).toInt().coerceAtLeast(1), true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }
}
