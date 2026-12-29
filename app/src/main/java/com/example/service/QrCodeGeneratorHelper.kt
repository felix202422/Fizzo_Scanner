package com.example.service

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.EnumMap
import java.util.Locale

enum class QrErrorCorrection(val level: ErrorCorrectionLevel, val label: String) {
    MEDIUM(ErrorCorrectionLevel.M, "Medium (~15%)"),
    QUARTILE(ErrorCorrectionLevel.Q, "Quartile (~25%)"),
    HIGH(ErrorCorrectionLevel.H, "High (~30% - Best)")
}

enum class QrResolution(val sizePx: Int, val label: String) {
    HIGH_DEF(1024, "HD (1024px)"),
    ULTRA_HD(2048, "4K (2048px)")
}

enum class QrThemeCategory(val label: String) {
    ALL("All Colors"),
    ESSENTIAL("Classic"),
    DARK("Dark Canvas"),
    ELEGANT("Warm")
}

data class QrColorTheme(
    val id: String,
    val name: String,
    val foregroundColor: Int,
    val backgroundColor: Int,
    val category: QrThemeCategory = QrThemeCategory.ESSENTIAL,
    val subtitle: String = "Light background"
)

data class SelectedFileInfo(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
    val formattedSize: String,
    val localFilePath: String? = null
)

object QrCodeGeneratorHelper {

    val COLOR_THEMES = listOf(
        QrColorTheme("classic_dark", "Midnight Slate", Color.parseColor("#0F172A"), Color.parseColor("#FFFFFF"), QrThemeCategory.ESSENTIAL, "High Contrast"),
        QrColorTheme("cyber_neon", "Cyber Blue", Color.parseColor("#38BDF8"), Color.parseColor("#0F172A"), QrThemeCategory.DARK, "Dark Slate"),
        QrColorTheme("warm_espresso", "Warm Espresso", Color.parseColor("#78350F"), Color.parseColor("#FEF3C7"), QrThemeCategory.ELEGANT, "Pastel Tone")
    )

    suspend fun generateQrBitmap(
        content: String,
        size: Int = 1024,
        errorCorrection: QrErrorCorrection = QrErrorCorrection.HIGH,
        foregroundColor: Int = Color.parseColor("#0F172A"),
        backgroundColor: Int = Color.WHITE,
        centerLogoBitmap: Bitmap? = null,
        margin: Int = 4
    ): Result<Bitmap> = withContext(Dispatchers.Default) {
        if (content.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Content cannot be empty"))
        }

        try {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
                put(EncodeHintType.ERROR_CORRECTION, errorCorrection.level)
                put(EncodeHintType.CHARACTER_SET, "UTF-8")
                put(EncodeHintType.MARGIN, margin)
            }

            val qrWriter = QRCodeWriter()
            val bitMatrix = qrWriter.encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            val matrixWidth = bitMatrix.width
            val matrixHeight = bitMatrix.height

            val pixels = IntArray(matrixWidth * matrixHeight)
            for (y in 0 until matrixHeight) {
                val offset = y * matrixWidth
                for (x in 0 until matrixWidth) {
                    pixels[offset + x] = if (bitMatrix.get(x, y)) foregroundColor else backgroundColor
                }
            }

            val bitmap = Bitmap.createBitmap(matrixWidth, matrixHeight, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, matrixWidth, 0, 0, matrixWidth, matrixHeight)

            if (centerLogoBitmap != null) {
                val finalBitmap = overlayCenterLogo(bitmap, centerLogoBitmap, backgroundColor)
                Result.success(finalBitmap)
            } else {
                Result.success(bitmap)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun overlayCenterLogo(baseBitmap: Bitmap, logoBitmap: Bitmap, badgeBgColor: Int): Bitmap {
        val width = baseBitmap.width
        val height = baseBitmap.height
        val outputBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outputBitmap)
        canvas.drawBitmap(baseBitmap, 0f, 0f, null)

        // Center badge size: 22% of QR width
        val logoSize = (width * 0.22f).toInt()
        val logoLeft = (width - logoSize) / 2f
        val logoTop = (height - logoSize) / 2f
        val padding = 8f
        val badgeRect = RectF(
            logoLeft - padding,
            logoTop - padding,
            logoLeft + logoSize + padding,
            logoTop + logoSize + padding
        )

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeBgColor
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }

        canvas.drawRoundRect(badgeRect, 20f, 20f, bgPaint)
        canvas.drawRoundRect(badgeRect, 20f, 20f, borderPaint)

        // Crop center-square so the image NEVER distorts or loses its natural aspect ratio
        val minDim = minOf(logoBitmap.width, logoBitmap.height)
        val xOffset = (logoBitmap.width - minDim) / 2
        val yOffset = (logoBitmap.height - minDim) / 2
        val squareLogo = Bitmap.createBitmap(logoBitmap, xOffset, yOffset, minDim, minDim)

        val scaledLogo = Bitmap.createScaledBitmap(squareLogo, logoSize, logoSize, true)
        val cornerRadius = logoSize * 0.18f
        val roundedLogo = getRoundedCornerBitmap(scaledLogo, cornerRadius)
        canvas.drawBitmap(roundedLogo, logoLeft, logoTop, null)

        return outputBitmap
    }

