package com.example.ui

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.service.FloatingScannerManager

/**
 * Lightweight translucent Activity used when the floating hover orb requests
 * single-frame screen capture permission over another app.
 */
class FloatingCapturePermissionActivity : ComponentActivity() {

    private val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            FloatingScannerManager.startHoverScanner(
                context = this,
                resultCode = result.resultCode,
                data = data,
                scanImmediately = true
            )
        } else {
            FloatingScannerManager.notifyCaptureCancelled(this)
            Toast.makeText(
                this,
                "Snapshot cancelled",
                Toast.LENGTH_SHORT
            ).show()
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            captureLauncher.launch(FloatingScannerManager.createScreenCaptureIntent(this))
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Unable to start screen capture",
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }
}
