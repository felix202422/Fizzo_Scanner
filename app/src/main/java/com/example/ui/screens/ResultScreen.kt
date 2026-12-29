package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import coil.compose.AsyncImage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ParsedScanDetails
import com.example.data.model.ScanItem
import com.example.service.AppActionsHelper
import com.example.service.QrCodeGeneratorHelper
import com.example.service.UploadedFileManager
import kotlinx.coroutines.launch
import com.example.ui.components.WhatsAppIcon
import com.example.ui.components.WhatsAppBrandGreen
import com.example.ui.components.getScanTypeColor
import com.example.ui.components.getScanTypeIcon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FizzoBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalExtraFizzoColors
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResultScreen(
    details: ParsedScanDetails,
    scanItem: ScanItem?,
    onBackClick: () -> Unit,
    onDeleteClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val extraColors = LocalExtraFizzoColors.current
    val scanType = scanItem?.scanType ?: com.example.data.model.ScanType.TEXT
    val typeIcon = getScanTypeIcon(scanType)
    val typeColor = getScanTypeColor(scanType)

    val formattedDate = scanItem?.let {
        SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault()).format(Date(it.timestamp))
    } ?: SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault()).format(Date())

    val coroutineScope = rememberCoroutineScope()
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingQr by remember { mutableStateOf(false) }
    var showFullscreenDialog by remember { mutableStateOf(false) }

    LaunchedEffect(details.rawValue, scanItem?.isCreated) {
        if (scanItem?.isCreated == true && details.rawValue.isNotBlank()) {
            isLoadingQr = true
            val res = QrCodeGeneratorHelper.generateQrBitmap(
                content = details.rawValue,
                size = 1024
            )
            qrBitmap = res.getOrNull()
            isLoadingQr = false
        } else {
            qrBitmap = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Unified Top App Bar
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
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("result_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        tint = extraColors.textPrimary
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = strings.resultTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = extraColors.textPrimary,
                    modifier = Modifier.weight(1f)
                )

                if (onDeleteClick != null && scanItem != null && scanItem.id > 0) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("result_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = strings.delete,
                            tint = extraColors.error
                        )
                    }
                }
            }
        }

        // Scrollable Body - Content and actions move smoothly together with the page
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
        ) {
            // Main Hero Result Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = extraColors.cardBackground,
                border = BorderStroke(1.dp, extraColors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // Type Badge Icon
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(typeColor.copy(alpha = 0.12f))
                    ) {
                        if (scanType == com.example.data.model.ScanType.WHATSAPP) {
                            WhatsAppIcon(size = 36.dp)
                        } else {
                            Icon(
                                imageVector = typeIcon,
                                contentDescription = scanType.name,
                                tint = typeColor,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val displayTypeName = when (scanType) {
                        com.example.data.model.ScanType.FILE -> "DOCUMENT"
                        com.example.data.model.ScanType.WHATSAPP -> "WHATSAPP"
                        else -> scanType.name.replace("_", " ")
                    }

                    Text(
                        text = displayTypeName,
                        style = MaterialTheme.typography.labelLarge,
                        color = typeColor
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val headerTitle = when (details) {
                        is ParsedScanDetails.MediaFile -> {
                            if (details.mediaType == ParsedScanDetails.MediaType.DOCUMENT) {
                                details.fileName.ifBlank { details.title.ifBlank { "Document" } }
                            } else if (details.title.isNotBlank()) {
                                details.title
                            } else {
                                details.mediaType.label
                            }
                        }
                        else -> scanItem?.title ?: details.rawValue.take(50)
                    }

                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = extraColors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (details is ParsedScanDetails.Wifi) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (details.password.isNotEmpty()) FizzoBlue.copy(alpha = 0.12f) else StatusSuccess.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, if (details.password.isNotEmpty()) FizzoBlue.copy(alpha = 0.3f) else StatusSuccess.copy(alpha = 0.3f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = if (details.password.isNotEmpty()) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = null,
                                    tint = if (details.password.isNotEmpty()) FizzoBlue else StatusSuccess,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = details.encryptionType.ifBlank { if (details.password.isNotEmpty()) "WPA/WPA2" else strings.openNetwork },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (details.password.isNotEmpty()) FizzoBlue else StatusSuccess,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            // Created QR Code Card (Only shown for user-created QR codes, never for scanned codes)
            if (scanItem?.isCreated == true && qrBitmap != null) {
                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = extraColors.cardBackground,
                    border = BorderStroke(1.dp, extraColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.QrCode,
                                    contentDescription = null,
                                    tint = FizzoBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (scanItem?.isCreated == true) strings.createdQrCode else strings.savedQrCode,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = extraColors.textPrimary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (scanItem?.isCreated == true) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = FizzoBlue.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, FizzoBlue.copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = strings.createdBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FizzoBlue,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                if (qrBitmap != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = FizzoBlue.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, FizzoBlue.copy(alpha = 0.3f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { showFullscreenDialog = true }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Fullscreen,
                                                contentDescription = strings.preview,
                                                tint = FizzoBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.preview,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = FizzoBlue
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // QR Code Canvas Frame
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(250.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White)
                                .border(1.dp, extraColors.border, RoundedCornerShape(18.dp))
                                .padding(12.dp)
                        ) {
                            if (isLoadingQr) {
                                CircularProgressIndicator(
                                    color = FizzoBlue,
                                    modifier = Modifier.size(36.dp)
                                )
                            } else if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap!!.asImageBitmap(),
                                    contentDescription = "Saved QR Code",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable { showFullscreenDialog = true }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action Buttons Row: Save Image & Share
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    qrBitmap?.let { bmp ->
                                        coroutineScope.launch {
                                            QrCodeGeneratorHelper.saveBitmapToGallery(context, bmp)
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, extraColors.border),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = extraColors.textPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.saveImage, style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = {
                                    qrBitmap?.let { bmp ->
                                        coroutineScope.launch {
                                            QrCodeGeneratorHelper.shareQrBitmap(context, bmp, "Share QR Code")
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, extraColors.border),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = extraColors.textPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.share, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Technical Raw Value Card (Hidden for Wi-Fi because WifiResultCard already displays SSID, Password, and Security with zero duplication)
            if (details !is ParsedScanDetails.Wifi) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extraColors.cardBackground,
                    border = BorderStroke(1.dp, extraColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = strings.contentLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = extraColors.textSecondary,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        val contentDisplayText = AppActionsHelper.formatReadableContent(details)

                        SelectionContainer {
                            Text(
                                text = contentDisplayText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = if (details is ParsedScanDetails.PlainText || details is ParsedScanDetails.Website) JetBrainsMonoFontFamily else FontFamily.Default,
                                    lineHeight = 22.sp
                                ),
                                color = extraColors.textPrimary
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        HorizontalDivider(color = extraColors.border)

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = strings.formatLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extraColors.textSecondary
                                )
                                Text(
                                    text = details.format,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = extraColors.textPrimary
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = strings.scannedDateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extraColors.textSecondary
                                )
                                Text(
                                    text = formattedDate,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extraColors.textPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Context-Specific Information Cards
            when (details) {
                is ParsedScanDetails.Website -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extraColors.cardBackground,
                        border = BorderStroke(1.dp, extraColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = extraColors.success,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.websiteDetected,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extraColors.textPrimary
                                )
                                Text(
                                    text = details.domain,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extraColors.textSecondary
                                )
                            }
                        }
                    }
                }

                is ParsedScanDetails.Wifi -> {
                    WifiResultCard(details = details, formattedDate = formattedDate)
                }

                is ParsedScanDetails.Contact -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extraColors.cardBackground,
                        border = BorderStroke(1.dp, extraColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = strings.contactCard,
                                style = MaterialTheme.typography.labelSmall,
                                color = extraColors.textSecondary,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            DetailRow(label = strings.labelName, value = details.name)
                            if (details.phone.isNotEmpty()) DetailRow(label = strings.labelPhone, value = details.phone)
                            if (details.email.isNotEmpty()) DetailRow(label = strings.labelEmail, value = details.email)
                            if (details.organization.isNotEmpty()) DetailRow(label = strings.labelOrganization, value = details.organization)
                            if (details.address.isNotEmpty()) DetailRow(label = strings.labelAddress, value = details.address)
                        }
                    }
                }

                is ParsedScanDetails.WhatsApp -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extraColors.cardBackground,
                        border = BorderStroke(1.dp, extraColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = strings.whatsappContactChat,
                                style = MaterialTheme.typography.labelSmall,
                                color = extraColors.textSecondary,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (details.phoneNumber.isNotEmpty()) {
                                DetailRow(label = strings.whatsappNumberLabel, value = AppActionsHelper.formatPhoneForDisplay(details.phoneNumber))
                            }
                            if (details.message.isNotEmpty()) {
                                DetailRow(label = strings.presetMessageLabel, value = details.message)
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // WhatsApp Action Option that moves with the page (not stagnant)
                            Button(
                                onClick = {
                                    AppActionsHelper.openWhatsApp(context, details.phoneNumber, details.message)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppBrandGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_open_whatsapp")
                            ) {
                                WhatsAppIcon(size = 20.dp, tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.openWhatsapp, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }

                            if (details.phoneNumber.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { AppActionsHelper.dialPhone(context, details.phoneNumber) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, extraColors.border),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extraColors.textPrimary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("btn_whatsapp_call")
                                    ) {
                                        Icon(imageVector = Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.callAction)
                                    }

                                    OutlinedButton(
                                        onClick = { AppActionsHelper.sendSms(context, details.phoneNumber, details.message) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, extraColors.border),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extraColors.textPrimary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("btn_whatsapp_sms")
                                    ) {
                                        Icon(imageVector = Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.smsAction)
                                    }
                                }
                            }
                        }
                    }
                }

                is ParsedScanDetails.MediaFile -> {
                    if (details.mediaType == ParsedScanDetails.MediaType.DOCUMENT) {
                        val docName = details.fileName.ifBlank { details.title.ifBlank { "Document" } }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = extraColors.cardBackground,
                            border = BorderStroke(1.dp, extraColors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                            ) {
                                // Top Header Row: Document Badge & Type
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF00BFA5).copy(alpha = 0.15f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Description,
                                                contentDescription = null,
                                                tint = Color(0xFF00BFA5),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = strings.documentLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF00BFA5),
                                            letterSpacing = 1.sp
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF00BFA5).copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF00BFA5).copy(alpha = 0.3f))
                                    ) {
                                        Text(
                                            text = "Document",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF00BFA5),
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Document / File Name
                                Text(
                                    text = "File Name",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extraColors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = docName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = extraColors.textPrimary
                                )

                                // Single Clean Description Section (No duplication)
                                if (details.notes.isNotBlank() && !details.notes.equals(docName, ignoreCase = true)) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = extraColors.border.copy(alpha = 0.6f))
                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(
                                        text = "Description",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extraColors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = details.notes,
                                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                        color = extraColors.textPrimary
                                    )
                                }

                                // Download URL / Cloud Link (if present)
                                if (details.isUrl && details.uriOrUrl.isNotBlank() && !details.uriOrUrl.equals(docName, ignoreCase = true)) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = extraColors.border.copy(alpha = 0.6f))
                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(
                                        text = strings.urlLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extraColors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = details.uriOrUrl,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = FizzoBlue
                                    )
                                }
                            }
                        }
                    } else {
                        val sectionHeader = when (details.mediaType) {
                            ParsedScanDetails.MediaType.IMAGE -> "IMAGE"
                            ParsedScanDetails.MediaType.VIDEO -> "VIDEO"
                            ParsedScanDetails.MediaType.AUDIO -> "AUDIO"
                            else -> "MEDIA"
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = extraColors.cardBackground,
                            border = BorderStroke(1.dp, extraColors.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Text(
                                    text = sectionHeader,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extraColors.textSecondary,
                                    letterSpacing = 1.sp
                                )

                                if (details.mediaType == ParsedScanDetails.MediaType.IMAGE) {
                                    val imageModel: Any? = remember(details) {
                                        when {
                                            details.uriOrUrl.startsWith("data:image", ignoreCase = true) -> {
                                                try {
                                                    val base64Data = details.uriOrUrl.substringAfter("base64,")
                                                    val decoded = android.util.Base64.decode(base64Data, android.util.Base64.DEFAULT)
                                                    BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                                                } catch (_: Exception) {
                                                    details.uriOrUrl
                                                }
                                            }
                                            details.isUrl && details.uriOrUrl.isNotBlank() -> details.uriOrUrl
                                            details.localFilePath != null && java.io.File(details.localFilePath).exists() -> java.io.File(details.localFilePath)
                                            details.fileName.isNotBlank() -> UploadedFileManager.getFile(context, details.fileName, "jpg")
                                            details.uriOrUrl.isNotBlank() -> UploadedFileManager.getFile(context, details.uriOrUrl, "jpg")
                                            else -> null
                                        }
                                    }

                                    if (imageModel != null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, extraColors.border),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    AppActionsHelper.openImage(context, details.uriOrUrl, details.localFilePath)
                                                }
                                        ) {
                                            AsyncImage(
                                                model = imageModel,
                                                contentDescription = "Scanned Photo",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 180.dp, max = 280.dp)
                                                    .background(Color.Black.copy(alpha = 0.05f))
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                DetailRow(label = strings.typeLabel, value = details.mediaType.label)
                                if (details.notes.isNotBlank()) {
                                    DetailRow(label = strings.infoNotesLabel, value = details.notes)
                                }
                                if (details.fileName.isNotBlank()) {
                                    DetailRow(label = strings.labelName, value = details.fileName)
                                }
                                if (details.isUrl && details.uriOrUrl.isNotBlank()) {
                                    DetailRow(label = strings.urlLabel, value = details.uriOrUrl)
                                }
                            }
                        }
                    }
                }

                is ParsedScanDetails.Location -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extraColors.cardBackground,
                        border = BorderStroke(1.dp, extraColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = strings.locationMaps,
                                style = MaterialTheme.typography.labelSmall,
                                color = extraColors.textSecondary,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (details.label.isNotEmpty()) {
                                DetailRow(label = strings.placeLabel, value = details.label)
                            }
                            if (details.latitude != 0.0 || details.longitude != 0.0) {
                                DetailRow(label = strings.latitudeLabel, value = details.latitude.toString(), isMono = true)
                                DetailRow(label = strings.longitudeLabel, value = details.longitude.toString(), isMono = true)
                            }
                            DetailRow(label = strings.navigationLabel, value = "Google Maps")
                        }
                    }
                }

                is ParsedScanDetails.Barcode -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extraColors.cardBackground,
                        border = BorderStroke(1.dp, extraColors.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Text(
                                text = strings.productCodeFormat,
                                style = MaterialTheme.typography.labelSmall,
                                color = extraColors.textSecondary,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            DetailRow(label = strings.codeNumberLabel, value = details.codeValue, isMono = true)
                            DetailRow(label = strings.standardLabel, value = details.barcodeFormatName)
                        }
                    }
                }

                else -> {}
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons Section - Moves smoothly with the page (not stagnant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                // Primary Action Button based on parsed type
                when (details) {
                    is ParsedScanDetails.Website -> {
                        val isWhatsApp = details.url.contains("wa.me", ignoreCase = true) ||
                                         details.url.contains("api.whatsapp.com", ignoreCase = true) ||
                                         details.url.contains("whatsapp.com", ignoreCase = true)
                        Button(
                            onClick = { AppActionsHelper.openUrl(context, details.url) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isWhatsApp) WhatsAppBrandGreen else FizzoBlue
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag(if (isWhatsApp) "btn_open_whatsapp" else "btn_open_website")
                        ) {
                            if (isWhatsApp) {
                                WhatsAppIcon(size = 20.dp, tint = Color.White)
                            } else {
                                Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isWhatsApp) strings.openWhatsapp else strings.openWebsite)
                        }
                    }

                    is ParsedScanDetails.MediaFile -> {
                        Button(
                            onClick = {
                                when (details.mediaType) {
                                    ParsedScanDetails.MediaType.VIDEO -> AppActionsHelper.playVideo(context, details.uriOrUrl, details.localFilePath)
                                    ParsedScanDetails.MediaType.AUDIO -> AppActionsHelper.playAudio(context, details.uriOrUrl, details.localFilePath)
                                    ParsedScanDetails.MediaType.IMAGE -> AppActionsHelper.openImage(context, details.uriOrUrl, details.localFilePath)
                                    ParsedScanDetails.MediaType.DOCUMENT -> AppActionsHelper.openDocumentFile(context, details.uriOrUrl, details.mimeType, details.localFilePath)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when (details.mediaType) {
                                    ParsedScanDetails.MediaType.VIDEO -> Color(0xFFDC2626)
                                    ParsedScanDetails.MediaType.AUDIO -> Color(0xFF7C3AED)
                                    ParsedScanDetails.MediaType.IMAGE -> Color(0xFF0284C7)
                                    ParsedScanDetails.MediaType.DOCUMENT -> Color(0xFF0D9488)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_open_media_file")
                        ) {
                            val btnIcon = when (details.mediaType) {
                                ParsedScanDetails.MediaType.VIDEO -> Icons.Filled.Videocam
                                ParsedScanDetails.MediaType.AUDIO -> Icons.Filled.Audiotrack
                                ParsedScanDetails.MediaType.IMAGE -> Icons.Filled.Image
                                ParsedScanDetails.MediaType.DOCUMENT -> Icons.Filled.Description
                            }
                            val btnLabel = when (details.mediaType) {
                                ParsedScanDetails.MediaType.VIDEO -> strings.playVideo
                                ParsedScanDetails.MediaType.AUDIO -> strings.playAudio
                                ParsedScanDetails.MediaType.IMAGE -> strings.viewImage
                                ParsedScanDetails.MediaType.DOCUMENT -> strings.openDocument
                            }
                            Icon(imageVector = btnIcon, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(btnLabel, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    is ParsedScanDetails.WhatsApp -> {
                        // WhatsApp primary action options (Open WhatsApp, Call, SMS) are embedded directly in the WhatsApp card above and scroll with the page
                    }

                    is ParsedScanDetails.Phone -> {
                        val displayPhone = AppActionsHelper.formatPhoneForDisplay(details.phoneNumber)
                        Button(
                            onClick = { AppActionsHelper.dialPhone(context, details.phoneNumber) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FizzoBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_call_phone")
                        ) {
                            Icon(imageVector = Icons.Filled.Phone, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${strings.callAction} $displayPhone")
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { AppActionsHelper.sendSms(context, details.phoneNumber) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, extraColors.border),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = extraColors.textPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("btn_phone_sms")
                            ) {
                                Icon(imageVector = Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.smsAction)
                            }

                            OutlinedButton(
                                onClick = { AppActionsHelper.openWhatsApp(context, details.phoneNumber) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, WhatsAppBrandGreen),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = WhatsAppBrandGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("btn_phone_whatsapp")
                            ) {
                                WhatsAppIcon(size = 18.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.openWhatsapp)
                            }
                        }
                    }

                    is ParsedScanDetails.Email -> {
                        Button(
                            onClick = { AppActionsHelper.sendEmail(context, details.address, details.subject, details.body) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FizzoBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_send_email")
                        ) {
                            Icon(imageVector = Icons.Filled.Email, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.actionSendEmail)
                        }
                    }

                    is ParsedScanDetails.Location -> {
                        Button(
                            onClick = { AppActionsHelper.openLocation(context, details) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_open_maps")
                        ) {
                            Icon(imageVector = Icons.Filled.Place, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.actionOpenMap, color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    is ParsedScanDetails.Contact -> {
                        // Quick action bar: Call, SMS, WhatsApp
                        if (details.phone.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { AppActionsHelper.dialPhone(context, details.phone) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, extraColors.border),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = extraColors.textPrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("btn_contact_call")
                                ) {
                                    Icon(imageVector = Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.callAction)
                                }

                                OutlinedButton(
                                    onClick = { AppActionsHelper.sendSms(context, details.phone) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, extraColors.border),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = extraColors.textPrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("btn_contact_chat")
                                ) {
                                    Icon(imageVector = Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.smsAction)
                                }

                                OutlinedButton(
                                    onClick = { AppActionsHelper.openWhatsApp(context, details.phone) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, WhatsAppBrandGreen),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WhatsAppBrandGreen),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("btn_contact_whatsapp")
                                ) {
                                    WhatsAppIcon(size = 18.dp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.openWhatsapp)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Button(
                            onClick = {
                                AppActionsHelper.insertContact(
                                    context,
                                    name = details.name,
                                    phone = details.phone,
                                    email = details.email,
                                    org = details.organization
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FizzoBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_add_contact")
                        ) {
                            Icon(imageVector = Icons.Filled.PersonAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.actionAddContact)
                        }
                    }

                    is ParsedScanDetails.Barcode -> {
                        Button(
                            onClick = { AppActionsHelper.searchBarcodeOnWeb(context, details.codeValue) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FizzoBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_search_web")
                        ) {
                            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.actionWebSearch)
                        }
                    }

                    is ParsedScanDetails.Wifi -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    AppActionsHelper.connectToWifi(context, details)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF16A34A),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_connect_wifi")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Wifi,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.actionConnectWifi,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color.White
                                )
                            }

                            if (details.password.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        AppActionsHelper.copyToClipboard(context, "Wi-Fi Password", details.password)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, extraColors.border),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = extraColors.textPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("btn_copy_wifi_pass")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.copyPassword, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    is ParsedScanDetails.PlainText -> {
                        // Plain text uses the copy button directly
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Secondary Action Row (If Wi-Fi or non-URL media, show only Share button. Copy button only shown when URL or text-based)
                val hideCopyButton = details is ParsedScanDetails.Wifi ||
                    (details is ParsedScanDetails.MediaFile && !details.isUrl)

                if (hideCopyButton) {
                    OutlinedButton(
                        onClick = {
                            when (details) {
                                is ParsedScanDetails.MediaFile -> {
                                    AppActionsHelper.shareMediaFile(context, details)
                                }
                                is ParsedScanDetails.Wifi -> {
                                    AppActionsHelper.shareText(
                                        context,
                                        AppActionsHelper.formatReadableContent(details),
                                        title = "Share Wi-Fi Network"
                                    )
                                }
                                else -> {
                                    AppActionsHelper.shareText(context, AppActionsHelper.formatReadableContent(details))
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, extraColors.border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = extraColors.textPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("btn_share_result")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.actionShare)
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                val textToCopy = if (details is ParsedScanDetails.MediaFile && details.isUrl) {
                                    details.uriOrUrl
                                } else {
                                    AppActionsHelper.formatReadableContent(details)
                                }
                                AppActionsHelper.copyToClipboard(context, strings.resultTitle, textToCopy)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, extraColors.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = extraColors.textPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("btn_copy_result")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.actionCopy)
                        }

                        OutlinedButton(
                            onClick = {
                                if (details is ParsedScanDetails.MediaFile) {
                                    AppActionsHelper.shareMediaFile(context, details)
                                } else {
                                    AppActionsHelper.shareText(context, details.rawValue)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, extraColors.border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = extraColors.textPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("btn_share_result")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.actionShare)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    if (showFullscreenDialog && qrBitmap != null) {
        Dialog(
            onDismissRequest = { showFullscreenDialog = false },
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
                        IconButton(onClick = { showFullscreenDialog = false }) {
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
                        color = Color.White,
                        modifier = Modifier.size(320.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap!!.asImageBitmap(),
                            contentDescription = strings.preview,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    isMono: Boolean = false,
    onCopy: (() -> Unit)? = null
) {
    val extraColors = LocalExtraFizzoColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = extraColors.textSecondary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = if (isMono) {
                    MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                } else {
                    MaterialTheme.typography.bodyMedium
                },
                color = extraColors.textPrimary,
                fontWeight = FontWeight.Medium
            )
            if (onCopy != null) {
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = label,
                        tint = FizzoBlue,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WifiResultCard(details: ParsedScanDetails.Wifi, formattedDate: String) {
    val context = LocalContext.current
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current
    var isPasswordVisible by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = extraColors.cardBackground,
        border = BorderStroke(1.dp, extraColors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header: Icon + Title + Security Status Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(FizzoBlue.copy(alpha = 0.15f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Wifi,
                            contentDescription = null,
                            tint = FizzoBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.wifiNetwork,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = extraColors.textPrimary
                        )
                        Text(
                            text = if (details.password.isNotEmpty()) strings.securedConnection else strings.openWirelessNetwork,
                            style = MaterialTheme.typography.labelSmall,
                            color = extraColors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                // Security Type Pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (details.password.isNotEmpty()) FizzoBlue.copy(alpha = 0.12f) else StatusSuccess.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, if (details.password.isNotEmpty()) FizzoBlue.copy(alpha = 0.3f) else StatusSuccess.copy(alpha = 0.3f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (details.password.isNotEmpty()) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = null,
                            tint = if (details.password.isNotEmpty()) FizzoBlue else StatusSuccess,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = details.encryptionType.ifBlank { if (details.password.isNotEmpty()) "WPA/WPA2" else strings.openNetwork },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (details.password.isNotEmpty()) FizzoBlue else StatusSuccess,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = extraColors.border, thickness = 0.8.dp)
            Spacer(modifier = Modifier.height(14.dp))

            // SSID Section
            Text(
                text = strings.networkNameSsid,
                style = MaterialTheme.typography.labelSmall,
                color = extraColors.textSecondary,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                fontSize = 10.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = details.ssid.ifBlank { strings.unknownNetwork },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = extraColors.textPrimary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Security Type Section
            Text(
                text = strings.securityLabel,
                style = MaterialTheme.typography.labelSmall,
                color = extraColors.textSecondary,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                fontSize = 10.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            val securityText = details.encryptionType.ifBlank {
                if (details.password.isNotEmpty()) "WPA/WPA2" else strings.openNetwork
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, extraColors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (details.password.isNotEmpty()) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = null,
                            tint = if (details.password.isNotEmpty()) FizzoBlue else StatusSuccess,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = securityText,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = extraColors.textPrimary
                            )
                            Text(
                                text = if (details.password.isNotEmpty()) strings.securedConnection else strings.openWirelessNetwork,
                                style = MaterialTheme.typography.labelSmall,
                                color = extraColors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (details.password.isNotEmpty()) FizzoBlue.copy(alpha = 0.12f) else StatusSuccess.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, if (details.password.isNotEmpty()) FizzoBlue.copy(alpha = 0.3f) else StatusSuccess.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = securityText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (details.password.isNotEmpty()) FizzoBlue else StatusSuccess,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Password Section (if present)
            if (details.password.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.passwordLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = extraColors.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    fontSize = 10.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, extraColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (isPasswordVisible) details.password else "•".repeat(details.password.length.coerceIn(8, 16)),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = if (isPasswordVisible) 0.5.sp else 2.sp
                            ),
                            fontWeight = FontWeight.Bold,
                            color = extraColors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Toggle Visibility Icon
                            IconButton(
                                onClick = { isPasswordVisible = !isPasswordVisible },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = extraColors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Inline copy icon
                            IconButton(
                                onClick = {
                                    AppActionsHelper.copyToClipboard(context, "Wi-Fi Password", details.password)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy Password",
                                    tint = FizzoBlue,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (details.isHidden) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = StatusWarning,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Hidden Network (SSID broadcast disabled)",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarning,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionContainer(content: @Composable () -> Unit) {
    androidx.compose.foundation.text.selection.SelectionContainer {
        content()
    }
}
