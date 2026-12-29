package com.example.service

import android.net.Uri
import com.example.data.model.ParsedScanDetails
import com.example.data.model.ScanItem
import com.example.data.model.ScanType
import com.google.mlkit.vision.barcode.common.Barcode
import java.net.URI
import java.util.Locale

object ResultParser {

    fun formatToString(formatInt: Int): String {
        return when (formatInt) {
            Barcode.FORMAT_QR_CODE -> "QR Code"
            Barcode.FORMAT_EAN_13 -> "EAN-13"
            Barcode.FORMAT_EAN_8 -> "EAN-8"
            Barcode.FORMAT_UPC_A -> "UPC-A"
            Barcode.FORMAT_UPC_E -> "UPC-E"
            Barcode.FORMAT_CODE_128 -> "Code 128"
            Barcode.FORMAT_CODE_39 -> "Code 39"
            Barcode.FORMAT_CODE_93 -> "Code 93"
            Barcode.FORMAT_ITF -> "ITF"
            Barcode.FORMAT_CODABAR -> "Codabar"
            Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
            Barcode.FORMAT_PDF417 -> "PDF417"
            Barcode.FORMAT_AZTEC -> "Aztec"
            else -> "Barcode"
        }
    }

    fun parseBarcode(barcode: Barcode): ParsedScanDetails {
        val rawValue = barcode.rawValue ?: barcode.displayValue ?: ""
        val formatName = formatToString(barcode.format)

        // Check Barcode Type
        return when (barcode.valueType) {
            Barcode.TYPE_URL -> {
                val url = barcode.url?.url ?: rawValue
                parseRawString(url, formatName)
            }
            Barcode.TYPE_PHONE -> {
                val rawPhone = barcode.phone?.number ?: rawValue
                val phone = AppActionsHelper.formatValidInternationalPhone(rawPhone).ifEmpty { rawPhone }
                ParsedScanDetails.Phone(
                    rawValue = rawValue,
                    format = formatName,
                    phoneNumber = phone
                )
            }
            Barcode.TYPE_EMAIL -> {
                val email = barcode.email
                val address = email?.address ?: rawValue
                ParsedScanDetails.Email(
                    rawValue = rawValue,
                    format = formatName,
                    address = address,
                    subject = email?.subject ?: "",
                    body = email?.body ?: ""
                )
            }
            Barcode.TYPE_WIFI -> {
                val wifi = barcode.wifi
                val ssid = wifi?.ssid ?: ""
                val pass = wifi?.password ?: ""
                val encType = when (wifi?.encryptionType) {
                    Barcode.WiFi.TYPE_WPA -> "WPA/WPA2"
                    Barcode.WiFi.TYPE_WEP -> "WEP"
                    Barcode.WiFi.TYPE_OPEN -> "Open (None)"
                    else -> "WPA"
                }
                ParsedScanDetails.Wifi(
                    rawValue = rawValue,
                    format = formatName,
                    ssid = ssid,
                    password = pass,
                    encryptionType = encType
                )
            }
            Barcode.TYPE_GEO -> {
                val geo = barcode.geoPoint
                val lat = geo?.lat ?: 0.0
                val lng = geo?.lng ?: 0.0
                ParsedScanDetails.Location(
                    rawValue = rawValue,
                    format = formatName,
                    latitude = lat,
                    longitude = lng,
                    geoUri = "geo:$lat,$lng?q=$lat,$lng"
                )
            }
            Barcode.TYPE_CONTACT_INFO -> {
                val contact = barcode.contactInfo
                val name = contact?.name?.formattedName
                    ?: "${contact?.name?.first ?: ""} ${contact?.name?.last ?: ""}".trim().ifEmpty { "Contact" }
                val rawPhone = contact?.phones?.firstOrNull()?.number ?: ""
                val phone = AppActionsHelper.formatValidInternationalPhone(rawPhone).ifEmpty { rawPhone }
                val email = contact?.emails?.firstOrNull()?.address ?: ""
                val org = contact?.organization ?: ""
                val address = contact?.addresses?.firstOrNull()?.addressLines?.joinToString(", ") ?: ""
                val url = contact?.urls?.firstOrNull() ?: ""
                ParsedScanDetails.Contact(
                    rawValue = rawValue,
                    format = formatName,
                    name = name,
                    phone = phone,
                    email = email,
                    organization = org,
                    address = address,
                    url = url
                )
            }
            else -> {
                // If it's a 1D or standard barcode format, treat as Barcode
                if (barcode.format != Barcode.FORMAT_QR_CODE && barcode.format != Barcode.FORMAT_UNKNOWN) {
                    ParsedScanDetails.Barcode(
                        rawValue = rawValue,
                        format = formatName,
                        codeValue = rawValue,
                        barcodeFormatName = formatName
                    )
                } else {
                    // Fallback to text parsing (could be custom URL, WiFi, Geo, vCard string)
                    parseRawString(rawValue, formatName)
                }
            }
        }
    }

