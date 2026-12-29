package com.example.service

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.atomic.AtomicBoolean

class BarcodeImageAnalyzer(
    private val onBarcodeDetected: (Barcode) -> Unit
) : ImageAnalysis.Analyzer {

    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
    )

    private val isScanningActive = AtomicBoolean(true)
    private var lastScannedRawValue: String? = null
    private var lastScannedTimestamp: Long = 0L

    fun resumeScanning() {
        isScanningActive.set(true)
        lastScannedRawValue = null
    }

    fun pauseScanning() {
        isScanningActive.set(false)
    }

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        if (!isScanningActive.get()) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val inputImage = InputImage.fromMediaImage(
                mediaImage,
                imageProxy.imageInfo.rotationDegrees
            )

            scanner.process(inputImage)
                .addOnSuccessListener { barcodes ->
                    if (!isScanningActive.get()) {
                        return@addOnSuccessListener
                    }
                    val firstBarcode = barcodes.firstOrNull { it.rawValue?.isNotBlank() == true }
                    if (firstBarcode != null) {
                        val raw = firstBarcode.rawValue ?: ""
                        val now = System.currentTimeMillis()
                        // Duplicate filter within 1.5s
                        if (raw != lastScannedRawValue || now - lastScannedTimestamp > 1500) {
                            lastScannedRawValue = raw
                            lastScannedTimestamp = now
                            isScanningActive.set(false)
                            onBarcodeDetected(firstBarcode)
                        }
                    }
                }
                .addOnFailureListener {
                    // Ignore transient frames
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }
}
