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
    /** Kept just big enough to fill the screen without being stretched, so it stays sharp; anything
     *  bigger would only cost memory and blending time. [wide]: a panorama keeps the screen's height
     *  as far as its width allows. */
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
        val (width, height) = bounds(context, uri) ?: return null
        val (short, long) = screen(context)
        // Fills the screen in portrait, cropped at the sides or top and bottom.
        return decodeScaled(context, uri, width, minOf(1f, maxOf(short.toFloat() / width, long.toFloat() / height)))
    }

    private fun bounds(context: Context, uri: Uri): Pair<Int, Int>? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        return (options.outWidth to options.outHeight).takeIf { it.first > 0 && it.second > 0 }
    }

    private fun screen(context: Context): Pair<Int, Int> {
        val metrics = context.resources.displayMetrics
        return minOf(metrics.widthPixels, metrics.heightPixels) to maxOf(metrics.widthPixels, metrics.heightPixels)
    }

    /** Decodes at [factor] of the size without ever holding the full picture: halved while that
     *  stays big enough, the rest scaled while decoding. */
    private fun decodeScaled(context: Context, uri: Uri, width: Int, factor: Float): Bitmap? {
        var sample = 1
        while (sample * 2 * factor <= 1f) sample *= 2
        val target = (width * factor).toInt().coerceAtLeast(1)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            if (factor < 1f) {
                inScaled = true
                inDensity = width / sample
                inTargetDensity = target
            }
        }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private const val COLUMNS = 32
    /** Wide pictures stay below what every graphics chip can draw at once, and below a memory budget. */
    private const val WIDE_MAX_WIDTH = 8192
    private const val WIDE_MAX_PIXELS = 12_000_000f

    private fun decodeWide(context: Context, uri: Uri): Bitmap? {
        val (width, height) = bounds(context, uri) ?: return null
        val (_, long) = screen(context)
        val factor = minOf(1f, long.toFloat() / height, WIDE_MAX_WIDTH.toFloat() / width, kotlin.math.sqrt(WIDE_MAX_PIXELS / (width.toFloat() * height)))
        return decodeScaled(context, uri, width, factor)
    }
}