    fun parseRawString(rawText: String, formatName: String = "QR Code"): ParsedScanDetails {
        val trimmed = rawText.trim()

        // 1. Check WiFi pattern (e.g. WIFI:S:MySSID;T:WPA;P:MyPassword;;)
        if (trimmed.startsWith("WIFI:", ignoreCase = true)) {
            val ssid = extractField(trimmed, "S:")
            val pass = extractField(trimmed, "P:")
            val type = extractField(trimmed, "T:").ifEmpty { "WPA/WPA2" }
            val hidden = extractField(trimmed, "H:").equals("true", ignoreCase = true)
            return ParsedScanDetails.Wifi(
                rawValue = rawText,
                format = formatName,
                ssid = ssid,
                password = pass,
                encryptionType = type,
                isHidden = hidden
            )
        }

        // 2. Check vCard or MECARD
        if (trimmed.contains("BEGIN:VCARD", ignoreCase = true)) {
            val name = extractVCardField(trimmed, "FN:").ifEmpty {
                extractVCardField(trimmed, "N:").replace(";", " ").trim().ifEmpty { "Contact Card" }
            }
            val rawPhone = extractVCardField(trimmed, "TEL")
            val phone = AppActionsHelper.formatValidInternationalPhone(rawPhone).ifEmpty { rawPhone }
            val email = extractVCardField(trimmed, "EMAIL")
            val org = extractVCardField(trimmed, "ORG:")
            val address = extractVCardField(trimmed, "ADR").replace(";", " ").trim()
            val url = extractVCardField(trimmed, "URL:")
            return ParsedScanDetails.Contact(
                rawValue = rawText,
                format = formatName,
                name = name,
                phone = phone,
                email = email,
                organization = org,
                address = address,
                url = url
            )
        }

        if (trimmed.startsWith("MECARD:", ignoreCase = true)) {
            val name = extractField(trimmed, "N:")
            val rawPhone = extractField(trimmed, "TEL:")
            val phone = AppActionsHelper.formatValidInternationalPhone(rawPhone).ifEmpty { rawPhone }
            val email = extractField(trimmed, "EMAIL:")
            val org = extractField(trimmed, "ORG:")
            val address = extractField(trimmed, "ADR:")
            val url = extractField(trimmed, "URL:")
            return ParsedScanDetails.Contact(
                rawValue = rawText,
                format = formatName,
                name = name.ifEmpty { "Contact Card" },
                phone = phone,
                email = email,
                organization = org,
                address = address,
                url = url
            )
        }

        // 3. Check WhatsApp Link or Scheme
        if (trimmed.startsWith("https://wa.me/", ignoreCase = true) ||
            trimmed.startsWith("http://wa.me/", ignoreCase = true) ||
            trimmed.startsWith("whatsapp://send", ignoreCase = true) ||
            trimmed.contains("api.whatsapp.com/send", ignoreCase = true)
        ) {
            val uri = Uri.parse(trimmed)
            val rawPhone = when {
                trimmed.contains("wa.me/") -> trimmed.substringAfter("wa.me/").substringBefore("?").filter { it.isDigit() || it == '+' }
                uri.getQueryParameter("phone") != null -> uri.getQueryParameter("phone") ?: ""
                else -> ""
            }
            // Ensure WhatsApp phone number ALWAYS has valid '+' prefix so call, SMS, and WhatsApp actions work reliably
            val phone = AppActionsHelper.formatValidInternationalPhone(rawPhone).ifEmpty { rawPhone }
            val msg = uri.getQueryParameter("text") ?: ""
            return ParsedScanDetails.WhatsApp(
                rawValue = rawText,
                format = formatName,
                phoneNumber = phone,
                message = msg
            )
        }

        // 4. Check Direct Media Schemes (video:, audio:, image:, photo:, file:, doc:, document:)
        if (trimmed.startsWith("video:", ignoreCase = true)) {
            return parseMediaUriScheme(rawText, formatName, "video:", ParsedScanDetails.MediaType.VIDEO)
        }
        if (trimmed.startsWith("Video: ", ignoreCase = true)) {
            val lines = trimmed.lines()
            val fileName = lines.firstOrNull()?.substringAfter(":")?.trim() ?: "Video"
            val notes = if (lines.size > 1) lines.drop(1).joinToString("\n").substringAfter(":").trim() else ""
            return ParsedScanDetails.MediaFile(
                rawValue = rawText,
                format = formatName,
                mediaType = ParsedScanDetails.MediaType.VIDEO,
                uriOrUrl = fileName,
                title = if (notes.isNotBlank()) notes else fileName,
                mimeType = "video/*",
                notes = notes,
                isUrl = false,
                fileName = fileName
            )
        }
        if (trimmed.startsWith("audio:", ignoreCase = true)) {
            return parseMediaUriScheme(rawText, formatName, "audio:", ParsedScanDetails.MediaType.AUDIO)
        }
        if (trimmed.startsWith("Audio: ", ignoreCase = true)) {
            val lines = trimmed.lines()
            val fileName = lines.firstOrNull()?.substringAfter(":")?.trim() ?: "Audio"
            val notes = if (lines.size > 1) lines.drop(1).joinToString("\n").substringAfter(":").trim() else ""
            return ParsedScanDetails.MediaFile(
                rawValue = rawText,
                format = formatName,
                mediaType = ParsedScanDetails.MediaType.AUDIO,
                uriOrUrl = fileName,
                title = if (notes.isNotBlank()) notes else fileName,
                mimeType = "audio/*",
                notes = notes,
                isUrl = false,
                fileName = fileName
            )
        }
        if (trimmed.startsWith("data:image/", ignoreCase = true)) {
            return ParsedScanDetails.MediaFile(
                rawValue = rawText,
                format = formatName,
                mediaType = ParsedScanDetails.MediaType.IMAGE,
                uriOrUrl = rawText,
                title = "Scanned Photo",
                mimeType = "image/*",
                notes = "",
                isUrl = false,
                fileName = "scanned_image.jpg"
            )
        }
        if (trimmed.startsWith("image:", ignoreCase = true) || trimmed.startsWith("photo:", ignoreCase = true)) {
            val prefix = if (trimmed.startsWith("photo:", ignoreCase = true)) "photo:" else "image:"
            return parseMediaUriScheme(rawText, formatName, prefix, ParsedScanDetails.MediaType.IMAGE)
        }
        if (trimmed.startsWith("Image: ", ignoreCase = true)) {
            val lines = trimmed.lines()
            val fileName = lines.firstOrNull()?.substringAfter(":")?.trim() ?: "Image"
            val notes = if (lines.size > 1) lines.drop(1).joinToString("\n").substringAfter(":").trim() else ""
            return ParsedScanDetails.MediaFile(
                rawValue = rawText,
                format = formatName,
                mediaType = ParsedScanDetails.MediaType.IMAGE,
                uriOrUrl = fileName,
                title = if (notes.isNotBlank()) notes else fileName,
                mimeType = "image/*",
                notes = notes,
                isUrl = false,
                fileName = fileName
            )
        }
        if (trimmed.startsWith("file:", ignoreCase = true) ||
            trimmed.startsWith("doc:", ignoreCase = true) ||
            trimmed.startsWith("document:", ignoreCase = true)
        ) {
            val prefix = when {
                trimmed.startsWith("document:", ignoreCase = true) -> "document:"
                trimmed.startsWith("doc:", ignoreCase = true) -> "doc:"
                trimmed.startsWith("file://", ignoreCase = true) -> "file://"
                else -> "file:"
            }
            return parseMediaUriScheme(rawText, formatName, prefix, ParsedScanDetails.MediaType.DOCUMENT)
        }
        if (trimmed.startsWith("Document: ", ignoreCase = true) ||
            trimmed.startsWith("File: ", ignoreCase = true) ||
            trimmed.startsWith("Doc: ", ignoreCase = true)
        ) {
            val lines = trimmed.lines()
            val firstLine = lines.firstOrNull() ?: ""
            val rawFileName = firstLine.substringAfter(":").trim().ifBlank { "Document" }

            val descLine = lines.find {
                it.startsWith("Description:", ignoreCase = true) ||
                it.startsWith("Desc:", ignoreCase = true) ||
                it.startsWith("Notes:", ignoreCase = true) ||
                it.startsWith("Note:", ignoreCase = true)
            }
            val notes = if (descLine != null) {
                descLine.substringAfter(":").trim()
            } else if (lines.size > 1) {
                val nonUrlLines = lines.drop(1).filterNot {
                    it.startsWith("URL:", ignoreCase = true) ||
                    it.startsWith("Link:", ignoreCase = true)
                }
                if (nonUrlLines.isNotEmpty()) {
                    nonUrlLines.joinToString(" ").substringAfter(":").trim()
                } else ""
            } else ""

            val urlLine = lines.find {
                it.startsWith("URL:", ignoreCase = true) ||
                it.startsWith("Link:", ignoreCase = true)
            }
            val url = urlLine?.substringAfter(":")?.trim() ?: ""

            return ParsedScanDetails.MediaFile(
                rawValue = rawText,
                format = formatName,
                mediaType = ParsedScanDetails.MediaType.DOCUMENT,
                uriOrUrl = if (url.isNotBlank()) url else rawFileName,
                title = rawFileName,
                mimeType = "application/pdf",
                notes = notes,
                isUrl = url.isNotBlank(),
                fileName = rawFileName
            )
        }

        // 5. Check Geo location
        if (trimmed.startsWith("geo:", ignoreCase = true)) {
            val queryParam = if (trimmed.contains("?q=")) {
                Uri.decode(trimmed.substringAfter("?q=").substringBefore("&"))
            } else ""
            val coordsPart = trimmed.substring(4).substringBefore("?")
            val coords = coordsPart.split(",")
            var lat = coords.getOrNull(0)?.toDoubleOrNull() ?: 0.0
            var lng = coords.getOrNull(1)?.toDoubleOrNull() ?: 0.0
            var label = ""

            if (queryParam.isNotEmpty()) {
                if (queryParam.contains("(") && queryParam.endsWith(")")) {
                    label = queryParam.substringAfter("(").removeSuffix(")")
                    val queryCoords = queryParam.substringBefore("(")
                    if (lat == 0.0 && lng == 0.0) {
                        val qSplit = queryCoords.split(",")
                        lat = qSplit.getOrNull(0)?.toDoubleOrNull() ?: lat
                        lng = qSplit.getOrNull(1)?.toDoubleOrNull() ?: lng
                    }
                } else if (lat == 0.0 && lng == 0.0) {
                    val qSplit = queryParam.split(",")
                    if (qSplit.size == 2 && qSplit[0].toDoubleOrNull() != null && qSplit[1].toDoubleOrNull() != null) {
                        lat = qSplit[0].toDouble()
                        lng = qSplit[1].toDouble()
                    } else {
                        label = queryParam
                    }
                }
            }

            return ParsedScanDetails.Location(
                rawValue = rawText,
                format = formatName,
                latitude = lat,
                longitude = lng,
                geoUri = trimmed,
                label = label
            )
        }

        // 6. Check Phone
        if (trimmed.startsWith("tel:", ignoreCase = true)) {
            val rawPhone = trimmed.substring(4)
            val phone = AppActionsHelper.formatValidInternationalPhone(rawPhone).ifEmpty { rawPhone }
            return ParsedScanDetails.Phone(
                rawValue = rawText,
                format = formatName,
                phoneNumber = phone
            )
        }

        // Check SMS / SMSTO scheme
        if (trimmed.startsWith("smsto:", ignoreCase = true) || trimmed.startsWith("sms:", ignoreCase = true)) {
            val prefix = if (trimmed.startsWith("smsto:", ignoreCase = true)) "smsto:" else "sms:"
            val parts = trimmed.substring(prefix.length).split("?")
            val rawPhone = parts[0].substringBefore(":")
            val phone = AppActionsHelper.formatValidInternationalPhone(rawPhone).ifEmpty { rawPhone }
            return ParsedScanDetails.Phone(
                rawValue = rawText,
                format = formatName,
                phoneNumber = phone
            )
        }

        // 7. Check Email / Mailto
        if (trimmed.startsWith("mailto:", ignoreCase = true)) {
            val email = trimmed.substring(7).substringBefore("?")
            return ParsedScanDetails.Email(
                rawValue = rawText,
                format = formatName,
                address = email
            )
        }

        // 8. Check URL (and classify specific video/audio/image/document media URLs)
        if (isLikelyUrl(trimmed)) {
            val fullUrl = if (!trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true)
            ) {
                "https://$trimmed"
            } else {
                trimmed
            }
            val lower = fullUrl.lowercase()

            // Google Maps URL detection
            if (lower.contains("maps.google.com") || lower.contains("google.com/maps") ||
                lower.contains("maps.app.goo.gl") || lower.contains("goo.gl/maps")
            ) {
                var lat = 0.0
                var lng = 0.0
                var label = ""

                try {
                    val uri = Uri.parse(fullUrl)
                    val qParam = uri.getQueryParameter("q") ?: uri.getQueryParameter("query") ?: ""
                    if (qParam.isNotEmpty()) {
                        val coords = qParam.split(",")
                        if (coords.size >= 2 && coords[0].toDoubleOrNull() != null && coords[1].toDoubleOrNull() != null) {
                            lat = coords[0].toDouble()
                            lng = coords[1].toDouble()
                        } else {
                            label = qParam
                        }
                    } else if (fullUrl.contains("@")) {
                        val atCoords = fullUrl.substringAfter("@").substringBefore("/").split(",")
                        if (atCoords.size >= 2) {
                            lat = atCoords[0].toDoubleOrNull() ?: 0.0
                            lng = atCoords[1].toDoubleOrNull() ?: 0.0
                        }
                    }
                } catch (_: Exception) {}

                return ParsedScanDetails.Location(
                    rawValue = rawText,
                    format = formatName,
                    latitude = lat,
                    longitude = lng,
                    geoUri = fullUrl,
                    label = label.ifEmpty { "Google Maps Location" }
                )
            }

            // Video URL detection (direct extension or streaming platform)
            if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".mov") ||
                lower.endsWith(".webm") || lower.endsWith(".avi") || lower.endsWith(".3gp") ||
                lower.contains("youtube.com/watch") || lower.contains("youtu.be/") ||
                lower.contains("vimeo.com/") || lower.contains("tiktok.com/")
            ) {
                val title = if (lower.contains("youtu")) "YouTube Video" else "Video"
                val extractedFile = fullUrl.substringAfterLast("/").substringBefore("?")
                return ParsedScanDetails.MediaFile(
                    rawValue = rawText,
                    format = formatName,
                    mediaType = ParsedScanDetails.MediaType.VIDEO,
                    uriOrUrl = fullUrl,
                    title = title,
                    mimeType = "video/*",
                    isUrl = true,
                    fileName = extractedFile
                )
            }

            // Audio URL detection
            if (lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".m4a") ||
                lower.endsWith(".aac") || lower.endsWith(".ogg") || lower.endsWith(".flac") ||
                lower.contains("spotify.com/") || lower.contains("soundcloud.com/")
            ) {
                val title = if (lower.contains("spotify")) "Spotify Audio" else "Audio"
                val extractedFile = fullUrl.substringAfterLast("/").substringBefore("?")
                return ParsedScanDetails.MediaFile(
                    rawValue = rawText,
                    format = formatName,
                    mediaType = ParsedScanDetails.MediaType.AUDIO,
                    uriOrUrl = fullUrl,
                    title = title,
                    mimeType = "audio/*",
                    isUrl = true,
                    fileName = extractedFile
                )
            }

            // Image URL detection
            if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") ||
                lower.endsWith(".webp") || lower.endsWith(".gif") || lower.endsWith(".svg") || lower.endsWith(".bmp")
            ) {
                val extractedFile = fullUrl.substringAfterLast("/").substringBefore("?")
                return ParsedScanDetails.MediaFile(
                    rawValue = rawText,
                    format = formatName,
                    mediaType = ParsedScanDetails.MediaType.IMAGE,
                    uriOrUrl = fullUrl,
                    title = "Image",
                    mimeType = "image/*",
                    isUrl = true,
                    fileName = extractedFile
                )
            }

            // Document URL detection
            if (lower.endsWith(".pdf") || lower.endsWith(".doc") || lower.endsWith(".docx") ||
                lower.endsWith(".xls") || lower.endsWith(".xlsx") || lower.endsWith(".ppt") ||
                lower.endsWith(".pptx") || lower.endsWith(".zip") || lower.endsWith(".rar") ||
                lower.endsWith(".txt") || lower.endsWith(".csv")
            ) {
                val mime = when {
                    lower.endsWith(".pdf") -> "application/pdf"
                    lower.endsWith(".zip") || lower.endsWith(".rar") -> "application/zip"
                    lower.endsWith(".doc") || lower.endsWith(".docx") -> "application/msword"
                    else -> "*/*"
                }
                val extractedFile = fullUrl.substringAfterLast("/").substringBefore("?")
                return ParsedScanDetails.MediaFile(
                    rawValue = rawText,
                    format = formatName,
                    mediaType = ParsedScanDetails.MediaType.DOCUMENT,
                    uriOrUrl = fullUrl,
                    title = "Document",
                    mimeType = mime,
                    isUrl = true,
                    fileName = extractedFile
                )
            }

            return ParsedScanDetails.Website(
                rawValue = rawText,
                format = formatName,
                url = fullUrl,
                domain = extractDomain(fullUrl)
            )
        }

        // 7. Check if pure numeric barcode (8 to 14 digits) and format is Barcode
        if (formatName != "QR Code" && formatName != "Text") {
            return ParsedScanDetails.Barcode(
                rawValue = rawText,
                format = formatName,
                codeValue = rawText,
                barcodeFormatName = formatName
            )
        }

        // 8. Plain Text default
        return ParsedScanDetails.PlainText(
            rawValue = rawText,
            format = formatName,
            text = rawText
        )
    }

    fun toScanItem(details: ParsedScanDetails): ScanItem {
        return when (details) {
            is ParsedScanDetails.Website -> ScanItem(
                rawValue = details.rawValue,
                format = details.format,
                scanType = ScanType.WEBSITE,
                title = details.domain.ifEmpty { "Website" },
                subtitle = details.url
            )
            is ParsedScanDetails.PlainText -> ScanItem(
                rawValue = details.rawValue,
                format = details.format,
                scanType = ScanType.TEXT,
                title = details.text.take(35).replace("\n", " ").trim(),
                subtitle = "Text Note"
            )
            is ParsedScanDetails.Phone -> {
                val displayPhone = AppActionsHelper.formatPhoneForDisplay(details.phoneNumber)
                ScanItem(
                    rawValue = details.rawValue,
                    format = details.format,
                    scanType = ScanType.PHONE,
                    title = displayPhone.ifEmpty { details.phoneNumber },
                    subtitle = "Phone Call"
                )
            }
            is ParsedScanDetails.Email -> ScanItem(
                rawValue = details.rawValue,
                format = details.format,
                scanType = ScanType.EMAIL,
                title = details.address,
                subtitle = if (details.subject.isNotBlank()) details.subject.take(35) else "Email Message"
            )
            is ParsedScanDetails.Wifi -> {
                val secTag = details.encryptionType.ifBlank {
                    if (details.password.isNotEmpty()) "WPA/WPA2" else "Open Network"
                }
                ScanItem(
                    rawValue = details.rawValue,
                    format = details.format,
                    scanType = ScanType.WIFI,
                    title = details.ssid.ifEmpty { "Wi-Fi Network" },
                    subtitle = secTag
                )
            }
            is ParsedScanDetails.Location -> {
                val locTitle = when {
                    details.label.isNotEmpty() -> details.label
                    details.latitude != 0.0 || details.longitude != 0.0 ->
                        "Location (${String.format(Locale.US, "%.4f, %.4f", details.latitude, details.longitude)})"
                    else -> "Map Location"
                }
                val locLink = if (details.rawValue.startsWith("http://") || details.rawValue.startsWith("https://")) {
                    details.rawValue
                } else if (details.latitude != 0.0 || details.longitude != 0.0) {
                    "https://maps.google.com/?q=${details.latitude},${details.longitude}"
                } else {
                    "https://maps.google.com/?q=${Uri.encode(locTitle)}"
                }
                ScanItem(
                    rawValue = details.rawValue,
                    format = details.format,
                    scanType = ScanType.LOCATION,
                    title = locTitle,
                    subtitle = locLink
                )
            }
            is ParsedScanDetails.Contact -> ScanItem(
                rawValue = details.rawValue,
                format = details.format,
                scanType = ScanType.CONTACT,
                title = details.name.ifEmpty { "Contact" },
                subtitle = listOfNotNull(details.phone.ifEmpty { null }, details.email.ifEmpty { null }).firstOrNull() ?: "Contact Card"
            )
            is ParsedScanDetails.Barcode -> ScanItem(
                rawValue = details.rawValue,
                format = details.format,
                scanType = ScanType.BARCODE,
                title = details.codeValue,
                subtitle = details.barcodeFormatName
            )
            is ParsedScanDetails.MediaFile -> {
                val scanType = when (details.mediaType) {
                    ParsedScanDetails.MediaType.VIDEO -> ScanType.VIDEO
                    ParsedScanDetails.MediaType.AUDIO -> ScanType.AUDIO
                    ParsedScanDetails.MediaType.IMAGE -> ScanType.IMAGE
                    ParsedScanDetails.MediaType.DOCUMENT -> ScanType.FILE
                }
                val title = if (details.mediaType == ParsedScanDetails.MediaType.DOCUMENT) {
                    details.fileName.ifBlank { details.title.ifBlank { "Document" } }
                } else {
                    details.title.ifEmpty { details.mediaType.label }
                }
                val sub = if (details.mediaType == ParsedScanDetails.MediaType.DOCUMENT) {
                    if (details.notes.isNotBlank() && !details.notes.equals(title, ignoreCase = true)) {
                        details.notes.take(60)
                    } else if (details.isUrl && details.uriOrUrl.isNotBlank()) {
                        details.uriOrUrl.take(60)
                    } else {
                        "Document File"
                    }
                } else {
                    if (details.fileName.isNotBlank()) details.fileName.take(35) else details.mediaType.label
                }
                ScanItem(
                    rawValue = details.rawValue,
                    format = details.format,
                    scanType = scanType,
                    title = title,
                    subtitle = sub
                )
            }
            is ParsedScanDetails.WhatsApp -> {
                val displayPhone = AppActionsHelper.formatPhoneForDisplay(details.phoneNumber)
                val phone = if (displayPhone.isNotEmpty()) displayPhone else details.phoneNumber
                ScanItem(
                    rawValue = details.rawValue,
                    format = details.format,
                    scanType = ScanType.WHATSAPP,
                    title = phone.ifBlank { "WhatsApp Chat" },
                    subtitle = "WhatsApp"
                )
            }
        }
    }

    fun extractDomain(url: String): String {
        return try {
            val uri = URI(if (!url.startsWith("http://") && !url.startsWith("https://")) "https://$url" else url)
            val host = uri.host ?: ""
            if (host.startsWith("www.")) host.substring(4) else host
        } catch (_: Exception) {
            url.substringBefore("/").substringBefore("?")
        }
    }

    private fun isLikelyUrl(text: String): Boolean {
        if (text.startsWith("http://", ignoreCase = true) || text.startsWith("https://", ignoreCase = true)) {
            return true
        }
        val domainRegex = Regex("^[a-zA-Z0-9-]+\\.[a-zA-Z]{2,}(/.*)?$")
        return domainRegex.matches(text)
    }

    private fun extractField(content: String, prefix: String): String {
        val startIndex = content.indexOf(prefix, ignoreCase = true)
        if (startIndex == -1) return ""
        val valueStart = startIndex + prefix.length
        val endIndex = content.indexOf(';', valueStart)
        return if (endIndex != -1) {
            content.substring(valueStart, endIndex)
        } else {
            content.substring(valueStart)
        }.replace("\\;", ";").replace("\\:", ":")
    }

    private fun extractVCardField(content: String, prefix: String): String {
        val lines = content.lines()
        for (line in lines) {
            val cleanLine = line.trim()
            if (cleanLine.startsWith(prefix, ignoreCase = true)) {
                val colonIdx = cleanLine.indexOf(':')
                if (colonIdx != -1 && colonIdx < cleanLine.length - 1) {
                    return cleanLine.substring(colonIdx + 1).trim()
                }
            }
        }
        return ""
    }

    private fun parseMediaUriScheme(
        rawText: String,
        formatName: String,
        schemePrefix: String,
        mediaType: ParsedScanDetails.MediaType
    ): ParsedScanDetails.MediaFile {
        val payload = rawText.trim().substring(schemePrefix.length).trim()
        val pathPart = if (payload.contains("?")) payload.substringBefore("?") else payload
        val queryPart = if (payload.contains("?")) payload.substringAfter("?") else ""

        var fileName = Uri.decode(pathPart).trim()
        var notes = ""
        var url = ""

        if (queryPart.isNotEmpty()) {
            val params = queryPart.split("&").mapNotNull {
                val parts = it.split("=", limit = 2)
                if (parts.isNotEmpty()) parts[0].lowercase(Locale.ROOT) to (parts.getOrNull(1) ?: "") else null
            }.toMap()

            url = Uri.decode(params["url"] ?: params["link"] ?: "").trim()
            notes = Uri.decode(params["notes"] ?: params["info"] ?: params["caption"] ?: params["desc"] ?: "").trim()
            if (fileName.isBlank()) {
                fileName = Uri.decode(params["file"] ?: params["name"] ?: params["title"] ?: "").trim()
            }
        }

        val isUrl = url.isNotBlank() || fileName.startsWith("http://", ignoreCase = true) || fileName.startsWith("https://", ignoreCase = true)
        val finalUrl = if (url.isNotBlank()) url else if (isUrl) fileName else ""
        val finalFileName = if (!isUrl) fileName else ""

        val defaultTitle = when (mediaType) {
            ParsedScanDetails.MediaType.VIDEO -> "Video"
            ParsedScanDetails.MediaType.AUDIO -> "Audio"
            ParsedScanDetails.MediaType.IMAGE -> "Image"
            ParsedScanDetails.MediaType.DOCUMENT -> "Document"
        }
        val defaultMime = when (mediaType) {
            ParsedScanDetails.MediaType.VIDEO -> "video/*"
            ParsedScanDetails.MediaType.AUDIO -> "audio/*"
            ParsedScanDetails.MediaType.IMAGE -> "image/*"
            ParsedScanDetails.MediaType.DOCUMENT -> "application/pdf"
        }

        val displayTitle = if (mediaType == ParsedScanDetails.MediaType.DOCUMENT) {
            if (finalFileName.isNotBlank()) finalFileName else defaultTitle
        } else {
            if (notes.isNotBlank()) notes else if (finalFileName.isNotBlank()) finalFileName else defaultTitle
        }

        return ParsedScanDetails.MediaFile(
            rawValue = rawText,
            format = formatName,
            mediaType = mediaType,
            uriOrUrl = if (isUrl) finalUrl else finalFileName,
            title = displayTitle,
            mimeType = defaultMime,
            notes = notes,
            isUrl = isUrl,
            fileName = finalFileName,
            localFilePath = if (!isUrl && finalFileName.isNotBlank()) finalFileName else null
        )
    }
}
