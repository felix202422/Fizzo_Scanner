package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScanItem
import com.example.data.model.ScanType
import com.example.ui.theme.FizzoBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalExtraFizzoColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun getScanTypeIcon(type: ScanType): ImageVector {
    return when (type) {
        ScanType.WEBSITE -> Icons.Filled.Language
        ScanType.BARCODE -> Icons.Filled.Inventory2
        ScanType.TEXT -> Icons.Filled.TextFields
        ScanType.PHONE -> Icons.Filled.Phone
        ScanType.EMAIL -> Icons.Filled.Email
        ScanType.WIFI -> Icons.Filled.Wifi
        ScanType.LOCATION -> Icons.Filled.LocationOn
        ScanType.CONTACT -> Icons.Filled.Person
        ScanType.VIDEO -> Icons.Filled.Videocam
        ScanType.AUDIO -> Icons.Filled.Audiotrack
        ScanType.IMAGE -> Icons.Filled.Image
        ScanType.FILE -> Icons.Filled.Description
        ScanType.WHATSAPP -> Icons.Filled.Chat
    }
}

fun getScanTypeColor(type: ScanType): Color {
    return when (type) {
        ScanType.WEBSITE -> FizzoBlue
        ScanType.BARCODE -> Color(0xFF38BDF8)
        ScanType.WIFI -> Color(0xFF34D399)
        ScanType.PHONE -> Color(0xFFA78BFA)
        ScanType.EMAIL -> Color(0xFFF472B6)
        ScanType.LOCATION -> Color(0xFFFB923C)
        ScanType.CONTACT -> Color(0xFF818CF8)
        ScanType.TEXT -> Color(0xFF94A3B8)
        ScanType.VIDEO -> Color(0xFFEF4444)
        ScanType.AUDIO -> Color(0xFF8B5CF6)
        ScanType.IMAGE -> Color(0xFFEC4899)
        ScanType.FILE -> Color(0xFF3B82F6)
        ScanType.WHATSAPP -> Color(0xFF22C55E)
    }
}

fun formatTimestamp(timestamp: Long): String {
    val date = Date(timestamp)
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val oneDay = 24 * 60 * 60 * 1000L

    return when {
        diff < oneDay -> {
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            timeFormat.format(date)
        }
        diff < 2 * oneDay -> {
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            "Yesterday, ${timeFormat.format(date)}"
        }
        else -> {
            val fullFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
            fullFormat.format(date)
        }
    }
}

