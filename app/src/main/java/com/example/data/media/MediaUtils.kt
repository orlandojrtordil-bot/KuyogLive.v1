package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class ProcessedImage(
    val bitmap: Bitmap,
    val jpegFile: File
)

object MediaUtils {
    private const val MAX_EDGE_PX = 1280
    private const val JPEG_QUALITY = 80

    suspend fun prepareUriForAi(context: Context, uri: Uri): ProcessedImage = withContext(Dispatchers.IO) {
        val orientation = readExifOrientation(context, uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        var stream1: InputStream? = null
        try {
            stream1 = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Unable to read selected image.")
            BitmapFactory.decodeStream(stream1, null, bounds)
        } finally {
            stream1?.close()
        }

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_EDGE_PX)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        var stream2: InputStream? = null
        val decoded: Bitmap = try {
            stream2 = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Unable to decode selected image.")
            BitmapFactory.decodeStream(stream2, null, decodeOpts)
                ?: throw IllegalStateException("Image format could not be decoded.")
        } finally {
            stream2?.close()
        }

        finalizeBitmap(context, decoded, orientation)
    }

    suspend fun prepareFileForAi(context: Context, sourceFile: File): ProcessedImage = withContext(Dispatchers.IO) {
        val exif = ExifInterface(sourceFile.absolutePath)
        val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_EDGE_PX)
        val decoded = BitmapFactory.decodeFile(
            sourceFile.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize }
        ) ?: throw IllegalStateException("Captured image could not be decoded.")

        finalizeBitmap(context, decoded, orientation)
    }

    private fun finalizeBitmap(
        context: Context,
        decoded: Bitmap,
        exifOrientation: Int
    ): ProcessedImage {
        val oriented = applyExifMatrix(decoded, exifOrientation)
        if (oriented != decoded) decoded.recycle()

        val maxDim = max(oriented.width, oriented.height)
        val scaled = if (maxDim > MAX_EDGE_PX) {
            val scale = MAX_EDGE_PX.toFloat() / maxDim.toFloat()
            val w = (oriented.width * scale).roundToInt().coerceAtLeast(1)
            val h = (oriented.height * scale).roundToInt().coerceAtLeast(1)
            val out = Bitmap.createScaledBitmap(oriented, w, h, true)
            if (out != oriented) oriented.recycle()
            out
        } else {
            oriented
        }

        val outFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        val baos = ByteArrayOutputStream()
        var fos: FileOutputStream? = null
        try {
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)
            fos = FileOutputStream(outFile)
            fos.write(baos.toByteArray())
            fos.flush()
        } finally {
            fos?.close()
            baos.close()
        }

        return ProcessedImage(bitmap = scaled, jpegFile = outFile)
    }

    private fun readExifOrientation(context: Context, uri: Uri): Int {
        var stream: InputStream? = null
        return try {
            stream = context.contentResolver.openInputStream(uri)
            if (stream != null) {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } else {
                ExifInterface.ORIENTATION_NORMAL
            }
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        } finally {
            stream?.close()
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var inSampleSize = 1
        val maxDim = max(width, height)
        if (maxDim > maxEdge) {
            while ((maxDim / inSampleSize) > maxEdge * 2) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun applyExifMatrix(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
