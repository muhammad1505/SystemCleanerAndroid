package com.example.systemcleaner.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import android.util.Size
import kotlin.math.max

object MediaThumbnails {
    private const val THUMB_PX = 160
    private val thumbnailCategories = setOf("Foto", "Video", "Stiker")

    private val cache = object : LruCache<String, Bitmap>(64) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    fun cached(item: MediaItem): Bitmap? = cache.get(item.uri.toString())

    fun load(context: Context, item: MediaItem): Bitmap? {
        val key = item.uri.toString()
        cache.get(key)?.let { return it }
        val bitmap = decode(context.applicationContext, item) ?: return null
        cache.put(key, bitmap)
        return bitmap
    }

    private fun decode(context: Context, item: MediaItem): Bitmap? {
        if (item.category !in thumbnailCategories) return null
        val loaded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                context.contentResolver.loadThumbnail(item.uri, Size(THUMB_PX, THUMB_PX), null)
            }.getOrNull()
        } else {
            null
        }
        val bitmap = loaded ?: when (item.category) {
            "Video" -> videoFrame(context, item)
            else -> imageBitmap(context, item)
        }
        return scaleDown(bitmap, THUMB_PX)
    }

    private fun imageBitmap(context: Context, item: MediaItem): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(item.uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        if (maxDim <= 0) return@runCatching null
        var sample = 1
        while (maxDim / sample > THUMB_PX * 2) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(item.uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }.getOrNull()

    private fun videoFrame(context: Context, item: MediaItem): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, item.uri)
            retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scaleDown(bitmap: Bitmap?, maxSize: Int): Bitmap? {
        if (bitmap == null) return null
        val maxDim = max(bitmap.width, bitmap.height)
        if (maxDim <= maxSize || maxDim <= 0) return bitmap
        val scale = maxSize.toFloat() / maxDim
        val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(bitmap, width, height, true) }.getOrDefault(bitmap)
    }
}
