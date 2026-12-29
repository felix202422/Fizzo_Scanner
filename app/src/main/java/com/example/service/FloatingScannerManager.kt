package com.example.service

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object FloatingScannerManager {

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _isProjectionActive = MutableStateFlow(false)
    val isProjectionActive: StateFlow<Boolean> = _isProjectionActive.asStateFlow()

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun setProjectionActive(active: Boolean) {
        _isProjectionActive.value = active
    }

    fun hasOverlayPermission(context: Context): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun createOverlayPermissionIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createScreenCaptureIntent(context: Context): Intent {
        val projectionManager =
            context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        // Standard intent lets Android 14+ users choose either "A single app" or "Entire screen"
        return projectionManager.createScreenCaptureIntent()
    }

    fun startHoverOrbOnly(context: Context) {
        val serviceIntent = Intent(context, FloatingScannerService::class.java).apply {
            action = FloatingScannerService.ACTION_START_ORB
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    fun startHoverScanner(
        context: Context,
        resultCode: Int,
        data: Intent,
        scanImmediately: Boolean = true
    ) {
        val serviceIntent = Intent(context, FloatingScannerService::class.java).apply {
            action = FloatingScannerService.ACTION_START
            putExtra(FloatingScannerService.EXTRA_RESULT_CODE, resultCode)
            putExtra(FloatingScannerService.EXTRA_RESULT_DATA, data)
            putExtra(FloatingScannerService.EXTRA_SCAN_IMMEDIATELY, scanImmediately)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    fun notifyCaptureCancelled(context: Context) {
        val cancelIntent = Intent(context, FloatingScannerService::class.java).apply {
            action = FloatingScannerService.ACTION_CAPTURE_CANCELLED
        }
        try {
            context.startService(cancelIntent)
        } catch (_: Exception) {
        }
    }

    fun stopHoverScanner(context: Context) {
        val stopIntent = Intent(context, FloatingScannerService::class.java).apply {
            action = FloatingScannerService.ACTION_STOP
        }
        context.startService(stopIntent)
        _isServiceRunning.value = false
        _isProjectionActive.value = false
    }
}
