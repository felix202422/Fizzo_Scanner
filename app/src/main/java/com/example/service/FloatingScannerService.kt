package com.example.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.text.TextUtils
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.IntentCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.model.ParsedScanDetails
import com.example.data.model.ScanItem
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.ScanRepository
import com.example.ui.FloatingCapturePermissionActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

class FloatingScannerService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var scanRepository: ScanRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var feedbackHelper: FeedbackHelper

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private var screenWidth = 1080
    private var screenHeight = 1920
    private var screenDpi = 420

    private val isCapturing = AtomicBoolean(false)
    private val grabNextFrame = AtomicBoolean(false)
    private var captureTimeoutRunnable: Runnable? = null
    private var autoDismissResultRunnable: Runnable? = null

    private var pendingCropRect: Rect? = null
    private var lastCropRectNormalized: RectF? = null

    // Overlay views & layout params
    private var orbView: FloatingOrbView? = null
    private var orbParams: WindowManager.LayoutParams? = null
    private var cropOverlayView: FrameLayout? = null
    private var dismissView: FrameLayout? = null
    private var dismissCircle: FrameLayout? = null
    private var dismissParams: WindowManager.LayoutParams? = null
    private var resultCardView: FrameLayout? = null
    private var resultParams: WindowManager.LayoutParams? = null
    private var quickMenuView: LinearLayout? = null
    private var quickMenuParams: WindowManager.LayoutParams? = null

    private var edgeSnapAnimator: ValueAnimator? = null
    private var isDismissHovered = false

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            mainHandler.post {
                releaseProjectionOnly()
                FloatingScannerManager.setProjectionActive(false)
                orbView?.setProjectionReady(false)
                updateNotification(isProjectionReady = false)
            }
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width > 0 && height > 0 && (width != screenWidth || height != screenHeight)) {
                mainHandler.post {
                    resizeCaptureSurface(width, height)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)
        scanRepository = ScanRepository(AppDatabase.getInstance(applicationContext).scanDao())
        settingsRepository = SettingsRepository(applicationContext)
        feedbackHelper = FeedbackHelper(applicationContext)

        captureThread = HandlerThread("FizzoHoverCapture").also { it.start() }
        captureHandler = Handler(captureThread!!.looper)

        createNotificationChannel()
        updateScreenMetrics()
        setupOverlayViews()
        FloatingScannerManager.setServiceRunning(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAllAndExit()
                return START_NOT_STICKY
            }
            ACTION_START_ORB -> {
                startIdleForeground()
                FloatingScannerManager.setProjectionActive(false)
                orbView?.visibility = View.VISIBLE
                orbView?.alpha = 1f
                return START_STICKY
            }
            ACTION_CAPTURE_CANCELLED -> {
                isCapturing.set(false)
                grabNextFrame.set(false)
                pendingCropRect = null
                orbView?.alpha = 1f
                orbView?.visibility = View.VISIBLE
                return START_STICKY
            }
            ACTION_SCAN_NOW -> {
                showCropSelectorOverlay()
                return START_STICKY
            }
            ACTION_START -> {
                val notification = buildNotification(isProjectionReady = true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val resultData = IntentCompat.getParcelableExtra(intent, EXTRA_RESULT_DATA, Intent::class.java)
                val scanImmediately = intent.getBooleanExtra(EXTRA_SCAN_IMMEDIATELY, true)

                if (resultCode == Activity.RESULT_OK && resultData != null) {
                    val initialized = initMediaProjection(resultCode, resultData)
                    if (initialized && scanImmediately) {
                        // Allow the system consent dialog fade-out animation to clear completely
                        mainHandler.postDelayed({ captureSingleFrame() }, 320L)
                    } else if (!initialized) {
                        onCaptureFailed()
                    }
                } else {
                    startIdleForeground()
                    orbView?.alpha = 1f
                    orbView?.visibility = View.VISIBLE
                }
            }
        }
        return START_STICKY
    }

    private fun startIdleForeground() {
        val notification = buildNotification(isProjectionReady = false)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            try {
                startForeground(NOTIFICATION_ID, notification)
            } catch (_: Exception) {
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val oldW = screenWidth
        val oldH = screenHeight
        updateScreenMetrics()
        if (screenWidth != oldW || screenHeight != oldH) {
            resizeCaptureSurface(screenWidth, screenHeight)
            clampOrbToBounds()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        cleanupAll()
    }

    private fun stopAllAndExit() {
        cleanupAll()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun cleanupAll() {
        captureTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        autoDismissResultRunnable?.let { mainHandler.removeCallbacks(it) }
        edgeSnapAnimator?.cancel()
        releaseProjectionOnly()
        removeOverlayViews()
        FloatingScannerManager.setProjectionActive(false)
        FloatingScannerManager.setServiceRunning(false)
        feedbackHelper.release()
        captureThread?.quitSafely()
        captureThread = null
        captureHandler = null
        serviceScope.cancel()
    }

    private fun updateScreenMetrics() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            screenWidth = bounds.width().coerceAtLeast(1)
            screenHeight = bounds.height().coerceAtLeast(1)
            screenDpi = resources.configuration.densityDpi.coerceAtLeast(160)
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(dm)
            screenWidth = dm.widthPixels.coerceAtLeast(1)
            screenHeight = dm.heightPixels.coerceAtLeast(1)
            screenDpi = dm.densityDpi.coerceAtLeast(160)
        }
    }

    private fun initMediaProjection(resultCode: Int, data: Intent): Boolean {
        return try {
            releaseProjectionOnly()
            updateScreenMetrics()

            val projectionManager =
                getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = projectionManager.getMediaProjection(resultCode, data) ?: return false
            mediaProjection = projection
            projection.registerCallback(projectionCallback, captureHandler)

            val reader = createImageReader(screenWidth, screenHeight)
            imageReader = reader

            virtualDisplay = projection.createVirtualDisplay(
                "FizzoHoverCapture",
                screenWidth,
                screenHeight,
                screenDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                captureHandler
            )

            FloatingScannerManager.setProjectionActive(true)
            orbView?.setProjectionReady(true)
            updateNotification(isProjectionReady = true)
            true
        } catch (_: Exception) {
            FloatingScannerManager.setProjectionActive(false)
            orbView?.setProjectionReady(false)
            false
        }
    }

    @SuppressLint("WrongConstant")
    private fun createImageReader(width: Int, height: Int): ImageReader {
        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader.setOnImageAvailableListener({ imgReader ->
            val image = try {
                imgReader.acquireLatestImage()
            } catch (_: Exception) {
                null
            } ?: return@setOnImageAvailableListener

            try {
                if (grabNextFrame.compareAndSet(true, false)) {
                    val plane = image.planes.firstOrNull()
                    if (plane != null) {
                        val buffer = plane.buffer
                        val pixelStride = plane.pixelStride
                        val rowStride = plane.rowStride
                        val rowPadding = rowStride - pixelStride * width
                        val paddedWidth = width + if (pixelStride > 0) rowPadding / pixelStride else 0
                        val fullBitmap = Bitmap.createBitmap(
                            paddedWidth.coerceAtLeast(width),
                            height,
                            Bitmap.Config.ARGB_8888
                        )
                        fullBitmap.copyPixelsFromBuffer(buffer)
                        val finalBitmap = if (paddedWidth != width) {
                            val cropped = Bitmap.createBitmap(fullBitmap, 0, 0, width, height)
                            fullBitmap.recycle()
                            cropped
                        } else {
                            fullBitmap
                        }
                        mainHandler.post { onBitmapCaptured(finalBitmap) }
                    } else {
                        mainHandler.post { onCaptureFailed() }
                    }
                }
            } catch (_: Exception) {
                if (isCapturing.get()) {
                    mainHandler.post { onCaptureFailed() }
                }
            } finally {
                try {
                    image.close()
                } catch (_: Exception) {
                    // Ignored
                }
            }
        }, captureHandler)
        return reader
    }

    private fun resizeCaptureSurface(newWidth: Int, newHeight: Int) {
        val vd = virtualDisplay ?: return
        if (mediaProjection == null) return
        try {
            screenWidth = newWidth.coerceAtLeast(1)
            screenHeight = newHeight.coerceAtLeast(1)
            val oldReader = imageReader
            val newReader = createImageReader(screenWidth, screenHeight)
            imageReader = newReader
            vd.resize(screenWidth, screenHeight, screenDpi)
            vd.setSurface(newReader.surface)
            oldReader?.close()
        } catch (_: Exception) {
            // Ignored
        }
    }

    private fun releaseProjectionOnly() {
        grabNextFrame.set(false)
        isCapturing.set(false)
        try {
            virtualDisplay?.release()
        } catch (_: Exception) {
        }
        virtualDisplay = null
        try {
            imageReader?.close()
        } catch (_: Exception) {
        }
        imageReader = null
        try {
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        } catch (_: Exception) {
        }
        mediaProjection = null
    }

    private fun launchSingleShotSnapshot(cropRect: Rect?) {
        hideQuickMenu()
        removeCropOverlay()
        if (isCapturing.get()) return

        pendingCropRect = cropRect
        isCapturing.set(true)
        autoDismissResultRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissResultCard()

        // Hide the orb before asking for snapshot or grabbing frame
        orbView?.visibility = View.INVISIBLE

        if (mediaProjection == null || virtualDisplay == null || imageReader == null) {
            val intent = Intent(this, FloatingCapturePermissionActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            startActivity(intent)
        } else {
            captureSingleFrame()
        }
    }

    private fun captureSingleFrame() {
        if (mediaProjection == null || virtualDisplay == null || imageReader == null) {
            onCaptureFailed()
            return
        }

        isCapturing.set(true)
        orbView?.visibility = View.INVISIBLE

        mainHandler.postDelayed({
            if (!isCapturing.get()) return@postDelayed
            grabNextFrame.set(true)
            orbView?.alpha = 0f
            orbView?.visibility = View.VISIBLE

            val timeout = Runnable {
                if (grabNextFrame.compareAndSet(true, false)) {
                    onCaptureFailed()
                }
            }
            captureTimeoutRunnable = timeout
            mainHandler.postDelayed(timeout, 750L)
        }, 120L)
    }

    private fun onBitmapCaptured(fullBitmap: Bitmap) {
        captureTimeoutRunnable?.let { mainHandler.removeCallbacks(it) }

        // Stop MediaProjection immediately after taking the single frame so zero background recording stays active!
        releaseProjectionOnly()
        isCapturing.set(true)
        FloatingScannerManager.setProjectionActive(false)
        orbView?.setProjectionReady(true)
        startIdleForeground()

        orbView?.alpha = 1f
        orbView?.visibility = View.VISIBLE
        orbView?.setScanning(true)
        showScanningCard()

        val targetCrop = pendingCropRect
        pendingCropRect = null

        val workingBitmap: Bitmap
        if (targetCrop != null && targetCrop.width() > 20 && targetCrop.height() > 20) {
            val scaleX = fullBitmap.width.toFloat() / screenWidth.coerceAtLeast(1).toFloat()
            val scaleY = fullBitmap.height.toFloat() / screenHeight.coerceAtLeast(1).toFloat()
            val cropLeft = (targetCrop.left * scaleX).toInt().coerceIn(0, (fullBitmap.width - 2).coerceAtLeast(0))
            val cropTop = (targetCrop.top * scaleY).toInt().coerceIn(0, (fullBitmap.height - 2).coerceAtLeast(0))
            val cropW = (targetCrop.width() * scaleX).toInt().coerceIn(1, (fullBitmap.width - cropLeft).coerceAtLeast(1))
            val cropH = (targetCrop.height() * scaleY).toInt().coerceIn(1, (fullBitmap.height - cropTop).coerceAtLeast(1))
            workingBitmap = Bitmap.createBitmap(fullBitmap, cropLeft, cropTop, cropW, cropH)
            fullBitmap.recycle()
        } else {
            // Fallback to centered box if crop bounds unavailable
            val boxW = (fullBitmap.width * 0.62f).toInt().coerceAtLeast(1)
            val boxH = (fullBitmap.height * 0.45f).toInt().coerceAtLeast(1)
            val startX = ((fullBitmap.width - boxW) / 2).coerceAtLeast(0)
            val startY = ((fullBitmap.height - boxH) / 2).coerceAtLeast(0)
            workingBitmap = Bitmap.createBitmap(fullBitmap, startX, startY, boxW, boxH)
            fullBitmap.recycle()
        }

        serviceScope.launch {
            val scanResult = GalleryScanHelper.scanCroppedBitmap(workingBitmap)
            workingBitmap.recycle()
            orbView?.setScanning(false)
            isCapturing.set(false)

            scanResult.onSuccess { barcodes ->
                if (barcodes.isEmpty()) {
                    showNotFoundCard()
                } else {
                    val currentSettings = settingsRepository.settings.value
                    if (currentSettings.scanSoundEnabled) feedbackHelper.playBeep()
                    if (currentSettings.vibrationEnabled) feedbackHelper.vibrate()

                    val parsedList = withContext(Dispatchers.IO) {
                        barcodes.map { barcode ->
                            val details = ResultParser.parseBarcode(barcode)
                            val scanItem = ResultParser.toScanItem(details)
                            val savedItem = if (currentSettings.saveHistory) {
                                val id = scanRepository.insert(scanItem)
                                if (id > 0) scanItem.copy(id = id) else scanItem
                            } else {
                                scanItem
                            }
                            Pair(details, savedItem)
                        }
                    }
                    showDetectedResultsCard(parsedList, currentSettings.saveHistory)
                }
            }.onFailure {
                showNotFoundCard()
            }
        }
    }

    private fun onCaptureFailed() {
        releaseProjectionOnly()
        FloatingScannerManager.setProjectionActive(false)
        startIdleForeground()
        pendingCropRect = null
        orbView?.alpha = 1f
        orbView?.visibility = View.VISIBLE
        orbView?.setScanning(false)
        isCapturing.set(false)
        showNotFoundCard(customMessage = "Could not capture the selected area. Make sure you allow the snapshot prompt.")
    }

    // =====================================================
    // OVERLAY WINDOWS & FLOATING ORB SETUP
    // =====================================================

    @SuppressLint("ClickableViewAccessibility")
    private fun setupOverlayViews() {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val orbContainerSize = dp(82)
        val initialX = screenWidth - orbContainerSize - dp(8)
        val initialY = (screenHeight * 0.34f).toInt()

        val orb = FloatingOrbView(this)
        val params = WindowManager.LayoutParams(
            orbContainerSize,
            orbContainerSize,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialX
            y = initialY
        }

        var downX = 0
        var downY = 0
        var touchStartX = 0f
        var touchStartY = 0f
        var isDragging = false
        var longPressTriggered = false
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop

        val longPressRunnable = Runnable {
            if (!isDragging) {
                longPressTriggered = true
                orb.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                showQuickMenu()
            }
        }

        orb.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    edgeSnapAnimator?.cancel()
                    downX = params.x
                    downY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    isDragging = false
                    longPressTriggered = false
                    mainHandler.postDelayed(longPressRunnable, 480L)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchStartX
                    val dy = event.rawY - touchStartY
                    if (!isDragging && hypot(dx.toDouble(), dy.toDouble()) > touchSlop) {
                        isDragging = true
                        mainHandler.removeCallbacks(longPressRunnable)
                        hideQuickMenu()
                        showDismissTarget()
                    }
                    if (isDragging) {
                        val maxX = screenWidth - orbContainerSize
                        val maxY = screenHeight - orbContainerSize
                        params.x = (downX + dx.toInt()).coerceIn(-dp(10), maxX + dp(10))
                        params.y = (downY + dy.toInt()).coerceIn(dp(24), maxY - dp(16))
                        try {
                            windowManager.updateViewLayout(orb, params)
                        } catch (_: Exception) {
                        }
                        checkDismissHover(params.x + orbContainerSize / 2, params.y + orbContainerSize / 2)
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    mainHandler.removeCallbacks(longPressRunnable)
                    if (isDragging) {
                        val hoveringDismiss = isDismissHovered
                        hideDismissTarget()
                        if (hoveringDismiss) {
                            Toast.makeText(this, "Hover Scanner turned off", Toast.LENGTH_SHORT).show()
                            stopAllAndExit()
                        } else {
                            snapOrbToNearestEdge()
                        }
                    } else if (!longPressTriggered) {
                        orb.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        showCropSelectorOverlay()
                    }
                    true
                }

                else -> false
            }
        }

        orbView = orb
        orbParams = params
        try {
            windowManager.addView(orb, params)
        } catch (_: Exception) {
        }
    }

    private fun clampOrbToBounds() {
        val orb = orbView ?: return
        val params = orbParams ?: return
        val orbSize = dp(82)
        val targetX = if (params.x + orbSize / 2 < screenWidth / 2) dp(4) else screenWidth - orbSize - dp(4)
        params.x = targetX
        params.y = params.y.coerceIn(dp(32), (screenHeight - orbSize - dp(24)).coerceAtLeast(dp(32)))
        try {
            windowManager.updateViewLayout(orb, params)
        } catch (_: Exception) {
        }
    }

    private fun snapOrbToNearestEdge() {
        val orb = orbView ?: return
        val params = orbParams ?: return
        val orbSize = dp(82)
        val centerX = params.x + orbSize / 2
        val targetX = if (centerX < screenWidth / 2) {
            dp(4)
        } else {
            screenWidth - orbSize - dp(4)
        }
        val startX = params.x
        edgeSnapAnimator?.cancel()
        edgeSnapAnimator = ValueAnimator.ofInt(startX, targetX).apply {
            duration = 220L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                params.x = anim.animatedValue as Int
                try {
                    windowManager.updateViewLayout(orb, params)
                } catch (_: Exception) {
                }
            }
            start()
        }
    }

    private fun showDismissTarget() {
        if (dismissView != null) {
            dismissView?.visibility = View.VISIBLE
            return
        }
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val container = FrameLayout(this)
        val circle = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#CC0F172A"))
                setStroke(dp(2), Color.parseColor("#66FFFFFF"))
            }
            elevation = dp(8).toFloat()
        }
        val xIcon = TextView(this).apply {
            text = "✕"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        circle.addView(xIcon, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val circleSize = dp(58)
        container.addView(circle, FrameLayout.LayoutParams(circleSize, circleSize, Gravity.CENTER))

        val dParams = WindowManager.LayoutParams(
            dp(80),
            dp(80),
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(40)
        }

        dismissCircle = circle
        dismissView = container
        dismissParams = dParams
        isDismissHovered = false
        try {
            windowManager.addView(container, dParams)
        } catch (_: Exception) {
        }
    }

    private fun checkDismissHover(orbCenterX: Int, orbCenterY: Int) {
        val targetCenterX = screenWidth / 2
        val targetCenterY = screenHeight - dp(80)
        val distance = hypot((orbCenterX - targetCenterX).toDouble(), (orbCenterY - targetCenterY).toDouble())
        val hovered = distance < dp(68)
        if (hovered != isDismissHovered) {
            isDismissHovered = hovered
            dismissCircle?.let { circle ->
                if (hovered) {
                    circle.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    circle.animate().scaleX(1.2f).scaleY(1.2f).setDuration(130L).start()
                    circle.background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor("#EF4444"))
                        setStroke(dp(2), Color.WHITE)
                    }
                } else {
                    circle.animate().scaleX(1f).scaleY(1f).setDuration(130L).start()
                    circle.background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor("#CC0F172A"))
                        setStroke(dp(2), Color.parseColor("#66FFFFFF"))
                    }
                }
            }
        }
    }

    private fun hideDismissTarget() {
        isDismissHovered = false
        dismissView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        dismissView = null
        dismissCircle = null
        dismissParams = null
    }

    private fun showQuickMenu() {
        if (quickMenuView != null) {
            hideQuickMenu()
            return
        }
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F50F172A"))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.parseColor("#334155"))
            }
            setPadding(dp(12), dp(10), dp(12), dp(10))
            elevation = dp(14).toFloat()
        }

        fun makeAction(label: String, textColor: Int = Color.WHITE, onClick: () -> Unit): TextView {
            return TextView(this).apply {
                text = label
                setTextColor(textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setPadding(dp(14), dp(10), dp(14), dp(10))
                setOnClickListener {
                    hideQuickMenu()
                    onClick()
                }
            }
        }

        menu.addView(makeAction("Select QR", Color.parseColor("#60A5FA")) { showCropSelectorOverlay() })
        menu.addView(makeDivider())
        menu.addView(makeAction("Open Fizzo Scanner") {
            val openApp = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(openApp)
        })
        menu.addView(makeDivider())
        menu.addView(makeAction("Turn Off Hover", Color.parseColor("#F87171")) { stopAllAndExit() })

        val orbX = orbParams?.x ?: 0
        val orbY = orbParams?.y ?: dp(180)
        val isLeft = orbX < screenWidth / 2

        val mParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = if (isLeft) orbX + dp(86) else (orbX - dp(196)).coerceAtLeast(dp(12))
            y = orbY.coerceIn(dp(48), (screenHeight - dp(180)).coerceAtLeast(dp(48)))
        }

        quickMenuView = menu
        quickMenuParams = mParams
        try {
            windowManager.addView(menu, mParams)
        } catch (_: Exception) {
        }
    }

    private fun hideQuickMenu() {
        quickMenuView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        quickMenuView = null
        quickMenuParams = null
    }

    // =====================================================
    // FLOATING RESULT & STATUS CARDS
    // =====================================================

    private fun showScanningCard() {
        val card = createFloatingCardContainer()
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }
        val progress = ProgressBar(this).apply {
            isIndeterminate = true
        }
        row.addView(progress, LinearLayout.LayoutParams(dp(22), dp(22)))

        val label = TextView(this).apply {
            text = "Decoding QR photo..."
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(dp(12), 0, 0, 0)
        }
        row.addView(label)
        card.addView(row)
        displayResultCard(card)
    }

    private fun showNotFoundCard(customMessage: String? = null) {
        val card = createFloatingCardContainer()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "No QR Code Detected"
            setTextColor(Color.parseColor("#FBBF24"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        header.addView(title)
        header.addView(createCloseButton { dismissResultCard() })
        content.addView(header)

        val msg = TextView(this).apply {
            text = customMessage ?: "Move the box onto the QR code and try again."
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(6), 0, dp(12))
        }
        content.addView(msg)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        btnRow.addView(createActionButton("Try Again", filled = true) {
            dismissResultCard()
            showCropSelectorOverlay()
        })
        content.addView(btnRow)

        card.addView(content)
        displayResultCard(card)

        val dismissTask = Runnable { dismissResultCard() }
        autoDismissResultRunnable = dismissTask
        mainHandler.postDelayed(dismissTask, 4500L)
    }

    private fun showDetectedResultsCard(
        results: List<Pair<ParsedScanDetails, ScanItem>>,
        savedToHistory: Boolean
    ) {
        var selectedIndex = 0
        val card = createFloatingCardContainer()

        fun renderSelected() {
            card.removeAllViews()
            val (details, scanItem) = results[selectedIndex]

            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(16), dp(18), dp(16))
            }

            // Top Header: Fizzo badge + ScanType pill + Close X
            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val badgeText = when (scanItem.scanType) {
                com.example.data.model.ScanType.FILE -> "DOCUMENT"
                com.example.data.model.ScanType.WHATSAPP -> "WHATSAPP"
                else -> scanItem.scanType.name.replace("_", " ")
            }
            val typeBadge = TextView(this).apply {
                text = badgeText
                setTextColor(Color.parseColor("#60A5FA"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#261E88E5"))
                    cornerRadius = dp(8).toFloat()
                    setStroke(dp(1), Color.parseColor("#551E88E5"))
                }
                setPadding(dp(8), dp(3), dp(8), dp(3))
            }
            header.addView(typeBadge)

            if (savedToHistory) {
                val savedBadge = TextView(this).apply {
                    text = "Saved"
                    setTextColor(Color.parseColor("#34D399"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    typeface = Typeface.DEFAULT_BOLD
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#1F10B981"))
                        cornerRadius = dp(8).toFloat()
                    }
                    setPadding(dp(8), dp(3), dp(8), dp(3))
                }
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = dp(8) }
                header.addView(savedBadge, lp)
            }

            header.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            header.addView(createCloseButton { dismissResultCard() })
            content.addView(header)

            // Multi-QR selector chips if multiple codes found on screen
            if (results.size > 1) {
                val scroller = HorizontalScrollView(this).apply {
                    isHorizontalScrollBarEnabled = false
                    setPadding(0, dp(10), 0, 0)
                }
                val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                results.forEachIndexed { idx, _ ->
                    val isSel = idx == selectedIndex
                    val chip = TextView(this).apply {
                        text = "QR ${idx + 1}"
                        setTextColor(if (isSel) Color.WHITE else Color.parseColor("#94A3B8"))
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        typeface = Typeface.DEFAULT_BOLD
                        background = GradientDrawable().apply {
                            setColor(if (isSel) Color.parseColor("#1E88E5") else Color.parseColor("#1E293B"))
                            cornerRadius = dp(10).toFloat()
                        }
                        setPadding(dp(12), dp(5), dp(12), dp(5))
                        setOnClickListener {
                            selectedIndex = idx
                            renderSelected()
                        }
                    }
                    val clp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = dp(8) }
                    chipRow.addView(chip, clp)
                }
                scroller.addView(chipRow)
                content.addView(scroller)
            }

            // Title
            val titleText = TextView(this).apply {
                text = scanItem.title.ifBlank { badgeText }
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                typeface = Typeface.DEFAULT_BOLD
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(10), 0, dp(4))
            }
            content.addView(titleText)

            // Readable Content Preview
            val readable = AppActionsHelper.formatReadableContent(details)
            val previewText = TextView(this).apply {
                text = readable
                setTextColor(Color.parseColor("#CBD5E1"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                maxLines = 4
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, 0, 0, dp(14))
            }
            content.addView(previewText)

            // Action Buttons Row
            val actionsRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val primaryLabel = when (details) {
                is ParsedScanDetails.Website -> "Open Link"
                is ParsedScanDetails.WhatsApp -> "WhatsApp"
                is ParsedScanDetails.Location -> "Open Maps"
                is ParsedScanDetails.Phone -> "Call"
                is ParsedScanDetails.Email -> "Email"
                is ParsedScanDetails.MediaFile -> when (details.mediaType) {
                    ParsedScanDetails.MediaType.DOCUMENT -> "Open Doc"
                    ParsedScanDetails.MediaType.IMAGE -> "Open Image"
                    ParsedScanDetails.MediaType.VIDEO -> "Play Video"
                    ParsedScanDetails.MediaType.AUDIO -> "Play Audio"
                }
                else -> "View Full"
            }

            val primaryBtn = createActionButton(primaryLabel, filled = true) {
                dismissResultCard()
                when (details) {
                    is ParsedScanDetails.Website -> AppActionsHelper.openUrl(this, details.url)
                    is ParsedScanDetails.WhatsApp -> AppActionsHelper.openWhatsApp(this, details.phoneNumber, details.message)
                    is ParsedScanDetails.Location -> AppActionsHelper.openMap(this, details.latitude, details.longitude, details.label)
                    is ParsedScanDetails.Phone -> AppActionsHelper.dialPhone(this, details.phoneNumber)
                    is ParsedScanDetails.Email -> AppActionsHelper.sendEmail(this, details.address, details.subject, details.body)
                    is ParsedScanDetails.MediaFile -> {
                        if (details.mediaType == ParsedScanDetails.MediaType.DOCUMENT) {
                            AppActionsHelper.openDocumentFile(this, details.uriOrUrl, details.mimeType, details.localFilePath)
                        } else if (details.mediaType == ParsedScanDetails.MediaType.IMAGE) {
                            AppActionsHelper.openImage(this, details.uriOrUrl, details.localFilePath)
                        } else if (details.isUrl) {
                            AppActionsHelper.openUrl(this, details.uriOrUrl)
                        } else {
                            openInFizzoApp(scanItem)
                        }
                    }
                    else -> openInFizzoApp(scanItem)
                }
            }
            actionsRow.addView(primaryBtn, LinearLayout.LayoutParams(0, dp(40), 1.15f))

            val spacer1 = View(this)
            actionsRow.addView(spacer1, LinearLayout.LayoutParams(dp(8), 1))

            val copyBtn = createActionButton("Copy", filled = false) {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val copyValue = if (details is ParsedScanDetails.Website) details.url else readable
                cm.setPrimaryClip(ClipData.newPlainText("Fizzo QR", copyValue))
                Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show()
            }
            actionsRow.addView(copyBtn, LinearLayout.LayoutParams(0, dp(40), 0.8f))

            val spacer2 = View(this)
            actionsRow.addView(spacer2, LinearLayout.LayoutParams(dp(8), 1))

            val detailsBtn = createActionButton("In App", filled = false) {
                dismissResultCard()
                openInFizzoApp(scanItem)
            }
            actionsRow.addView(detailsBtn, LinearLayout.LayoutParams(0, dp(40), 0.85f))

            content.addView(actionsRow)
            card.addView(content)
        }

        renderSelected()
        displayResultCard(card)
    }

    private fun openInFizzoApp(scanItem: ScanItem) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_OPEN_SCAN_ID, scanItem.id)
            putExtra(EXTRA_OPEN_SCAN_RAW, scanItem.rawValue)
            putExtra(EXTRA_OPEN_SCAN_FORMAT, scanItem.format)
        }
        startActivity(intent)
    }

    private fun createFloatingCardContainer(): FrameLayout {
        return FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F50F172A"))
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.parseColor("#334155"))
            }
            elevation = dp(18).toFloat()
        }
    }

    private fun createCloseButton(onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1E293B"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30))
            setOnClickListener { onClick() }
        }
    }

    private fun createActionButton(textLabel: String, filled: Boolean, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = textLabel
            setTextColor(if (filled) Color.WHITE else Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            background = GradientDrawable().apply {
                if (filled) {
                    setColor(Color.parseColor("#1E88E5"))
                } else {
                    setColor(Color.parseColor("#1E293B"))
                    setStroke(dp(1), Color.parseColor("#475569"))
                }
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setOnClickListener { onClick() }
        }
    }

    private fun makeDivider(): View {
        return View(this).apply {
            setBackgroundColor(Color.parseColor("#1E293B"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
        }
    }

    private fun displayResultCard(card: FrameLayout) {
        dismissResultCard()
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val maxCardWidth = min(screenWidth - dp(28), dp(420))
        val rParams = WindowManager.LayoutParams(
            maxCardWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(32)
        }

        resultCardView = card
        resultParams = rParams
        card.alpha = 0f
        card.translationY = dp(24).toFloat()
        try {
            windowManager.addView(card, rParams)
            card.animate().alpha(1f).translationY(0f).setDuration(220L).start()
        } catch (_: Exception) {
        }
    }

    private fun dismissResultCard() {
        autoDismissResultRunnable?.let { mainHandler.removeCallbacks(it) }
        resultCardView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        resultCardView = null
        resultParams = null
    }

    private fun removeOverlayViews() {
        hideQuickMenu()
        removeCropOverlay()
        hideDismissTarget()
        dismissResultCard()
        orbView?.let {
            it.stopAnimations()
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        orbView = null
        orbParams = null
    }

    // =====================================================
    // INTERACTIVE CROP REGION SELECTOR OVERLAY
    // =====================================================

    private fun showCropSelectorOverlay() {
        if (cropOverlayView != null || isCapturing.get()) return
        hideQuickMenu()
        dismissResultCard()
        updateScreenMetrics()

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val root = FrameLayout(this)
        val canvasView = CropRegionCanvasView(this, lastCropRectNormalized)
        root.addView(
            canvasView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Top Instruction Pill
        val topHint = TextView(this).apply {
            text = "Drag box over QR code"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EB0F172A"))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.parseColor("#475569"))
            }
            setPadding(dp(16), dp(9), dp(16), dp(9))
            elevation = dp(8).toFloat()
        }
        val topHintParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply {
            topMargin = dp(48)
        }
        root.addView(topHint, topHintParams)

        // Bottom Controls Bar (Cancel / Scan)
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F50F172A"))
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.parseColor("#334155"))
            }
            setPadding(dp(10), dp(8), dp(10), dp(8))
            elevation = dp(16).toFloat()
        }

        val cancelBtn = createActionButton("Cancel", filled = false) {
            removeCropOverlay()
            orbView?.visibility = View.VISIBLE
        }
        bottomBar.addView(cancelBtn, LinearLayout.LayoutParams(dp(104), dp(48)).apply {
            marginEnd = dp(10)
        })

        val snapBtn = createActionButton("Scan", filled = true) {
            lastCropRectNormalized = canvasView.getNormalizedRect()
            val screenRect = canvasView.getCropRectOnScreen(screenWidth, screenHeight)
            launchSingleShotSnapshot(screenRect)
        }
        bottomBar.addView(snapBtn, LinearLayout.LayoutParams(dp(116), dp(48)))

        val bottomBarParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply {
            bottomMargin = dp(34)
        }
        root.addView(bottomBar, bottomBarParams)

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        orbView?.visibility = View.INVISIBLE
        cropOverlayView = root
        try {
            windowManager.addView(root, layoutParams)
        } catch (_: Exception) {
            cropOverlayView = null
            orbView?.visibility = View.VISIBLE
        }
    }

    private fun removeCropOverlay() {
        cropOverlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        cropOverlayView = null
    }

    // =====================================================
    // FOREGROUND NOTIFICATION
    // =====================================================

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Hover QR Scanner",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the floating QR scanner orb active on screen"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(isProjectionReady: Boolean) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(isProjectionReady))
    }

    private fun buildNotification(isProjectionReady: Boolean): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, FloatingScannerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = if (isProjectionReady) {
            "Scanning..."
        } else {
            "Drag box over QR to scan"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Fizzo Hover Scanner")
            .setContentText(contentText)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, "Turn Off", stopPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    // =====================================================
    // CUSTOM ANIMATED FLOATING ORB VIEW
    // =====================================================

    private class FloatingOrbView(context: Context) : View(context) {

        private var pulseProgress = 0f
        private var isScanning = false
        private var isProjectionReady = true

        private val pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2100L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                pulseProgress = it.animatedValue as Float
                invalidate()
            }
        }

        private val pulsePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }

        private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#40000000")
            style = Paint.Style.FILL
        }

        private val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#AAFFFFFF")
            style = Paint.Style.STROKE
            strokeWidth = dpF(1.75f)
        }

        private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = dpF(2.4f)
        }

        private val iconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        private val statusDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        private val statusDotBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = dpF(1.5f)
        }

        init {
            pulseAnimator.start()
        }

        fun setScanning(scanning: Boolean) {
            isScanning = scanning
            pulseAnimator.duration = if (scanning) 750L else 2100L
            invalidate()
        }

        fun setProjectionReady(ready: Boolean) {
            isProjectionReady = ready
            invalidate()
        }

        fun stopAnimations() {
            pulseAnimator.cancel()
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            val cx = w / 2f
            val cy = h / 2f
            val radius = dpF(28f)
            orbPaint.shader = LinearGradient(
                cx - radius, cy - radius, cx + radius, cy + radius,
                intArrayOf(Color.parseColor("#2979FF"), Color.parseColor("#1565C0")),
                null,
                Shader.TileMode.CLAMP
            )
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val orbRadius = dpF(28f)
            val maxPulseRadius = min(width, height) / 2f - dpF(2f)

            // Concentric sonar pulse ring
            val ringRadius = orbRadius + (maxPulseRadius - orbRadius) * pulseProgress
            val ringAlpha = ((1f - pulseProgress) * (if (isScanning) 190f else 110f)).toInt().coerceIn(0, 255)
            pulsePaint.color = Color.argb(ringAlpha, 30, 136, 229)
            pulsePaint.strokeWidth = dpF(if (isScanning) 3f else 2f)
            canvas.drawCircle(cx, cy, ringRadius, pulsePaint)

            if (isScanning) {
                val secondProgress = (pulseProgress + 0.5f) % 1f
                val secondRadius = orbRadius + (maxPulseRadius - orbRadius) * secondProgress
                val secondAlpha = ((1f - secondProgress) * 180f).toInt().coerceIn(0, 255)
                pulsePaint.color = Color.argb(secondAlpha, 96, 165, 250)
                canvas.drawCircle(cx, cy, secondRadius, pulsePaint)
            }

            // Soft drop shadow
            canvas.drawCircle(cx, cy + dpF(2.5f), orbRadius + dpF(1f), shadowPaint)

            // Main Fizzo Blue Orb
            canvas.drawCircle(cx, cy, orbRadius, orbPaint)
            canvas.drawCircle(cx, cy, orbRadius - dpF(0.8f), borderPaint)

            // Center QR Scanner Emblem (4 corner brackets + mini QR squares)
            val boxHalf = dpF(10.5f)
            val cornerLen = dpF(4.2f)

            // Top-left bracket
            canvas.drawLine(cx - boxHalf, cy - boxHalf + cornerLen, cx - boxHalf, cy - boxHalf, iconPaint)
            canvas.drawLine(cx - boxHalf, cy - boxHalf, cx - boxHalf + cornerLen, cy - boxHalf, iconPaint)
            // Top-right bracket
            canvas.drawLine(cx + boxHalf - cornerLen, cy - boxHalf, cx + boxHalf, cy - boxHalf, iconPaint)
            canvas.drawLine(cx + boxHalf, cy - boxHalf, cx + boxHalf, cy - boxHalf + cornerLen, iconPaint)
            // Bottom-left bracket
            canvas.drawLine(cx - boxHalf, cy + boxHalf - cornerLen, cx - boxHalf, cy + boxHalf, iconPaint)
            canvas.drawLine(cx - boxHalf, cy + boxHalf, cx - boxHalf + cornerLen, cy + boxHalf, iconPaint)
            // Bottom-right bracket
            canvas.drawLine(cx + boxHalf - cornerLen, cy + boxHalf, cx + boxHalf, cy + boxHalf, iconPaint)
            canvas.drawLine(cx + boxHalf, cy + boxHalf, cx + boxHalf, cy + boxHalf - cornerLen, iconPaint)

            // Inner QR dots/squares
            val sq = dpF(3.6f)
            val gap = dpF(1.6f)
            canvas.drawRoundRect(RectF(cx - gap - sq, cy - gap - sq, cx - gap, cy - gap), dpF(0.8f), dpF(0.8f), iconFillPaint)
            canvas.drawRoundRect(RectF(cx + gap, cy - gap - sq, cx + gap + sq, cy - gap), dpF(0.8f), dpF(0.8f), iconFillPaint)
            canvas.drawRoundRect(RectF(cx - gap - sq, cy + gap, cx - gap, cy + gap + sq), dpF(0.8f), dpF(0.8f), iconFillPaint)
            canvas.drawRoundRect(RectF(cx + gap, cy + gap, cx + gap + sq, cy + gap + sq), dpF(0.8f), dpF(0.8f), iconFillPaint)

            // Live status indicator dot on top-right edge of orb
            val dotX = cx + orbRadius * 0.72f
            val dotY = cy - orbRadius * 0.72f
            val dotR = dpF(5f)
            statusDotPaint.color = if (isProjectionReady) {
                Color.parseColor("#10B981")
            } else {
                Color.parseColor("#F59E0B")
            }
            canvas.drawCircle(dotX, dotY, dotR, statusDotPaint)
            canvas.drawCircle(dotX, dotY, dotR, statusDotBorderPaint)
        }

        private fun dpF(value: Float): Float {
            return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                resources.displayMetrics
            )
        }
    }

    // =====================================================
    // INTERACTIVE CROP VIEWFINDER CANVAS
    // =====================================================

    private class CropRegionCanvasView(
        context: Context,
        private val initialNormalized: RectF?
    ) : View(context) {

        private enum class DragMode {
            NONE, MOVE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, DRAW_NEW
        }

        private val cropRect = RectF()
        private var initialized = false
        private var dragMode = DragMode.NONE
        private var lastX = 0f
        private var lastY = 0f
        private var drawOriginX = 0f
        private var drawOriginY = 0f

        private val scrimPaint = Paint().apply {
            color = Color.parseColor("#99020617")
            style = Paint.Style.FILL
        }

        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFFFFFF")
            style = Paint.Style.STROKE
            strokeWidth = dpF(1.5f)
            pathEffect = DashPathEffect(floatArrayOf(dpF(6f), dpF(4f)), 0f)
        }

        private val cornerBracketPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2979FF")
            style = Paint.Style.STROKE
            strokeWidth = dpF(4f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        private val handleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        private val handleStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2979FF")
            style = Paint.Style.STROKE
            strokeWidth = dpF(2.5f)
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (!initialized && w > 0 && h > 0) {
                initialized = true
                if (initialNormalized != null) {
                    cropRect.set(
                        (initialNormalized.left * w).coerceIn(0f, w.toFloat()),
                        (initialNormalized.top * h).coerceIn(0f, h.toFloat()),
                        (initialNormalized.right * w).coerceIn(0f, w.toFloat()),
                        (initialNormalized.bottom * h).coerceIn(0f, h.toFloat())
                    )
                } else {
                    val boxSize = (min(w, h) * 0.62f).coerceAtLeast(dpF(180f))
                    val cx = w / 2f
                    val cy = h * 0.44f
                    cropRect.set(
                        cx - boxSize / 2f,
                        cy - boxSize / 2f,
                        cx + boxSize / 2f,
                        cy + boxSize / 2f
                    )
                }
                enforceBounds(w.toFloat(), h.toFloat())
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()

            // 4 semi-transparent dark rects around cropRect so the cutout remains 100% clear
            canvas.drawRect(0f, 0f, w, cropRect.top, scrimPaint)
            canvas.drawRect(0f, cropRect.bottom, w, h, scrimPaint)
            canvas.drawRect(0f, cropRect.top, cropRect.left, cropRect.bottom, scrimPaint)
            canvas.drawRect(cropRect.right, cropRect.top, w, cropRect.bottom, scrimPaint)

            // Dashed outline
            canvas.drawRect(cropRect, borderPaint)

            // Corner L-brackets
            val len = min(dpF(24f), min(cropRect.width(), cropRect.height()) * 0.3f)
            // Top-Left
            canvas.drawLine(cropRect.left, cropRect.top + len, cropRect.left, cropRect.top, cornerBracketPaint)
            canvas.drawLine(cropRect.left, cropRect.top, cropRect.left + len, cropRect.top, cornerBracketPaint)
            // Top-Right
            canvas.drawLine(cropRect.right - len, cropRect.top, cropRect.right, cropRect.top, cornerBracketPaint)
            canvas.drawLine(cropRect.right, cropRect.top, cropRect.right, cropRect.top + len, cornerBracketPaint)
            // Bottom-Left
            canvas.drawLine(cropRect.left, cropRect.bottom - len, cropRect.left, cropRect.bottom, cornerBracketPaint)
            canvas.drawLine(cropRect.left, cropRect.bottom, cropRect.left + len, cropRect.bottom, cornerBracketPaint)
            // Bottom-Right
            canvas.drawLine(cropRect.right - len, cropRect.bottom, cropRect.right, cropRect.bottom, cornerBracketPaint)
            canvas.drawLine(cropRect.right, cropRect.bottom - len, cropRect.right, cropRect.bottom, cornerBracketPaint)

            // Corner circular handles
            val hr = dpF(7.5f)
            val corners = arrayOf(
                cropRect.left to cropRect.top,
                cropRect.right to cropRect.top,
                cropRect.left to cropRect.bottom,
                cropRect.right to cropRect.bottom
            )
            for ((cx, cy) in corners) {
                canvas.drawCircle(cx, cy, hr, handleFillPaint)
                canvas.drawCircle(cx, cy, hr, handleStrokePaint)
            }
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            val x = event.x
            val y = event.y
            val hitRadius = dpF(30f)
            val minSize = dpF(84f)

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = x
                    lastY = y
                    dragMode = when {
                        hypot((x - cropRect.left).toDouble(), (y - cropRect.top).toDouble()) <= hitRadius -> DragMode.TOP_LEFT
                        hypot((x - cropRect.right).toDouble(), (y - cropRect.top).toDouble()) <= hitRadius -> DragMode.TOP_RIGHT
                        hypot((x - cropRect.left).toDouble(), (y - cropRect.bottom).toDouble()) <= hitRadius -> DragMode.BOTTOM_LEFT
                        hypot((x - cropRect.right).toDouble(), (y - cropRect.bottom).toDouble()) <= hitRadius -> DragMode.BOTTOM_RIGHT
                        cropRect.contains(x, y) -> DragMode.MOVE
                        else -> {
                            drawOriginX = x
                            drawOriginY = y
                            DragMode.DRAW_NEW
                        }
                    }
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = x - lastX
                    val dy = y - lastY
                    val maxW = width.toFloat()
                    val maxH = height.toFloat()

                    when (dragMode) {
                        DragMode.MOVE -> {
                            val boxW = cropRect.width()
                            val boxH = cropRect.height()
                            val newLeft = (cropRect.left + dx).coerceIn(dpF(8f), (maxW - boxW - dpF(8f)).coerceAtLeast(dpF(8f)))
                            val newTop = (cropRect.top + dy).coerceIn(dpF(24f), (maxH - boxH - dpF(96f)).coerceAtLeast(dpF(24f)))
                            cropRect.set(newLeft, newTop, newLeft + boxW, newTop + boxH)
                        }
                        DragMode.TOP_LEFT -> {
                            cropRect.left = (cropRect.left + dx).coerceIn(dpF(8f), cropRect.right - minSize)
                            cropRect.top = (cropRect.top + dy).coerceIn(dpF(24f), cropRect.bottom - minSize)
                        }
                        DragMode.TOP_RIGHT -> {
                            cropRect.right = (cropRect.right + dx).coerceIn(cropRect.left + minSize, maxW - dpF(8f))
                            cropRect.top = (cropRect.top + dy).coerceIn(dpF(24f), cropRect.bottom - minSize)
                        }
                        DragMode.BOTTOM_LEFT -> {
                            cropRect.left = (cropRect.left + dx).coerceIn(dpF(8f), cropRect.right - minSize)
                            cropRect.bottom = (cropRect.bottom + dy).coerceIn(cropRect.top + minSize, maxH - dpF(96f))
                        }
                        DragMode.BOTTOM_RIGHT -> {
                            cropRect.right = (cropRect.right + dx).coerceIn(cropRect.left + minSize, maxW - dpF(8f))
                            cropRect.bottom = (cropRect.bottom + dy).coerceIn(cropRect.top + minSize, maxH - dpF(96f))
                        }
                        DragMode.DRAW_NEW -> {
                            val left = min(drawOriginX, x).coerceIn(dpF(8f), maxW - minSize)
                            val top = min(drawOriginY, y).coerceIn(dpF(24f), maxH - minSize - dpF(96f))
                            val right = maxOf(drawOriginX, x).coerceIn(left + minSize, maxW - dpF(8f))
                            val bottom = maxOf(drawOriginY, y).coerceIn(top + minSize, maxH - dpF(96f))
                            cropRect.set(left, top, right, bottom)
                        }
                        DragMode.NONE -> Unit
                    }

                    lastX = x
                    lastY = y
                    invalidate()
                    return true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    dragMode = DragMode.NONE
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        private fun enforceBounds(maxW: Float, maxH: Float) {
            val minSize = dpF(84f)
            val left = cropRect.left.coerceIn(dpF(8f), (maxW - minSize - dpF(8f)).coerceAtLeast(dpF(8f)))
            val top = cropRect.top.coerceIn(dpF(24f), (maxH - minSize - dpF(96f)).coerceAtLeast(dpF(24f)))
            val right = cropRect.right.coerceIn(left + minSize, maxW - dpF(8f))
            val bottom = cropRect.bottom.coerceIn(top + minSize, maxH - dpF(96f))
            cropRect.set(left, top, right, bottom)
        }

        fun getNormalizedRect(): RectF {
            val w = width.coerceAtLeast(1).toFloat()
            val h = height.coerceAtLeast(1).toFloat()
            return RectF(cropRect.left / w, cropRect.top / h, cropRect.right / w, cropRect.bottom / h)
        }

        fun getCropRectOnScreen(screenW: Int, screenH: Int): Rect {
            val loc = IntArray(2)
            getLocationOnScreen(loc)
            val left = (cropRect.left + loc[0]).toInt().coerceIn(0, (screenW - 2).coerceAtLeast(0))
            val top = (cropRect.top + loc[1]).toInt().coerceIn(0, (screenH - 2).coerceAtLeast(0))
            val right = (cropRect.right + loc[0]).toInt().coerceIn(left + 1, screenW.coerceAtLeast(left + 1))
            val bottom = (cropRect.bottom + loc[1]).toInt().coerceIn(top + 1, screenH.coerceAtLeast(top + 1))
            return Rect(left, top, right, bottom)
        }

        private fun dpF(value: Float): Float {
            return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                resources.displayMetrics
            )
        }
    }

    companion object {
        const val ACTION_START_ORB = "com.example.action.HOVER_SCANNER_START_ORB"
        const val ACTION_START = "com.example.action.HOVER_SCANNER_START"
        const val ACTION_CAPTURE_CANCELLED = "com.example.action.HOVER_SCANNER_CANCELLED"
        const val ACTION_STOP = "com.example.action.HOVER_SCANNER_STOP"
        const val ACTION_SCAN_NOW = "com.example.action.HOVER_SCANNER_SCAN_NOW"

        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        const val EXTRA_SCAN_IMMEDIATELY = "extra_scan_immediately"

        const val EXTRA_OPEN_SCAN_ID = "extra_open_scan_id"
        const val EXTRA_OPEN_SCAN_RAW = "extra_open_scan_raw"
        const val EXTRA_OPEN_SCAN_FORMAT = "extra_open_scan_format"

        private const val CHANNEL_ID = "fizzo_hover_scanner"
        private const val NOTIFICATION_ID = 4401
    }
}
