package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.LocationManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContactPage
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ripple
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.Country
import com.example.data.model.ScanType
import com.example.service.AppActionsHelper
import com.example.service.PlaceItem
import com.example.service.PlaceSuggestionHelper
import com.example.service.QrCodeGeneratorHelper
import com.example.service.ResultParser
import com.example.service.QrColorTheme
import com.example.service.QrErrorCorrection
import com.example.service.QrResolution
import com.example.service.QrThemeCategory
import com.example.service.SelectedFileInfo
import com.example.ui.components.PhoneInputWithCountryPicker
import com.example.ui.components.WhatsAppIcon
import com.example.ui.components.WhatsAppBrandGreen
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FizzoBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalExtraFizzoColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

enum class QrInputCategory(
    val title: String,
    val icon: ImageVector,
    val description: String,
    val badge: String,
    val accentColor: Color,
    val scanType: ScanType
) {
    MAP(
        title = "Location",
        icon = Icons.Outlined.LocationOn,
        description = "Google Maps place, address & location navigation",
        badge = "Maps",
        accentColor = Color(0xFFEA4335),
        scanType = ScanType.LOCATION
    ),
    WHATSAPP(
        title = "WhatsApp",
        icon = Icons.Outlined.Chat,
        description = "Direct WhatsApp chat & pre-filled message",
        badge = "Chat",
        accentColor = WhatsAppBrandGreen,
        scanType = ScanType.WHATSAPP
    ),
    LINK(
        title = "Link",
        icon = Icons.Outlined.Language,
        description = "Website URLs & online links",
        badge = "URL",
        accentColor = FizzoBlue,
        scanType = ScanType.WEBSITE
    ),
    TEXT(
        title = "Text",
        icon = Icons.Outlined.TextFields,
        description = "Plain text, notes & message",
        badge = "Text",
        accentColor = Color(0xFF7C4DFF),
        scanType = ScanType.TEXT
    ),
    FILE(
        title = "Document",
        icon = Icons.Outlined.Description,
        description = "Upload documents (PDF, DOCX, ZIP)",
        badge = "Document",
        accentColor = Color(0xFF00BFA5),
        scanType = ScanType.FILE
    ),
    IMAGE(
        title = "Image",
        icon = Icons.Outlined.Image,
        description = "Upload image link",
        badge = "Image",
        accentColor = Color(0xFFE91E63),
        scanType = ScanType.IMAGE
    );

    fun getTitle(strings: AppStrings): String = when (this) {
        MAP -> strings.qrTypeLocation
        WHATSAPP -> strings.qrTypeWhatsapp
        LINK -> strings.qrTypeLink
        TEXT -> strings.qrTypeText
        FILE -> strings.qrTypeFile
        IMAGE -> strings.qrTypeImage
    }

    fun getDescription(strings: AppStrings): String = when (this) {
        MAP -> strings.qrTypeLocationDesc
        WHATSAPP -> strings.qrTypeWhatsappDesc
        LINK -> strings.qrTypeLinkDesc
        TEXT -> strings.qrTypeTextDesc
        FILE -> strings.qrTypeFileDesc
        IMAGE -> strings.qrTypeImageDesc
    }

    fun getBadge(strings: AppStrings): String = when (this) {
        MAP -> strings.qrBadgeMaps
        WHATSAPP -> strings.qrBadgeChat
        LINK -> strings.qrBadgeUrl
        TEXT -> strings.qrBadgeText
        FILE -> strings.qrBadgeFile
        IMAGE -> strings.qrBadgeImage
    }
}