@Composable
fun ScanItemRow(
    item: ScanItem,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalExtraFizzoColors.current
    val icon = getScanTypeIcon(item.scanType)
    val iconColor = getScanTypeColor(item.scanType)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = extraColors.cardBackground,
        modifier = modifier
            .fillMaxWidth()
            .testTag("scan_item_${item.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Icon box
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconColor.copy(alpha = 0.12f))
            ) {
                if (item.scanType == ScanType.WHATSAPP) {
                    WhatsAppIcon(size = 24.dp)
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = item.scanType.name,
                        tint = iconColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Computed title and subtitle according to requirements
                val (computedTitle, computedSubtitle) = when (item.scanType) {
                    ScanType.WHATSAPP -> {
                        // WhatsApp: Phone number on top, WhatsApp tag below
                        val raw = item.rawValue.trim()
                        val numFromRaw = if (raw.contains("wa.me/")) {
                            raw.substringAfter("wa.me/").substringBefore("?").filter { it.isDigit() || it == '+' }
                        } else if (raw.contains("phone=")) {
                            raw.substringAfter("phone=").substringBefore("&").filter { it.isDigit() || it == '+' }
                        } else ""

                        val rawTitle = item.title.removePrefix("WhatsApp:").removePrefix("WhatsApp").trim()
                        val digitsFromTitle = rawTitle.filter { it.isDigit() || it == '+' }

                        val phoneNumber = when {
                            numFromRaw.isNotBlank() -> if (numFromRaw.startsWith("+")) numFromRaw else "+$numFromRaw"
                            digitsFromTitle.isNotBlank() -> if (digitsFromTitle.startsWith("+")) digitsFromTitle else "+$digitsFromTitle"
                            rawTitle.isNotBlank() -> rawTitle
                            else -> "WhatsApp"
                        }
                        Pair(phoneNumber, "WhatsApp")
                    }

                    ScanType.WIFI -> {
                        // Wi-Fi: Wi-Fi Name on top, Security tag below
                        val raw = item.rawValue.trim()
                        var security = ""
                        if (raw.startsWith("WIFI:", ignoreCase = true)) {
                            val typePart = raw.split(";").firstOrNull { it.startsWith("T:", ignoreCase = true) }?.substring(2)?.trim()
                            val passPart = raw.split(";").firstOrNull { it.startsWith("P:", ignoreCase = true) }?.substring(2)?.trim()
                            security = when {
                                typePart.equals("nopass", ignoreCase = true) -> "Open Network"
                                typePart.equals("WEP", ignoreCase = true) -> "WEP"
                                typePart.equals("WPA3", ignoreCase = true) || typePart.equals("WPA3-SAE", ignoreCase = true) -> "WPA3"
                                !typePart.isNullOrBlank() -> typePart
                                !passPart.isNullOrEmpty() -> "WPA/WPA2"
                                else -> "Open Network"
                            }
                        }
                        if (security.isBlank()) {
                            val sub = item.subtitle.trim()
                            if (sub.isNotBlank() && !sub.equals("Wi-Fi Network", ignoreCase = true) && !sub.equals(item.title, ignoreCase = true)) {
                                security = sub
                            }
                        }
                        val ssid = item.title.ifBlank { "Wi-Fi Network" }
                        Pair(ssid, security.ifBlank { "WPA/WPA2" })
                    }

                    ScanType.LOCATION -> {
                        // Location: Place name on top, map link below
                        val placeName = item.title.ifBlank { "Map Location" }
                        val mapLink = when {
                            item.subtitle.startsWith("http://") || item.subtitle.startsWith("https://") -> item.subtitle
                            item.rawValue.startsWith("http://") || item.rawValue.startsWith("https://") -> item.rawValue
                            item.rawValue.startsWith("geo:") -> {
                                val coords = item.rawValue.removePrefix("geo:").substringBefore("?").trim()
                                if (coords.isNotBlank()) "https://maps.google.com/?q=$coords"
                                else "https://maps.google.com/?q=${placeName.trim()}"
                            }
                            else -> "https://maps.google.com/?q=${placeName.trim()}"
                        }
                        Pair(placeName, mapLink)
                    }

                    ScanType.WEBSITE -> {
                        // Website: Website name on top, full link below
                        val rawUrl = when {
                            item.rawValue.startsWith("http://") || item.rawValue.startsWith("https://") -> item.rawValue
                            item.subtitle.startsWith("http://") || item.subtitle.startsWith("https://") -> item.subtitle
                            item.rawValue.contains(".") -> "https://${item.rawValue.trim()}"
                            else -> item.rawValue
                        }

                        val siteName = when {
                            item.title.isNotBlank() &&
                                !item.title.startsWith("http://") &&
                                !item.title.startsWith("https://") &&
                                !item.title.equals("Website", ignoreCase = true) &&
                                !item.title.equals("Website Link", ignoreCase = true) -> {
                                item.title
                            }
                            else -> {
                                try {
                                    val uri = java.net.URI(if (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) "https://$rawUrl" else rawUrl)
                                    val host = uri.host ?: ""
                                    if (host.startsWith("www.")) host.substring(4) else host.ifBlank { "Website" }
                                } catch (_: Exception) {
                                    rawUrl.substringBefore("/").substringBefore("?").ifBlank { "Website" }
                                }
                            }
                        }
                        Pair(siteName, rawUrl)
                    }

                    ScanType.FILE -> {
                        // Document: Document Name on top, Single Description below
                        val raw = item.rawValue.trim()
                        val docName = when {
                            item.title.isNotBlank() && !item.title.equals("Document", ignoreCase = true) -> item.title
                            raw.startsWith("Document:", ignoreCase = true) || raw.startsWith("File:", ignoreCase = true) || raw.startsWith("Doc:", ignoreCase = true) -> {
                                raw.lines().firstOrNull()?.substringAfter(":")?.trim()?.ifBlank { "Document" } ?: "Document"
                            }
                            else -> "Document"
                        }

                        val desc = when {
                            item.subtitle.isNotBlank() &&
                                !item.subtitle.equals("Document", ignoreCase = true) &&
                                !item.subtitle.equals("Document File", ignoreCase = true) &&
                                !item.subtitle.equals(docName, ignoreCase = true) -> {
                                item.subtitle.replace("\n", " ").trim()
                            }
                            raw.contains("Description:", ignoreCase = true) -> {
                                raw.substringAfter("Description:").substringBefore("\n").trim()
                            }
                            raw.contains("Desc:", ignoreCase = true) -> {
                                raw.substringAfter("Desc:").substringBefore("\n").trim()
                            }
                            raw.contains("Notes:", ignoreCase = true) -> {
                                raw.substringAfter("Notes:").substringBefore("\n").trim()
                            }
                            else -> "Document File"
                        }
                        Pair(docName, desc)
                    }

                    else -> {
                        val cleanTitle = item.title.ifBlank {
                            when (item.scanType) {
                                ScanType.WIFI -> "Wi-Fi Network"
                                ScanType.WEBSITE -> "Website"
                                ScanType.LOCATION -> "Location"
                                ScanType.WHATSAPP -> "WhatsApp Chat"
                                ScanType.CONTACT -> "Contact"
                                ScanType.PHONE -> "Phone"
                                ScanType.EMAIL -> "Email"
                                ScanType.BARCODE -> "Barcode"
                                ScanType.FILE -> "Document"
                                ScanType.IMAGE -> "Image"
                                ScanType.VIDEO -> "Video"
                                ScanType.AUDIO -> "Audio"
                                ScanType.TEXT -> "Text"
                            }
                        }
                        val rawSub = item.subtitle.trim()
                        val displaySub = when {
                            rawSub.isNotBlank() &&
                                !rawSub.contains("Created with Fizzo", ignoreCase = true) &&
                                !rawSub.contains("Fizzo QR", ignoreCase = true) &&
                                !rawSub.startsWith("WIFI:", ignoreCase = true) &&
                                !rawSub.startsWith("BEGIN:VCARD", ignoreCase = true) &&
                                !rawSub.equals(item.title, ignoreCase = true) -> {
                                rawSub.replace("\n", " ").trim()
                            }
                            else -> when (item.scanType) {
                                ScanType.WIFI -> "Wi-Fi Network"
                                ScanType.WEBSITE -> "Website Link"
                                ScanType.LOCATION -> "Map Location"
                                ScanType.WHATSAPP -> "WhatsApp Message"
                                ScanType.CONTACT -> "Contact Card"
                                ScanType.PHONE -> "Phone Call"
                                ScanType.EMAIL -> "Email Address"
                                ScanType.BARCODE -> "Product Barcode"
                                ScanType.FILE -> "Document"
                                ScanType.IMAGE -> "Image"
                                ScanType.VIDEO -> "Video Link"
                                ScanType.AUDIO -> "Audio Link"
                                ScanType.TEXT -> "Text Note"
                            }
                        }
                        Pair(cleanTitle, displaySub)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = computedTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = extraColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = formatTimestamp(item.timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = extraColors.textSecondary,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = computedSubtitle,
                    style = if (item.scanType == ScanType.BARCODE || item.scanType == ScanType.WEBSITE || item.scanType == ScanType.LOCATION) {
                        MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily)
                    } else {
                        MaterialTheme.typography.bodySmall
                    },
                    color = extraColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_item_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete item",
                        tint = extraColors.textSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Open",
                    tint = extraColors.textSecondary.copy(alpha = 0.5f),
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(20.dp)
                )
            }
        }
    }
}
