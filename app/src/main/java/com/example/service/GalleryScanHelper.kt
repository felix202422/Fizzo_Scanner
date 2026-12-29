package com.example.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

object GalleryScanHelper {

    private fun createScanner() = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
    )

    suspend fun scanImageUri(context: Context, uri: Uri): Result<List<Barcode>> = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { continuation ->
            try {
                val inputImage = InputImage.fromFilePath(context, uri)
                val scanner = createScanner()

                scanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        val validBarcodes = barcodes.filter { it.rawValue?.isNotBlank() == true }
                        continuation.resume(Result.success(validBarcodes))
                    }
                    .addOnFailureListener { exception ->
                        continuation.resume(Result.failure(exception))
                    }
            } catch (e: Exception) {
                continuation.resume(Result.failure(e))
            }
        }
    }

    suspend fun scanBitmap(bitmap: Bitmap): Result<List<Barcode>> = withContext(Dispatchers.Default) {
        try {
            // 1. Primary pass: Full screen capture
            val primary = processBitmapOnce(bitmap)
            if (primary.isNotEmpty()) {
                return@withContext Result.success(primary)
            }

            // 2. Center-region crop & upscale pass (helps for small QR codes inside feed cards)
            val cropW = (bitmap.width * 0.84f).toInt().coerceAtLeast(1)
            val cropH = (bitmap.height * 0.70f).toInt().coerceAtLeast(1)
            val startX = ((bitmap.width - cropW) / 2).coerceAtLeast(0)
            val startY = ((bitmap.height - cropH) / 2).coerceAtLeast(0)
            if (cropW > 100 && cropH > 100) {
                val cropped = Bitmap.createBitmap(bitmap, startX, startY, cropW, cropH)
                val scaled = if (cropW < 1400) {
                    Bitmap.createScaledBitmap(cropped, (cropW * 1.4f).toInt(), (cropH * 1.4f).toInt(), true)
                } else {
                    cropped
                }
                val cropResult = processBitmapOnce(scaled)
                if (scaled !== cropped) scaled.recycle()
                cropped.recycle()
                if (cropResult.isNotEmpty()) {
                    return@withContext Result.success(cropResult)
                }
            }

            // 3. Inverted colors pass (helps for white-on-dark QR codes in dark-mode posts/stories)
            val inverted = createInvertedBitmap(bitmap)
            val invertedResult = processBitmapOnce(inverted)
            inverted.recycle()
            if (invertedResult.isNotEmpty()) {
                return@withContext Result.success(invertedResult)
            }

            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun scanCroppedBitmap(bitmap: Bitmap): Result<List<Barcode>> = withContext(Dispatchers.Default) {
        try {
            val minDim = minOf(bitmap.width, bitmap.height)
            val workingBitmap = if (minDim in 1..899) {
                val scale = (960f / minDim).coerceIn(1.2f, 3.0f)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }

            try {
                // 1. Direct pass on cropped QR photo
                val direct = processBitmapOnce(workingBitmap)
                if (direct.isNotEmpty()) {
                    return@withContext Result.success(direct)
                }

                // 2. Quiet-zone white margin pass (helps if user cropped tightly around QR finder squares)
                val padded = createQuietZoneBitmap(workingBitmap, 36)
                val paddedResult = processBitmapOnce(padded)
                if (paddedResult.isNotEmpty()) {
                    padded.recycle()
                    return@withContext Result.success(paddedResult)
                }

                // 3. Inverted colors pass on quiet-zone padded crop (white-on-dark QR codes)
                val inverted = createInvertedBitmap(padded)
                padded.recycle()
                val invertedResult = processBitmapOnce(inverted)
                inverted.recycle()
                if (invertedResult.isNotEmpty()) {
                    return@withContext Result.success(invertedResult)
                }

                Result.success(emptyList())
            } finally {
                if (workingBitmap !== bitmap) {
                    workingBitmap.recycle()
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun createQuietZoneBitmap(source: Bitmap, paddingPx: Int): Bitmap {
        val output = Bitmap.createBitmap(
            source.width + paddingPx * 2,
            source.height + paddingPx * 2,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(output)
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.drawBitmap(source, paddingPx.toFloat(), paddingPx.toFloat(), null)
        return output
    }

    private suspend fun processBitmapOnce(bitmap: Bitmap): List<Barcode> =
        suspendCancellableCoroutine { continuation ->
            try {
                val inputImage = InputImage.fromBitmap(bitmap, 0)
                val scanner = createScanner()
                scanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        val valid = barcodes.filter { !it.rawValue.isNullOrBlank() }
                        continuation.resume(valid)
                    }
                    .addOnFailureListener {
                        continuation.resume(emptyList())
                    }
            } catch (_: Exception) {
                continuation.resume(emptyList())
            }
        }

    private fun createInvertedBitmap(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint()
        val invertMatrix = ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        paint.colorFilter = ColorMatrixColorFilter(invertMatrix)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }
}