@Composable
fun QrCreatorScreen(
    onSaveToHistory: (
        rawValue: String,
        title: String,
        scanType: ScanType,
        subtitle: String,
        onResult: ((isNew: Boolean, message: String) -> Unit)?
    ) -> Unit,
    onActiveEditorChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current

    // Navigation state between Landing Page (Types catalog) and Form Filling Editor
    var activeCategory by remember { mutableStateOf<QrInputCategory?>(null) }
    var selectedCategory by remember { mutableStateOf(QrInputCategory.MAP) }

    LaunchedEffect(activeCategory) {
        onActiveEditorChange(activeCategory != null)
    }

    DisposableEffect(Unit) {
        onDispose {
            onActiveEditorChange(false)
        }
    }

    // Intercept back button when inside the form editor to return to the types landing page
    BackHandler(enabled = activeCategory != null) {
        focusManager.clearFocus()
        activeCategory = null
    }

    // Map / Location inputs
    var mapLocationInput by remember { mutableStateOf("Dar es Salaam, Tanzania") }

    // Text inputs
    var textInput by remember { mutableStateOf("Welcome to Fizzo Scanner! Scan to read.") }
    var linkUrlInput by remember { mutableStateOf("https://") }
    var linkTitleInput by remember { mutableStateOf("") }

    // File
    var selectedFileInfo by remember { mutableStateOf<SelectedFileInfo?>(null) }
    var fileShareLinkInput by remember { mutableStateOf("") }
    var fileDescriptionInput by remember { mutableStateOf("") }

    // Image
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedImageInfo by remember { mutableStateOf<SelectedFileInfo?>(null) }
    var imageLinkInput by remember { mutableStateOf("") }
    var imageCaptionInput by remember { mutableStateOf("") }

    // WhatsApp
    var whatsAppCountry by remember { mutableStateOf(Country.getDefaultCountry()) }
    var whatsAppPhone by remember { mutableStateOf("") }
    var whatsAppMessage by remember { mutableStateOf("") }

    // Customization & High Quality Settings
    var selectedPaletteFilter by remember { mutableStateOf(QrThemeCategory.ALL) }
    var selectedColorTheme by remember { mutableStateOf(QrCodeGeneratorHelper.COLOR_THEMES[0]) }
    var selectedErrorCorrection by remember { mutableStateOf(QrErrorCorrection.HIGH) }
    var selectedResolution by remember { mutableStateOf(QrResolution.HIGH_DEF) }
    var embedCenterLogo by remember { mutableStateOf(false) }

    // Rendered QR Code State
    var generatedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isGenerating by remember { mutableStateOf(false) }
    var generationError by remember { mutableStateOf<String?>(null) }
    var showFullScreenDialog by remember { mutableStateOf(false) }
    var lastSavedPayload by remember { mutableStateOf("") }
    var isCurrentlySaved by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val info = QrCodeGeneratorHelper.getFileInfoFromUri(context, uri)
            selectedFileInfo = info
            if (fileDescriptionInput.isBlank() && info != null) {
                fileDescriptionInput = info.name
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            selectedImageInfo = QrCodeGeneratorHelper.getFileInfoFromUri(context, uri)
        }
    }

    // Location Permission & GPS acquisition launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            try {
                val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val lastGps = locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    ?: locationManager?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                if (lastGps != null) {
                    coroutineScope.launch {
                        val resolvedAddress = PlaceSuggestionHelper.reverseGeocode(context, lastGps.latitude, lastGps.longitude)
                        mapLocationInput = resolvedAddress ?: String.format(Locale.US, "%.6f, %.6f", lastGps.latitude, lastGps.longitude)
                        Toast.makeText(context, "Current location loaded!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "GPS location unavailable. Please enter place name or address.", Toast.LENGTH_SHORT).show()
                }
            } catch (_: SecurityException) {
                Toast.makeText(context, "Location permission required", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Location permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    // Build the payload
    val currentPayload: String = remember(
        selectedCategory,
        mapLocationInput,
        textInput, linkUrlInput, linkTitleInput,
        selectedFileInfo, fileShareLinkInput, fileDescriptionInput,
        selectedImageUri, selectedImageInfo, imageLinkInput, imageCaptionInput,
        whatsAppCountry, whatsAppPhone, whatsAppMessage
    ) {
        when (selectedCategory) {
            QrInputCategory.MAP -> {
                val query = mapLocationInput.trim()
                if (query.isNotBlank()) {
                    "https://maps.google.com/?q=${Uri.encode(query)}"
                } else ""
            }
            QrInputCategory.TEXT -> textInput.trim()
            QrInputCategory.LINK -> {
                val url = linkUrlInput.trim()
                if (url.isNotBlank()) {
                    if (!url.startsWith("http://") && !url.startsWith("https://")) "https://$url" else url
                } else ""
            }
            QrInputCategory.FILE -> {
                val link = fileShareLinkInput.trim()
                val info = selectedFileInfo
                val notes = fileDescriptionInput.trim()
                when {
                    info != null -> {
                        val base = "Document: ${info.name}"
                        val descPart = if (notes.isNotBlank()) "\nDescription: $notes" else ""
                        val linkPart = if (link.isNotBlank()) "\nURL: $link" else ""
                        "$base$descPart$linkPart"
                    }
                    link.isNotBlank() -> {
                        val descPart = if (notes.isNotBlank()) "\nDescription: $notes" else ""
                        "Document: Link\nURL: $link$descPart"
                    }
                    notes.isNotBlank() -> "Document: Note\nDescription: $notes"
                    else -> ""
                }
            }
            QrInputCategory.IMAGE -> {
                val link = imageLinkInput.trim()
                val info = selectedImageInfo
                val notes = imageCaptionInput.trim()
                when {
                    link.isNotBlank() -> {
                        if (!link.startsWith("http://") && !link.startsWith("https://")) "https://$link" else link
                    }
                    info != null -> {
                        "image:${info.name}${if (notes.isNotBlank()) "?notes=${Uri.encode(notes)}" else ""}"
                    }
                    notes.isNotBlank() -> notes
                    else -> ""
                }
            }
            QrInputCategory.WHATSAPP -> {
                val cleanRaw = whatsAppPhone.trim()
                if (cleanRaw.isNotBlank()) {
                    val countryDigits = whatsAppCountry.dialCode.filter { it.isDigit() }
                    val userDigits = cleanRaw.filter { it.isDigit() }
                    val fullDigits = if (userDigits.startsWith(countryDigits)) {
                        userDigits
                    } else {
                        countryDigits + userDigits.trimStart('0')
                    }
                    if (fullDigits.isNotBlank()) {
                        if (whatsAppMessage.isNotBlank()) {
                            "https://wa.me/$fullDigits?text=${Uri.encode(whatsAppMessage.trim())}"
                        } else {
                            "https://wa.me/$fullDigits"
                        }
                    } else ""
                } else ""
            }
        }
    }

    LaunchedEffect(currentPayload) {
        if (currentPayload != lastSavedPayload) {
            isCurrentlySaved = false
        }
    }

    // Generation effect with automatic history save
    LaunchedEffect(
        currentPayload, selectedColorTheme, selectedErrorCorrection,
        selectedResolution, embedCenterLogo, selectedImageUri
    ) {
        if (currentPayload.isBlank()) {
            generatedBitmap = null
            generationError = null
            return@LaunchedEffect
        }

        isGenerating = true
        generationError = null

        val logoBitmap: Bitmap? = if (embedCenterLogo && selectedCategory == QrInputCategory.IMAGE && selectedImageUri != null) {
            try {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    inMutable = true
                }
                val bytes = context.contentResolver.openInputStream(selectedImageUri!!)?.use { it.readBytes() }
                if (bytes != null) {
                    val rawBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    if (rawBmp != null) {
                        try {
                            val exif = androidx.exifinterface.media.ExifInterface(java.io.ByteArrayInputStream(bytes))
                            val orientation = exif.getAttributeInt(
                                androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION,
                                androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL
                            )
                            val matrix = android.graphics.Matrix()
                            when (orientation) {
                                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                                androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                            }
                            if (!matrix.isIdentity) {
                                Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, matrix, true)
                            } else {
                                rawBmp
                            }
                        } catch (_: Exception) {
                            rawBmp
                        }
                    } else null
                } else null
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        val result = QrCodeGeneratorHelper.generateQrBitmap(
            content = currentPayload,
            size = selectedResolution.sizePx,
            errorCorrection = selectedErrorCorrection,
            foregroundColor = selectedColorTheme.foregroundColor,
            backgroundColor = selectedColorTheme.backgroundColor,
            centerLogoBitmap = logoBitmap
        )

        result.onSuccess {
            generatedBitmap = it
            isGenerating = false
        }.onFailure { err ->
            generationError = err.message ?: "Failed to generate QR code"
            isGenerating = false
        }
    }

    val handleSaveBitmap: () -> Unit = {
        if (isCurrentlySaved && currentPayload == lastSavedPayload) {
            Toast.makeText(context, strings.alreadySaved, Toast.LENGTH_SHORT).show()
        } else if (currentPayload.isBlank()) {
            Toast.makeText(context, strings.enterInfoPrompt, Toast.LENGTH_SHORT).show()
        } else {
            generatedBitmap?.let { bmp ->
                coroutineScope.launch {
                    QrCodeGeneratorHelper.saveBitmapToGallery(context, bmp, showToast = false)
                    val title = when (selectedCategory) {
                        QrInputCategory.MAP -> {
                            if (mapLocationInput.isNotBlank()) mapLocationInput.trim()
                            else "Google Maps Location"
                        }
                        QrInputCategory.TEXT -> if (textInput.length > 24) textInput.take(24) + "..." else textInput
                        QrInputCategory.LINK -> linkTitleInput.ifBlank {
                            ResultParser.extractDomain(linkUrlInput).ifBlank { "Website" }
                        }
                        QrInputCategory.FILE -> selectedFileInfo?.name ?: if (fileDescriptionInput.isNotBlank()) fileDescriptionInput.trim().take(30) else "Document"
                        QrInputCategory.IMAGE -> selectedImageInfo?.name ?: imageCaptionInput.ifBlank { "Image" }
                        QrInputCategory.WHATSAPP -> {
                            val countryDigits = whatsAppCountry.dialCode.filter { it.isDigit() }
                            val userDigits = whatsAppPhone.trim().filter { it.isDigit() }
                            val fullDigits = if (userDigits.startsWith(countryDigits)) userDigits else countryDigits + userDigits.trimStart('0')
                            if (fullDigits.isNotBlank()) "+$fullDigits" else "WhatsApp"
                        }
                    }
                    val subtitle = when (selectedCategory) {
                        QrInputCategory.MAP -> currentPayload
                        QrInputCategory.TEXT -> textInput.take(80)
                        QrInputCategory.LINK -> linkUrlInput
                        QrInputCategory.FILE -> {
                            val name = selectedFileInfo?.name
                            val notes = fileDescriptionInput.trim()
                            val link = fileShareLinkInput.trim()
                            if (notes.isNotBlank() && notes != (name ?: "Document")) notes.take(60)
                            else if (link.isNotBlank()) link.take(60)
                            else name ?: "Document File"
                        }
                        QrInputCategory.IMAGE -> selectedImageInfo?.name ?: imageLinkInput.ifBlank { "Image" }
                        QrInputCategory.WHATSAPP -> "WhatsApp"
                    }

                    onSaveToHistory(
                        currentPayload,
                        title.ifBlank { strings.createdQrCode },
                        selectedCategory.scanType,
                        subtitle
                    ) { _, _ ->
                        lastSavedPayload = currentPayload
                        isCurrentlySaved = true
                        Toast.makeText(context, "Saved to Gallery and History", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { focusManager.clearFocus() })
            }
    ) {
        if (activeCategory == null) {
            // ==========================================
            // 1. LANDING PAGE: QR TYPE SELECTION CATALOG
            // ==========================================
            QrTypesCatalogLandingPage(
                onSelectType = { category ->
                    focusManager.clearFocus()
                    selectedCategory = category
                    activeCategory = category
                }
            )
        } else {
            // ==========================================
            // 2. RESPECTIVE INFORMATION FILLING PAGE & STUDIO
            // ==========================================
            QrTypeEditorPage(
                selectedCategory = selectedCategory,
                onCategoryChange = { newCategory ->
                    focusManager.clearFocus()
                    selectedCategory = newCategory
                    activeCategory = newCategory
                },
                onBackToCatalog = {
                    focusManager.clearFocus()
                    activeCategory = null
                },
                // Map inputs
                mapLocationInput = mapLocationInput,
                onMapLocationInputChange = { mapLocationInput = it },
                onRequestCurrentLocation = {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onTestLocationInMaps = {
                    AppActionsHelper.openMap(context, 0.0, 0.0, mapLocationInput)
                },
                // Text
                textInput = textInput,
                onTextInputChange = { textInput = it },
                // Link
                linkUrlInput = linkUrlInput,
                onLinkUrlInputChange = { linkUrlInput = it },
                linkTitleInput = linkTitleInput,
                onLinkTitleInputChange = { linkTitleInput = it },
                // File
                selectedFileInfo = selectedFileInfo,
                fileShareLinkInput = fileShareLinkInput,
                onFileShareLinkChange = { fileShareLinkInput = it },
                fileDescriptionInput = fileDescriptionInput,
                onFileDescriptionChange = { fileDescriptionInput = it },
                onLaunchFilePicker = { filePickerLauncher.launch("*/*") },
                onClearFile = { selectedFileInfo = null },
                // Image
                selectedImageUri = selectedImageUri,
                selectedImageInfo = selectedImageInfo,
                imageLinkInput = imageLinkInput,
                onImageLinkChange = { imageLinkInput = it },
                imageCaptionInput = imageCaptionInput,
                onImageCaptionChange = { imageCaptionInput = it },
                onLaunchImagePicker = { imagePickerLauncher.launch("image/*") },
                onClearImage = {
                    selectedImageUri = null
                    selectedImageInfo = null
                },
                // WhatsApp
                whatsAppCountry = whatsAppCountry,
                onWhatsAppCountryChange = { whatsAppCountry = it },
                whatsAppPhone = whatsAppPhone,
                onWhatsAppPhoneChange = { whatsAppPhone = it },
                whatsAppMessage = whatsAppMessage,
                onWhatsAppMessageChange = { whatsAppMessage = it },
                // Customization
                selectedPaletteFilter = selectedPaletteFilter,
                onPaletteFilterChange = { selectedPaletteFilter = it },
                selectedColorTheme = selectedColorTheme,
                onColorThemeChange = { selectedColorTheme = it },
                selectedErrorCorrection = selectedErrorCorrection,
                onErrorCorrectionChange = { selectedErrorCorrection = it },
                selectedResolution = selectedResolution,
                onResolutionChange = { selectedResolution = it },
                embedCenterLogo = embedCenterLogo,
                onEmbedCenterLogoChange = { embedCenterLogo = it },
                // Preview & Results
                currentPayload = currentPayload,
                generatedBitmap = generatedBitmap,
                isGenerating = isGenerating,
                generationError = generationError,
                onShowFullScreen = { showFullScreenDialog = true },
                onSaveBitmap = handleSaveBitmap,
                onShareBitmap = {
                    generatedBitmap?.let { bmp ->
                        coroutineScope.launch {
                            QrCodeGeneratorHelper.shareQrBitmap(context, bmp, "Share QR - ${selectedCategory.title}")
                        }
                    }
                },
                isCurrentlySaved = isCurrentlySaved
            )
        }
    }

    // Full Screen Zoom Dialog
    if (showFullScreenDialog && generatedBitmap != null) {
        Dialog(
            onDismissRequest = { showFullScreenDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(onClick = { showFullScreenDialog = false }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = strings.cancel,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(selectedColorTheme.backgroundColor),
                        modifier = Modifier.size(320.dp)
                    ) {
                        Image(
                            bitmap = generatedBitmap!!.asImageBitmap(),
                            contentDescription = strings.preview,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = strings.readyToScan,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${selectedCategory.getTitle(strings)} • ${currentPayload.length} ${strings.charactersCount}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = handleSaveBitmap,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FizzoBlue,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isCurrentlySaved) strings.savedHd else strings.saveHd)
                        }

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    QrCodeGeneratorHelper.shareQrBitmap(context, generatedBitmap!!)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.share)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 1. Landing page presented to the user when clicking Create QR:
 * Displays all available QR generator types in an elegant catalog grid.
 */
@Composable
private fun QrTypesCatalogLandingPage(
    onSelectType: (QrInputCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // App Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extraColors.border.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(FizzoBlue, Color(0xFF0056B3))
                            )
                        )
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCode,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = strings.creatorTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = extraColors.textPrimary
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = strings.selectQrType,
                    style = MaterialTheme.typography.labelSmall,
                    color = extraColors.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
                )
            }

            items(QrInputCategory.entries.size) { index ->
                val category = QrInputCategory.entries[index]
                QrTypeCatalogTile(
                    category = category,
                    onClick = { onSelectType(category) }
                )
            }
        }
    }
}

/**
 * Single 2-per-row grid tile in the Types catalog.
 */
@Composable
private fun QrTypeCatalogTile(
    category: QrInputCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    // Default tile background uses theme cardBackground (adapts to dark and light mode). When pressed, smoothly show the category's accent color tint.
    val animatedBgColor by animateColorAsState(
        targetValue = when {
            isPressed -> category.accentColor.copy(alpha = 0.18f)
            else -> extraColors.cardBackground
        },
        animationSpec = tween(durationMillis = 120),
        label = "tile_bg_press"
    )

    val animatedBorderColor by animateColorAsState(
        targetValue = when {
            isPressed -> category.accentColor
            else -> extraColors.border
        },
        animationSpec = tween(durationMillis = 120),
        label = "tile_border_press"
    )

    val animatedIconBoxBg by animateColorAsState(
        targetValue = when {
            isPressed -> category.accentColor.copy(alpha = 0.28f)
            else -> category.accentColor.copy(alpha = 0.10f)
        },
        animationSpec = tween(durationMillis = 120),
        label = "tile_icon_box_bg"
    )

    val animatedIconBoxBorder by animateColorAsState(
        targetValue = when {
            isPressed -> category.accentColor.copy(alpha = 0.85f)
            else -> category.accentColor.copy(alpha = 0.25f)
        },
        animationSpec = tween(durationMillis = 120),
        label = "tile_icon_box_border"
    )

    val animatedBadgeBg by animateColorAsState(
        targetValue = when {
            isPressed -> category.accentColor.copy(alpha = 0.28f)
            else -> category.accentColor.copy(alpha = 0.10f)
        },
        animationSpec = tween(durationMillis = 120),
        label = "tile_badge_bg"
    )

    val animatedScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.97f
            else -> 1.0f
        },
        animationSpec = tween(durationMillis = 120),
        label = "tile_scale"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = animatedBgColor,
        border = BorderStroke(if (isPressed) 1.5.dp else 1.dp, animatedBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .height(116.dp)
            .scale(animatedScale)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = category.accentColor, bounded = true)
            ) { onClick() }
            .testTag("catalog_type_${category.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Icon container with vibrant brand styling
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(animatedIconBoxBg)
                        .border(1.dp, animatedIconBoxBorder, RoundedCornerShape(13.dp))
                ) {
                    if (category == QrInputCategory.WHATSAPP) {
                        WhatsAppIcon(size = 24.dp)
                    } else {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = category.getTitle(strings),
                            tint = category.accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Vibrant badge pill (e.g. Google Maps, Instant Chat, Web & URL)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = animatedBadgeBg
                ) {
                    Text(
                        text = category.getBadge(strings),
                        style = MaterialTheme.typography.labelSmall,
                        color = category.accentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = category.getTitle(strings),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = extraColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 2. Dedicated Editor and Information Filling page for the chosen QR type.
 */
@Composable
private fun QrTypeEditorPage(
    selectedCategory: QrInputCategory,
    onCategoryChange: (QrInputCategory) -> Unit,
    onBackToCatalog: () -> Unit,
    // Map
    mapLocationInput: String,
    onMapLocationInputChange: (String) -> Unit,
    onRequestCurrentLocation: () -> Unit,
    onTestLocationInMaps: () -> Unit,
    // Text
    textInput: String,
    onTextInputChange: (String) -> Unit,
    // Link
    linkUrlInput: String,
    onLinkUrlInputChange: (String) -> Unit,
    linkTitleInput: String,
    onLinkTitleInputChange: (String) -> Unit,
    // File
    selectedFileInfo: SelectedFileInfo?,
    fileShareLinkInput: String,
    onFileShareLinkChange: (String) -> Unit,
    fileDescriptionInput: String,
    onFileDescriptionChange: (String) -> Unit,
    onLaunchFilePicker: () -> Unit,
    onClearFile: () -> Unit,
    // Image
    selectedImageUri: Uri?,
    selectedImageInfo: SelectedFileInfo?,
    imageLinkInput: String,
    onImageLinkChange: (String) -> Unit,
    imageCaptionInput: String,
    onImageCaptionChange: (String) -> Unit,
    onLaunchImagePicker: () -> Unit,
    onClearImage: () -> Unit,
    // WhatsApp
    whatsAppCountry: Country,
    onWhatsAppCountryChange: (Country) -> Unit,
    whatsAppPhone: String,
    onWhatsAppPhoneChange: (String) -> Unit,
    whatsAppMessage: String,
    onWhatsAppMessageChange: (String) -> Unit,
    // Customization
    selectedPaletteFilter: QrThemeCategory,
    onPaletteFilterChange: (QrThemeCategory) -> Unit,
    selectedColorTheme: QrColorTheme,
    onColorThemeChange: (QrColorTheme) -> Unit,
    selectedErrorCorrection: QrErrorCorrection,
    onErrorCorrectionChange: (QrErrorCorrection) -> Unit,
    selectedResolution: QrResolution,
    onResolutionChange: (QrResolution) -> Unit,
    embedCenterLogo: Boolean,
    onEmbedCenterLogoChange: (Boolean) -> Unit,
    // Preview & Result
    currentPayload: String,
    generatedBitmap: Bitmap?,
    isGenerating: Boolean,
    generationError: String?,
    onShowFullScreen: () -> Unit,
    onSaveBitmap: () -> Unit,
    onShareBitmap: () -> Unit,
    isCurrentlySaved: Boolean
) {
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    // Live Place Suggestions State for Map Location (shown only when typing)
    var placeSuggestions by remember { mutableStateOf<List<PlaceItem>>(emptyList()) }
    var isSearchingPlaces by remember { mutableStateOf(false) }

    LaunchedEffect(mapLocationInput, selectedCategory) {
        if (selectedCategory == QrInputCategory.MAP) {
            val q = mapLocationInput.trim()
            if (q.isNotEmpty()) {
                isSearchingPlaces = true
                delay(160) // Fast debounce
                val found = PlaceSuggestionHelper.searchPlaces(context, q)
                placeSuggestions = found
                isSearchingPlaces = false
            } else {
                // Must NOT show before typing
                placeSuggestions = emptyList()
                isSearchingPlaces = false
            }
        } else {
            placeSuggestions = emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        // App Header Bar with Back button and Change Type Action
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extraColors.border.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onBackToCatalog,
                    modifier = Modifier.testTag("btn_back_to_types")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        tint = extraColors.textPrimary
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(selectedCategory.accentColor.copy(alpha = 0.15f))
                ) {
                    if (selectedCategory == QrInputCategory.WHATSAPP) {
                        WhatsAppIcon(size = 18.dp)
                    } else {
                        Icon(
                            imageVector = selectedCategory.icon,
                            contentDescription = null,
                            tint = selectedCategory.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${selectedCategory.getTitle(strings)} QR",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = extraColors.textPrimary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extraColors.cardBackground,
                    border = BorderStroke(1.dp, extraColors.border),
                    modifier = Modifier.clickable { onBackToCatalog() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = strings.allTypes,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FizzoBlue
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
        ) {
            // Category Tabs Horizontal Selector (quick switch)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QrInputCategory.entries.forEach { category ->
                        val isSelected = selectedCategory == category
                        val tabInteractionSource = remember { MutableInteractionSource() }
                        val isTabPressed by tabInteractionSource.collectIsPressedAsState()
                        val isTabHovered by tabInteractionSource.collectIsHoveredAsState()

                        val bgColor by animateColorAsState(
                            targetValue = when {
                                isSelected -> category.accentColor
                                isTabPressed -> category.accentColor.copy(alpha = 0.22f)
                                isTabHovered -> category.accentColor.copy(alpha = 0.14f)
                                else -> category.accentColor.copy(alpha = 0.07f)
                            },
                            animationSpec = tween(120),
                            label = "cat_bg"
                        )
                        val contentColor = when {
                            isSelected -> Color.White
                            else -> category.accentColor
                        }
                        val border = when {
                            isSelected -> BorderStroke(1.5.dp, category.accentColor)
                            isTabPressed -> BorderStroke(1.5.dp, category.accentColor)
                            isTabHovered -> BorderStroke(1.2.dp, category.accentColor.copy(alpha = 0.7f))
                            else -> BorderStroke(1.dp, category.accentColor.copy(alpha = 0.25f))
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            border = border,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = tabInteractionSource,
                                    indication = ripple(color = category.accentColor, bounded = true)
                                ) {
                                    focusManager.clearFocus()
                                    onCategoryChange(category)
                                }
                                .testTag("category_tab_${category.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                if (category == QrInputCategory.WHATSAPP) {
                                    WhatsAppIcon(
                                        size = 16.dp,
                                        tint = if (isSelected) Color.White else null
                                    )
                                } else {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = category.getTitle(strings),
                                        tint = contentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = category.getTitle(strings),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) Color.White else extraColors.textPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Input Form Card for the selected type
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = extraColors.cardBackground,
                    border = BorderStroke(1.dp, extraColors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedCategory == QrInputCategory.WHATSAPP) {
                                WhatsAppIcon(size = 20.dp)
                            } else {
                                Icon(
                                    imageVector = selectedCategory.icon,
                                    contentDescription = null,
                                    tint = selectedCategory.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = selectedCategory.getDescription(strings),
                                style = MaterialTheme.typography.bodyMedium,
                                color = extraColors.textSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        when (selectedCategory) {
                            // ==========================================
                            // GOOGLE MAPS / LOCATION QR GENERATOR FORM
                            // ==========================================
                            QrInputCategory.MAP -> {
                                OutlinedTextField(
                                    value = mapLocationInput,
                                    onValueChange = onMapLocationInputChange,
                                    label = { Text(strings.labelPlaceOrAddress) },
                                    placeholder = { Text(strings.placeholderLocation) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Place,
                                            contentDescription = null,
                                            tint = Color(0xFFEA4335),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (isSearchingPlaces) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = FizzoBlue
                                            )
                                        } else if (mapLocationInput.isNotEmpty()) {
                                            IconButton(onClick = { onMapLocationInputChange("") }) {
                                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FizzoBlue,
                                        unfocusedBorderColor = extraColors.border
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_map_location")
                                )

                                // ==========================================
                                // LIVE PLACE SUGGESTIONS LIST (FAST CHOOSE)
                                // Only shown once user starts typing
                                // ==========================================
                                if (placeSuggestions.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Possible Options:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = extraColors.textSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${placeSuggestions.size} found",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FizzoBlue
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        placeSuggestions.take(6).forEach { place ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = extraColors.cardBackground,
                                                border = BorderStroke(1.dp, extraColors.border),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        focusManager.clearFocus()
                                                        val fullLoc = if (place.subtitle.isNotBlank()) "${place.title}, ${place.subtitle}" else place.title
                                                        onMapLocationInputChange(fullLoc)
                                                        Toast.makeText(
                                                            context,
                                                            "Selected: ${place.title}",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(Color(0xFFEA4335).copy(alpha = 0.12f))
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Place,
                                                            contentDescription = null,
                                                            tint = Color(0xFFEA4335),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }

                                                    Spacer(modifier = Modifier.width(10.dp))

                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = place.title,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = extraColors.textPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = place.subtitle,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = extraColors.textSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }

                                                    Spacer(modifier = Modifier.width(6.dp))

                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = FizzoBlue.copy(alpha = 0.12f)
                                                    ) {
                                                        Text(
                                                            text = place.type,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = FizzoBlue,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Quick Location Actions (GPS current location & Test in Google Maps)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onRequestCurrentLocation,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, FizzoBlue.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = FizzoBlue.copy(alpha = 0.06f),
                                            contentColor = FizzoBlue
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MyLocation,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.inputLocationCurrentGps, style = MaterialTheme.typography.labelMedium)
                                    }

                                    OutlinedButton(
                                        onClick = onTestLocationInMaps,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFEA4335).copy(alpha = 0.4f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color(0xFFEA4335).copy(alpha = 0.06f),
                                            contentColor = Color(0xFFEA4335)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Place,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.testInMaps, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            QrInputCategory.TEXT -> {
                                OutlinedTextField(
                                    value = textInput,
                                    onValueChange = onTextInputChange,
                                    label = { Text(strings.labelTextMessage) },
                                    placeholder = { Text(strings.placeholderText) },
                                    minLines = 3,
                                    maxLines = 6,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FizzoBlue,
                                        unfocusedBorderColor = extraColors.border
                                    ),
                                    trailingIcon = {
                                        if (textInput.isNotEmpty()) {
                                            IconButton(onClick = { onTextInputChange("") }) {
                                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_text_field")
                                )
                            }

                            QrInputCategory.LINK -> {
                                OutlinedTextField(
                                    value = linkUrlInput,
                                    onValueChange = onLinkUrlInputChange,
                                    label = { Text(strings.labelWebsiteUrl) },
                                    placeholder = { Text(strings.placeholderLinkUrl) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Uri,
                                        imeAction = ImeAction.Next
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FizzoBlue,
                                        unfocusedBorderColor = extraColors.border
                                    ),
                                    trailingIcon = {
                                        if (linkUrlInput.isNotEmpty()) {
                                            IconButton(onClick = { onLinkUrlInputChange("") }) {
                                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_link_field")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = linkTitleInput,
                                    onValueChange = onLinkTitleInputChange,
                                    label = { Text(strings.labelLinkTitle) },
                                    placeholder = { Text(strings.placeholderLinkTitle) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FizzoBlue,
                                        unfocusedBorderColor = extraColors.border
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            QrInputCategory.FILE -> {
                                OutlinedButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onLaunchFilePicker()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, FizzoBlue.copy(alpha = 0.5f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = FizzoBlue.copy(alpha = 0.08f),
                                        contentColor = FizzoBlue
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("upload_file_button")
                                ) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedFileInfo == null) strings.btnSelectFile else strings.btnChangeFile,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (selectedFileInfo != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = extraColors.cardBackground.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, extraColors.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AttachFile,
                                                contentDescription = null,
                                                tint = FizzoBlue,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = selectedFileInfo.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = extraColors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${selectedFileInfo.formattedSize} • ${selectedFileInfo.mimeType}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = extraColors.textSecondary
                                                )
                                            }
                                            IconButton(onClick = onClearFile) {
                                                Icon(Icons.Default.Clear, contentDescription = "Remove file")
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = fileShareLinkInput,
                                    onValueChange = onFileShareLinkChange,
                                    label = { Text(strings.labelFileDownloadUrl) },
                                    placeholder = { Text(strings.placeholderFileUrl) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Uri,
                                        imeAction = ImeAction.Next
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FizzoBlue,
                                        unfocusedBorderColor = extraColors.border
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = fileDescriptionInput,
                                    onValueChange = onFileDescriptionChange,
                                    label = { Text(strings.labelFileNotes) },
                                    placeholder = { Text(strings.placeholderFileNotes) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FizzoBlue,
                                        unfocusedBorderColor = extraColors.border
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            QrInputCategory.IMAGE -> {
                                OutlinedButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onLaunchImagePicker()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, FizzoBlue.copy(alpha = 0.5f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = FizzoBlue.copy(alpha = 0.08f),
                                        contentColor = FizzoBlue
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("upload_image_button")
                                ) {
                                    Icon(Icons.Outlined.Image, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedImageUri == null) strings.btnSelectImage else strings.btnChangeImage,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (selectedImageUri != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, extraColors.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            AsyncImage(
                                                model = selectedImageUri,
                                                contentDescription = "Selected image preview",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = selectedImageInfo?.name ?: "Selected Image",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = extraColors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = selectedImageInfo?.formattedSize ?: "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = extraColors.textSecondary
                                                )
                                            }
                                            IconButton(onClick = onClearImage) {
                                                Icon(Icons.Default.Clear, contentDescription = "Remove")
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                OutlinedTextField(
                                    value = imageLinkInput,
                                    onValueChange = onImageLinkChange,
                                    label = { Text(strings.labelImageUrl) },
                                    placeholder = { Text(strings.placeholderImageUrl) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Uri,
                                        imeAction = ImeAction.Next
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FizzoBlue,
                                        unfocusedBorderColor = extraColors.border
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = imageCaptionInput,
                                    onValueChange = onImageCaptionChange,
                                    label = { Text(strings.labelImageCaption) },
                                    placeholder = { Text(strings.placeholderImageCaption) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FizzoBlue,
                                        unfocusedBorderColor = extraColors.border
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            QrInputCategory.WHATSAPP -> {
                                PhoneInputWithCountryPicker(
                                    selectedCountry = whatsAppCountry,
                                    onCountryChange = onWhatsAppCountryChange,
                                    phoneNumber = whatsAppPhone,
                                    onPhoneNumberChange = onWhatsAppPhoneChange,
                                    label = strings.labelWhatsappPhone,
                                    placeholder = strings.placeholderWhatsappPhone,
                                    testTagPrefix = "whatsapp",
                                    imeAction = ImeAction.Next,
                                    onImeAction = { focusManager.clearFocus() }
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = whatsAppMessage,
                                    onValueChange = onWhatsAppMessageChange,
                                    label = { Text(strings.labelWhatsappMessage) },
                                    placeholder = { Text(strings.placeholderWhatsappMessage) },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FizzoBlue,
                                        unfocusedBorderColor = extraColors.border
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // High Quality & Customization Panel
            item {
                Text(
                    text = strings.stylingCustomization,
                    style = MaterialTheme.typography.titleMedium,
                    color = extraColors.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = extraColors.cardBackground,
                    border = BorderStroke(1.dp, extraColors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = FizzoBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.colorPalette,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = extraColors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Active theme indicator badge
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = FizzoBlue.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, FizzoBlue.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = selectedColorTheme.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FizzoBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Curated Color Themes arranged cleanly across screen so all are immediately visible without hidden scrolling
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QrCodeGeneratorHelper.COLOR_THEMES.forEach { theme ->
                                PaletteThemeCard(
                                    theme = theme,
                                    isSelected = selectedColorTheme.id == theme.id,
                                    onClick = {
                                        focusManager.clearFocus()
                                        onColorThemeChange(theme)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = extraColors.border.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(16.dp))

                        // Resolution Section
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.HighQuality,
                                contentDescription = null,
                                tint = FizzoBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.outputResolution,
                                style = MaterialTheme.typography.titleSmall,
                                color = extraColors.textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QrResolution.entries.forEach { res ->
                                val isSel = selectedResolution == res
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) FizzoBlue else extraColors.cardBackground,
                                    border = BorderStroke(1.dp, if (isSel) FizzoBlue else extraColors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            focusManager.clearFocus()
                                            onResolutionChange(res)
                                        }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = when (res) {
                                                QrResolution.HIGH_DEF -> "HD 1024px"
                                                QrResolution.ULTRA_HD -> "4K 2048px"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) Color.White else extraColors.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = extraColors.border.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(16.dp))

                        // Error Correction Section
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = FizzoBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Error Correction Level",
                                style = MaterialTheme.typography.titleSmall,
                                color = extraColors.textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QrErrorCorrection.entries.forEach { ec ->
                                val isSel = selectedErrorCorrection == ec
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) FizzoBlue else extraColors.cardBackground,
                                    border = BorderStroke(1.dp, if (isSel) FizzoBlue else extraColors.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            focusManager.clearFocus()
                                            onErrorCorrectionChange(ec)
                                        }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = when (ec) {
                                                QrErrorCorrection.MEDIUM -> "Med (15%)"
                                                QrErrorCorrection.QUARTILE -> "Q (25%)"
                                                QrErrorCorrection.HIGH -> "High (30%)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSel) Color.White else extraColors.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedCategory == QrInputCategory.IMAGE && selectedImageUri != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = extraColors.border.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Embed Center Photo Badge",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = extraColors.textPrimary
                                    )
                                    Text(
                                        text = "Embeds selected photo thumbnail in QR center",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extraColors.textSecondary
                                    )
                                }

                                Switch(
                                    checked = embedCenterLogo,
                                    onCheckedChange = onEmbedCenterLogoChange,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = FizzoBlue
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Saved / Created QR Code Card
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Created QR Code",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = extraColors.textPrimary
                    )

                    if (isCurrentlySaved) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = FizzoBlue.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, FizzoBlue.copy(alpha = 0.3f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = FizzoBlue,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Saved in History",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FizzoBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = extraColors.cardBackground,
                    border = BorderStroke(1.dp, extraColors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        // Header info in card
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(FizzoBlue.copy(alpha = 0.12f))
                            ) {
                                Icon(
                                    imageVector = selectedCategory.icon,
                                    contentDescription = null,
                                    tint = FizzoBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedCategory.getTitle(strings),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = extraColors.textPrimary
                                )
                                Text(
                                    text = "${selectedResolution.label} • ${selectedColorTheme.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extraColors.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // QR Code Canvas Frame
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(265.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(selectedColorTheme.backgroundColor))
                                .border(1.dp, extraColors.border, RoundedCornerShape(20.dp))
                                .padding(14.dp)
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    color = FizzoBlue,
                                    modifier = Modifier.size(36.dp)
                                )
                            } else if (generatedBitmap != null) {
                                Image(
                                    bitmap = generatedBitmap.asImageBitmap(),
                                    contentDescription = "Generated QR Code",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable { onShowFullScreen() }
                                        .testTag("generated_qr_image")
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode,
                                        contentDescription = null,
                                        tint = extraColors.textSecondary.copy(alpha = 0.4f),
                                        modifier = Modifier.size(54.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = generationError ?: strings.enterInfoPrompt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extraColors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action Buttons below QR Code: Save HD (Blue) followed by Share (White) with identical size
                        Button(
                            onClick = onSaveBitmap,
                            enabled = generatedBitmap != null && !isGenerating,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FizzoBlue,
                                contentColor = Color.White,
                                disabledContainerColor = FizzoBlue.copy(alpha = 0.35f),
                                disabledContentColor = Color.White.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_hd_qr_button")
                        ) {
                            Icon(
                                imageVector = if (isCurrentlySaved) Icons.Default.CheckCircle else Icons.Default.Download,
                                contentDescription = "Save HD",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isCurrentlySaved) "Saved HD" else strings.saveHd,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = onShareBitmap,
                            enabled = generatedBitmap != null && !isGenerating,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.5.dp,
                                if (generatedBitmap != null && !isGenerating) FizzoBlue else extraColors.border
                            ),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = FizzoBlue,
                                disabledContainerColor = Color.White.copy(alpha = 0.6f),
                                disabledContentColor = extraColors.textSecondary.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("share_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share",
                                tint = if (generatedBitmap != null && !isGenerating) FizzoBlue else extraColors.textSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.share,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (generatedBitmap != null && !isGenerating) FizzoBlue else extraColors.textSecondary.copy(alpha = 0.5f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (currentPayload.isNotBlank()) {
                            // Monospace payload preview with quick copy button
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, extraColors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = currentPayload,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 12.sp
                                        ),
                                        color = extraColors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val clip = ClipData.newPlainText("QR Code Content", currentPayload)
                                            clipboard.setPrimaryClip(clip)
                                            Toast.makeText(context, "Content copied to clipboard", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Content",
                                            tint = FizzoBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Technical Spec Badges Row
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = FizzoBlue.copy(alpha = 0.08f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = selectedResolution.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FizzoBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = FizzoBlue.copy(alpha = 0.08f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "EC ${selectedErrorCorrection.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FizzoBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = FizzoBlue.copy(alpha = 0.08f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "${currentPayload.length} chars",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FizzoBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteThemeCard(
    theme: QrColorTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalExtraFizzoColors.current
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) FizzoBlue else extraColors.border,
        animationSpec = tween(150),
        label = "border_anim"
    )
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) FizzoBlue.copy(alpha = 0.08f) else extraColors.cardBackground,
        animationSpec = tween(150),
        label = "bg_anim"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            // Dual-tone color swatch circle
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(theme.backgroundColor))
                    .border(1.5.dp, if (isSelected) FizzoBlue else Color(0xFFCBD5E1), CircleShape)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(theme.foregroundColor))
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = theme.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) FizzoBlue else extraColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = theme.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = extraColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