    private fun getRoundedCornerBitmap(bitmap: Bitmap, cornerRadius: Float): Bitmap {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, bitmap.width, bitmap.height)
        val rectF = RectF(rect)

        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(bitmap, rect, rect, paint)
        return output
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        title: String = "Fizzo_QR_${System.currentTimeMillis()}",
        showToast: Boolean = true
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "Fizzo_QR_${timeStamp}.png"

        try {
            val resolver = context.contentResolver
            val imageUri: Uri?

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/FizzoScanner")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                imageUri = resolver.insert(collection, contentValues)

                if (imageUri != null) {
                    resolver.openOutputStream(imageUri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(imageUri, contentValues, null, null)
                    try {
                        context.sendBroadcast(Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, imageUri))
                    } catch (_: Exception) {}
                }
            } else {
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val appDir = File(picturesDir, "FizzoScanner").apply { if (!exists()) mkdirs() }
                val imageFile = File(appDir, fileName)
                FileOutputStream(imageFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }

                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DATA, imageFile.absolutePath)
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                }
                imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                try {
                    android.media.MediaScannerConnection.scanFile(context, arrayOf(imageFile.absolutePath), arrayOf("image/png"), null)
                } catch (_: Exception) {}
            }

            if (imageUri != null) {
                if (showToast) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Saved high-quality QR code to Gallery", Toast.LENGTH_SHORT).show()
                    }
                }
                Result.success(imageUri)
            } else {
                Result.failure(Exception("Failed to create MediaStore entry"))
            }
        } catch (e: Exception) {
            if (showToast) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Failed to save image: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
            Result.failure(e)
        }
    }

    suspend fun shareQrBitmap(
        context: Context,
        bitmap: Bitmap,
        title: String = "Share QR Code"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cachePath = File(context.cacheDir, "images").apply { if (!exists()) mkdirs() }
            val file = File(cachePath, "shared_qr_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, file)

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(intent, title).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Could not share QR code: ${e.message}", Toast.LENGTH_SHORT).show()
            }
            Result.failure(e)
        }
    }

    fun getFileInfoFromUri(context: Context, uri: Uri): SelectedFileInfo? {
        return try {
            val contentResolver = context.contentResolver
            var name = "Selected_File"
            var size = 0L
            val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"

            val cursor: Cursor? = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        name = it.getString(nameIndex) ?: name
                    }
                    val sizeIndex = it.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex != -1) {
                        size = it.getLong(sizeIndex)
                    }
                }
            }

            val formattedSize = formatFileSize(size)
            val savedFile = UploadedFileManager.saveFileFromUri(context, uri, name)
            SelectedFileInfo(
                uri = uri,
                name = name,
                sizeBytes = size,
                mimeType = mimeType,
                formattedSize = formattedSize,
                localFilePath = savedFile?.absolutePath
            )
        } catch (_: Exception) {
            null
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val index = digitGroups.coerceIn(0, units.size - 1)
        val value = bytes / Math.pow(1024.0, index.toDouble())
        return String.format(Locale.US, "%.1f %s", value, units[index])
    }
}
