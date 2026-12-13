package com.afrina.aimuse.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

private const val TAG = "PhotoCaptureHelper"

object PhotoCaptureHelper {

    fun createCameraImageUri(context: Context, folderName: String, prefix: String): Pair<Uri, String> {
        val dir = File(context.filesDir, folderName).apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to Uri.fromFile(file).toString()
    }

    fun copyPickerUriToInternalStorage(
        context: Context,
        sourceUri: Uri,
        folderName: String,
        prefix: String
    ): String? {
        return try {
            val dir = File(context.filesDir, folderName).apply { mkdirs() }
            val destFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(destFile).toString()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist picked image", e)
            null
        }
    }

    fun decodeScaledBitmap(
        context: Context,
        uriString: String?,
        maxDimension: Int = 1024
    ): Bitmap? {
        if (uriString.isNullOrBlank()) return null
        return try {
            val uri = Uri.parse(uriString)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openUriStream(context, uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDimension * 2 ||
                boundsOpts.outHeight / sampleSize > maxDimension * 2
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = openUriStream(context, uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            scaleBitmapIfNeeded(raw, maxDimension)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode bitmap from $uriString", e)
            null
        }
    }

    private fun openUriStream(context: Context, uri: Uri) =
        if (uri.scheme == "file") {
            uri.path?.let { File(it).takeIf(File::exists)?.inputStream() }
        } else {
            context.contentResolver.openInputStream(uri)
        }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / longest.toFloat()
        val matrix = Matrix().apply { postScale(ratio, ratio) }
        val scaled = Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true)
        if (scaled != bitmap) {
            bitmap.recycle()
        }
        return scaled
    }

    fun saveBitmapToInternalPng(
        context: Context,
        bitmap: Bitmap,
        folderName: String,
        prefix: String
    ): String? {
        return try {
            val dir = File(context.filesDir, folderName).apply { mkdirs() }
            val file = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save generated bitmap", e)
            null
        }
    }

    fun renderInstagramStoryPng(
        context: Context,
        backdropBitmap: Bitmap?,
        studioTitle: String,
        headline: String,
        ctaText: String,
        instagramHandle: String
    ): Pair<Bitmap, String>? {
        return try {
            val w = 1080
            val h = 1920
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(out)

            val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            bgPaint.shader = android.graphics.LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(0xFF0B0B0E.toInt(), 0xFF1C1712.toInt(), 0xFF0B0B0E.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            if (backdropBitmap != null) {
                val scale = maxOf(w.toFloat() / backdropBitmap.width, h.toFloat() / backdropBitmap.height)
                val sw = backdropBitmap.width * scale
                val sh = backdropBitmap.height * scale
                val left = (w - sw) / 2f
                val top = (h - sh) / 2f
                canvas.drawBitmap(
                    backdropBitmap,
                    null,
                    android.graphics.RectF(left, top, left + sw, top + sh),
                    android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
                )
            }

            val topScrim = android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(
                    0f, 0f, 0f, 520f,
                    0xDD0B0B0E.toInt(), 0x00000000,
                    android.graphics.Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), 520f, topScrim)

            val bottomScrim = android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(
                    0f, 1180f, 0f, h.toFloat(),
                    0x00000000, 0xEE0B0B0E.toInt(),
                    android.graphics.Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 1180f, w.toFloat(), h.toFloat(), bottomScrim)

            val borderPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFD4AF37.toInt()
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = 6f
            }
            canvas.drawRoundRect(android.graphics.RectF(36f, 36f, w - 36f, h - 36f), 40f, 40f, borderPaint)

            val titlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFD4AF37.toInt()
                textSize = 48f
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText(studioTitle.take(36), w / 2f, 150f, titlePaint)

            val headlinePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFDFBF7.toInt()
                textSize = 54f
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            val words = headline.trim().split(" ")
            val lines = mutableListOf<String>()
            var current = ""
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (headlinePaint.measureText(candidate) <= w - 160f) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) lines.add(current)
                    current = word
                }
            }
            if (current.isNotEmpty()) lines.add(current)

            var y = 1480f
            lines.take(3).forEach { line ->
                canvas.drawText(line, w / 2f, y, headlinePaint)
                y += 72f
            }

            val pillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFD4AF37.toInt()
                style = android.graphics.Paint.Style.FILL
            }
            val pillRect = android.graphics.RectF(180f, 1690f, w - 180f, 1790f)
            canvas.drawRoundRect(pillRect, 50f, 50f, pillPaint)

            val ctaPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0B0B0E.toInt()
                textSize = 40f
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText(ctaText.take(38), w / 2f, 1754f, ctaPaint)

            if (instagramHandle.isNotBlank()) {
                val handlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFE6C567.toInt()
                    textSize = 36f
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                canvas.drawText(instagramHandle.take(32), w / 2f, 1850f, handlePaint)
            }

            val savedUri = saveBitmapToInternalPng(context, out, "bridal_previews", "ig_story")
            if (savedUri == null) {
                out.recycle()
                return null
            }
            Pair(out, savedUri)
        } catch (e: Exception) {
            Log.e(TAG, "Story PNG render failed", e)
            null
        }
    }
}
