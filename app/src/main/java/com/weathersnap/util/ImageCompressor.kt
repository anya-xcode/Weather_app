package com.weathersnap.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Compresses captured images to reduce file size.
 * Returns the compressed file path along with original and compressed sizes.
 */
@Singleton
class ImageCompressor @Inject constructor() {

    data class CompressionResult(
        val compressedPath: String,
        val originalSize: Long,
        val compressedSize: Long
    )

    /**
     * Compresses an image file by:
     * 1. Downscaling if dimensions exceed maxDimension
     * 2. Re-encoding as JPEG with specified quality
     */
    fun compressImage(
        context: Context,
        originalPath: String,
        quality: Int = 75,
        maxDimension: Int = 1280
    ): CompressionResult {
        val originalFile = File(originalPath)
        val originalSize = originalFile.length()

        // Decode bounds first to calculate sample size
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(originalPath, options)

        // Calculate inSampleSize for downscaling
        val sampleSize = calculateInSampleSize(options, maxDimension, maxDimension)

        // Decode with sample size
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        val bitmap = BitmapFactory.decodeFile(originalPath, decodeOptions)
            ?: throw IllegalStateException("Failed to decode image: $originalPath")

        // Further scale if still too large
        val scaledBitmap = scaleBitmap(bitmap, maxDimension)

        // Write compressed file
        val compressedFile = File(
            context.cacheDir,
            "compressed_${System.currentTimeMillis()}.jpg"
        )
        FileOutputStream(compressedFile).use { fos ->
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, fos)
        }

        // Clean up bitmaps
        if (scaledBitmap != bitmap) {
            bitmap.recycle()
        }
        scaledBitmap.recycle()

        return CompressionResult(
            compressedPath = compressedFile.absolutePath,
            originalSize = originalSize,
            compressedSize = compressedFile.length()
        )
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun scaleBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        if (width <= maxDimension && height <= maxDimension) {
            return bitmap
        }

        val ratio = minOf(
            maxDimension.toFloat() / width,
            maxDimension.toFloat() / height
        )

        val newWidth = (width * ratio).toInt()
        val newHeight = (height * ratio).toInt()

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    /**
     * Deletes a temporary image file if it exists.
     */
    fun deleteTempFile(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            if (file.exists()) file.delete()
        } catch (_: Exception) { }
    }
}
