package com.example.service

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.Country
import com.example.data.model.ParsedScanDetails
import com.example.data.model.ScanItem
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppActionsHelper {

    private val BLOCKED_SCHEMES = setOf(
        "javascript",
        "data",
        "file",
        "jar",
        "blob",
        "vbscript",
        "about"
    )

    private val SAFE_SCHEMES = setOf(
        "http",
        "https",
        "geo",
        "mailto",
        "tel",
        "sms",
        "smsto",
        "market"
    )

    /**
     * Inspects a given URL or text payload for dangerous injection vectors or prohibited schemes.
     */
    fun isSafeUrl(rawUrl: String): Boolean {
        if (rawUrl.isBlank()) return false
        val trimmed = rawUrl.trim()
        
        // Block control characters and CRLF injection attempts
        if (trimmed.any { it.isISOControl() }) return false

        val lower = trimmed.lowercase(Locale.ROOT)
        for (blocked in BLOCKED_SCHEMES) {
            if (lower.startsWith("$blocked:") || lower.startsWith("$blocked//")) {
                return false
            }
        }

        return try {
            val parsedUri = Uri.parse(trimmed)
            val scheme = parsedUri.scheme?.lowercase(Locale.ROOT)
            if (scheme == null) {
                // Treated as standard domain without scheme -> safe to prepend https://
                !trimmed.contains(" ")
            } else {
                SAFE_SCHEMES.contains(scheme)
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Sanitizes plain text by stripping illegal control characters and null bytes.
     */
    fun sanitizeText(text: String): String {
        return text.filter { !it.isISOControl() || it == '\n' || it == '\r' || it == '\t' }.trim()
    }

    fun copyToClipboard(context: Context, label: String, text: String, onCopied: (() -> Unit)? = null) {
        try {
            val sanitized = sanitizeText(text)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newPlainText(label, sanitized)
            clipboard?.setPrimaryClip(clip)
            val toastMsg = if (label.contains("Password", ignoreCase = true)) {
                "Wi-Fi password copied to clipboard"
            } else {
                "Copied to clipboard"
            }
            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
            onCopied?.invoke()
        } catch (_: Exception) {
            Toast.makeText(context, "Failed to copy", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareText(context: Context, text: String, title: String = "Share Scan Result") {
        try {
            val sanitized = sanitizeText(text)
            val sendIntent: Intent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, sanitized)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, title)
            shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(shareIntent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to share", Toast.LENGTH_SHORT).show()
        }
    }

    fun openUrl(context: Context, url: String) {
        try {
            val trimmed = url.trim()
            if (!isSafeUrl(trimmed)) {
                Toast.makeText(context, "Security Alert: Blocked unsafe or suspicious URL", Toast.LENGTH_LONG).show()
                return
            }

            val validatedUrl = if (!trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true)
            ) {
                "https://$trimmed"
            } else {
                trimmed
            }

            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(validatedUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: SecurityException) {
            Toast.makeText(context, "Action blocked by security policy", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, "No secure application found to open link", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Normalizes a phone number to always have a valid international '+' sign prefix
     * whether the user typed it with a country code (e.g. 255712345678 -> +255712345678),
     * with an exit code (e.g. 00255... -> +255...), or with a leading 0 / local digits.
     */
     fun formatValidInternationalPhone(phoneNumber: String): String {
        val trimmed = phoneNumber.trim()
        if (trimmed.isEmpty()) return ""

        // If already starts with '+', preserve '+' and retain only digits
        if (trimmed.startsWith("+")) {
            val digits = trimmed.substring(1).filter { it.isDigit() }
            return if (digits.isNotEmpty()) "+$digits" else ""
        }

        // If starts with '00' (international exit code), replace with '+'
        if (trimmed.startsWith("00") && trimmed.length > 4) {
            val digits = trimmed.substring(2).filter { it.isDigit() }
            return if (digits.isNotEmpty()) "+$digits" else ""
        }

        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return ""

        // Check against known country dial codes (longest dial codes first, e.g. +1242 before +1)
        val sortedCountries = Country.ALL_COUNTRIES.sortedByDescending { it.dialCode.length }
        for (country in sortedCountries) {
            val dialDigits = country.dialCode.removePrefix("+")
            if (digitsOnly.startsWith(dialDigits) && digitsOnly.length >= dialDigits.length + 6) {
                return "+$digitsOnly"
            }
        }

        // If local format starting with 0 (e.g. 0712345678 in Tanzania):
        val defaultDial = Country.getDefaultCountry().dialCode.removePrefix("+")
        if (digitsOnly.startsWith("0") && digitsOnly.length in 9..11) {
            return "+$defaultDial" + digitsOnly.substring(1)
        }

        // If standard 9 digits local subscriber number (e.g. 712345678):
        if (digitsOnly.length == 9) {
            return "+$defaultDial$digitsOnly"
        }

        // If international length (10 to 15 digits), add '+' prefix
        if (digitsOnly.length in 10..15) {
            return "+$digitsOnly"
        }

        return "+$digitsOnly"
    }

    /**
     * Formats an international phone number with visual spacing for high legibility (e.g. +255 712 345 678)
     */
    fun formatPhoneForDisplay(phoneNumber: String): String {
        val valid = formatValidInternationalPhone(phoneNumber)
        if (valid.isBlank()) return phoneNumber
        if (valid.startsWith("+")) {
            val digits = valid.substring(1)
            val sortedCountries = Country.ALL_COUNTRIES.sortedByDescending { it.dialCode.length }
            for (country in sortedCountries) {
                val dialDigits = country.dialCode.removePrefix("+")
                if (digits.startsWith(dialDigits)) {
                    val subscriber = digits.substring(dialDigits.length)
                    val grouped = subscriber.chunked(3).joinToString(" ")
                    return "+$dialDigits $grouped".trim()
                }
            }
        }
        return valid
    }

    fun dialPhone(context: Context, phoneNumber: String) {
        try {
            val valid = formatValidInternationalPhone(phoneNumber)
            val cleanPhone = if (valid.isNotBlank()) valid else phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
            if (cleanPhone.isBlank()) {
                Toast.makeText(context, "Invalid phone number", Toast.LENGTH_SHORT).show()
                return
            }
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No dialer application found", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendSms(context: Context, phoneNumber: String, message: String = "") {
        try {
            val valid = formatValidInternationalPhone(phoneNumber)
            val cleanPhone = if (valid.isNotBlank()) valid else phoneNumber.filter { it.isDigit() || it == '+' }
            val sanitizedMsg = sanitizeText(message)
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$cleanPhone")
                if (sanitizedMsg.isNotEmpty()) putExtra("sms_body", sanitizedMsg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No messaging application found", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWhatsApp(context: Context, phoneNumber: String, message: String = "") {
        try {
            val valid = formatValidInternationalPhone(phoneNumber)
            val digitsOnly = (if (valid.isNotEmpty()) valid else phoneNumber).filter { it.isDigit() }
            val sanitizedMsg = sanitizeText(message)
            val encodedMsg = Uri.encode(sanitizedMsg)

            // Direct WhatsApp intent preferred if app is installed
            if (digitsOnly.isNotEmpty()) {
                try {
                    val directIntent = Intent(Intent.ACTION_VIEW).apply {
                        data = Uri.parse("whatsapp://send?phone=$digitsOnly" + if (encodedMsg.isNotEmpty()) "&text=$encodedMsg" else "")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(directIntent)
                    return
                } catch (_: Exception) {
                    // Fallback to wa.me link
                }
            }

            val waUrl = if (digitsOnly.isNotEmpty()) {
                if (encodedMsg.isNotEmpty()) "https://wa.me/$digitsOnly?text=$encodedMsg" else "https://wa.me/$digitsOnly"
            } else if (encodedMsg.isNotEmpty()) {
                "https://wa.me/?text=$encodedMsg"
            } else {
                "https://wa.me"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open WhatsApp", Toast.LENGTH_SHORT).show()
        }
    }

    fun playVideo(context: Context, uriOrUrl: String, localFilePath: String? = null) {
        try {
            val resolvedFile = UploadedFileManager.getFile(context, localFilePath ?: uriOrUrl, "mp4")
            if (resolvedFile != null && resolvedFile.exists()) {
                UploadedFileManager.openFileDirectly(context, resolvedFile, "video/*")
                return
            }
            if (uriOrUrl.startsWith("content://", ignoreCase = true)) {
                val uri = Uri.parse(uriOrUrl)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "video/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Play Video"))
                return
            }
            if (isSafeUrl(uriOrUrl)) {
                openUrl(context, uriOrUrl)
            } else {
                Toast.makeText(context, "Video file not found or invalid link", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(context, "No video player available", Toast.LENGTH_SHORT).show()
        }
    }

    fun playAudio(context: Context, uriOrUrl: String, localFilePath: String? = null) {
        try {
            val resolvedFile = UploadedFileManager.getFile(context, localFilePath ?: uriOrUrl, "mp3")
            if (resolvedFile != null && resolvedFile.exists()) {
                UploadedFileManager.openFileDirectly(context, resolvedFile, "audio/*")
                return
            }
            if (uriOrUrl.startsWith("content://", ignoreCase = true)) {
                val uri = Uri.parse(uriOrUrl)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "audio/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Play Audio"))
                return
            }
            if (isSafeUrl(uriOrUrl)) {
                openUrl(context, uriOrUrl)
            } else {
                Toast.makeText(context, "Audio file not found or invalid link", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(context, "No audio player available", Toast.LENGTH_SHORT).show()
        }
    }

    fun openImage(context: Context, uriOrUrl: String, localFilePath: String? = null) {
        try {
            val resolvedFile = UploadedFileManager.getFile(context, localFilePath ?: uriOrUrl, "jpg")
            if (resolvedFile != null && resolvedFile.exists()) {
                UploadedFileManager.openFileDirectly(context, resolvedFile, "image/*")
                return
            }
            if (uriOrUrl.startsWith("content://", ignoreCase = true)) {
                val uri = Uri.parse(uriOrUrl)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "image/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "View Image"))
                return
            }
            if (isSafeUrl(uriOrUrl)) {
                openUrl(context, uriOrUrl)
            } else {
                Toast.makeText(context, "Image not found or invalid link", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(context, "No image viewer available", Toast.LENGTH_SHORT).show()
        }
    }

    fun openDocumentFile(context: Context, uriOrUrl: String, mimeType: String = "*/*", localFilePath: String? = null) {
        try {
            val resolvedFile = UploadedFileManager.getFile(context, localFilePath ?: uriOrUrl, "pdf")
            if (resolvedFile != null && resolvedFile.exists()) {
                UploadedFileManager.openFileDirectly(context, resolvedFile, mimeType)
                return
            }
            if (uriOrUrl.startsWith("content://", ignoreCase = true)) {
                val uri = Uri.parse(uriOrUrl)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mimeType)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Open Document"))
                return
            }
            if (isSafeUrl(uriOrUrl)) {
                openUrl(context, uriOrUrl)
            } else {
                Toast.makeText(context, "Document not found or invalid link", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(context, "No application found to open this document", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareMediaFile(context: Context, details: ParsedScanDetails.MediaFile) {
        if (!details.isUrl) {
            val defaultExt = when (details.mediaType) {
                ParsedScanDetails.MediaType.VIDEO -> "mp4"
                ParsedScanDetails.MediaType.AUDIO -> "mp3"
                ParsedScanDetails.MediaType.IMAGE -> "jpg"
                ParsedScanDetails.MediaType.DOCUMENT -> "pdf"
            }
            val target = details.localFilePath ?: details.fileName.ifBlank { details.uriOrUrl }
            val file = UploadedFileManager.getFile(context, target, defaultExt)
            if (file != null && file.exists()) {
                val shareTitle = when (details.mediaType) {
                    ParsedScanDetails.MediaType.DOCUMENT -> "Share Document"
                    ParsedScanDetails.MediaType.IMAGE -> "Share Image"
                    ParsedScanDetails.MediaType.VIDEO -> "Share Video"
                    ParsedScanDetails.MediaType.AUDIO -> "Share Audio"
                }
                UploadedFileManager.shareFileDirectly(context, file, details.mimeType, shareTitle)
                return
            }
        }
        val textToShare = if (details.isUrl) details.uriOrUrl else details.rawValue
        shareText(context, textToShare, "Share ${details.mediaType.label}")
    }

    fun sendEmail(context: Context, emailAddress: String, subject: String = "", body: String = "") {
        try {
            val sanitizedEmail = sanitizeText(emailAddress)
            val sanitizedSubject = sanitizeText(subject)
            val sanitizedBody = sanitizeText(body)
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(sanitizedEmail))
                if (sanitizedSubject.isNotEmpty()) putExtra(Intent.EXTRA_SUBJECT, sanitizedSubject)
                if (sanitizedBody.isNotEmpty()) putExtra(Intent.EXTRA_TEXT, sanitizedBody)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No email client found", Toast.LENGTH_SHORT).show()
        }
    }

    fun openMap(context: Context, latitude: Double, longitude: Double, label: String = "") {
        try {
            val hasCoords = !(latitude == 0.0 && longitude == 0.0)
            val safeLabel = sanitizeText(label)
            val uriStr = when {
                hasCoords && safeLabel.isNotEmpty() -> "geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(safeLabel)})"
                hasCoords -> "geo:$latitude,$longitude?q=$latitude,$longitude"
                safeLabel.isNotEmpty() -> "geo:0,0?q=${Uri.encode(safeLabel)}"
                else -> "geo:0,0"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
                setPackage("com.google.android.apps.maps")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                // Try without package constraint (any maps app)
                val generalIntent = Intent(Intent.ACTION_VIEW, Uri.parse(uriStr)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(generalIntent)
                } catch (_: Exception) {
                    // Fallback to Google Maps Web
                    val webQuery = if (hasCoords) "$latitude,$longitude" else safeLabel
                    openUrl(context, "https://www.google.com/maps/search/?api=1&query=${Uri.encode(webQuery)}")
                }
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open Google Maps", Toast.LENGTH_SHORT).show()
        }
    }

    fun openLocation(context: Context, details: ParsedScanDetails.Location) {
        if (details.rawValue.startsWith("http://", ignoreCase = true) || details.rawValue.startsWith("https://", ignoreCase = true)) {
            if (!isSafeUrl(details.rawValue)) {
                Toast.makeText(context, "Security Alert: Suspicious map URL blocked", Toast.LENGTH_SHORT).show()
                return
            }
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(details.rawValue)).apply {
                    setPackage("com.google.android.apps.maps")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(intent)
                } catch (_: Exception) {
                    openUrl(context, details.rawValue)
                }
            } catch (_: Exception) {
                openUrl(context, details.rawValue)
            }
        } else {
            openMap(context, details.latitude, details.longitude, details.label)
        }
    }

    fun searchBarcodeOnWeb(context: Context, barcodeValue: String) {
        try {
            val sanitized = sanitizeText(barcodeValue)
            val query = URLEncoder.encode(sanitized, "UTF-8")
            val searchUrl = "https://www.google.com/search?q=$query"
            openUrl(context, searchUrl)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to search web", Toast.LENGTH_SHORT).show()
        }
    }

    fun insertContact(context: Context, name: String, phone: String, email: String, org: String) {
        try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                if (name.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.NAME, sanitizeText(name))
                if (phone.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.PHONE, sanitizeText(phone))
                if (email.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.EMAIL, sanitizeText(email))
                if (org.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.COMPANY, sanitizeText(org))
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "No contacts app available", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Formats structured scan details into clear, human-readable multi-line text
     * instead of raw, compressed cryptic payloads (e.g. Wi-Fi SSID/Password/Security, Contact info, etc.)
     */
    fun formatReadableContent(details: ParsedScanDetails): String {
        return when (details) {
            is ParsedScanDetails.Wifi -> buildString {
                append("Network (SSID): ").append(details.ssid.ifBlank { "Unknown Network" })
                if (details.password.isNotEmpty()) {
                    append("\nPassword: ").append(details.password)
                }
                append("\nSecurity: ").append(details.encryptionType.ifBlank { if (details.password.isNotEmpty()) "WPA/WPA2" else "Open" })
                if (details.isHidden) {
                    append("\nHidden Network: Yes")
                }
            }
            is ParsedScanDetails.Contact -> buildString {
                append("Name: ").append(details.name)
                if (details.phone.isNotBlank()) append("\nPhone: ").append(details.phone)
                if (details.email.isNotBlank()) append("\nEmail: ").append(details.email)
                if (details.organization.isNotBlank()) append("\nOrganization: ").append(details.organization)
                if (details.address.isNotBlank()) append("\nAddress: ").append(details.address)
                if (details.url.isNotBlank()) append("\nWebsite: ").append(details.url)
            }
            is ParsedScanDetails.Location -> buildString {
                if (details.label.isNotBlank()) append("Place: ").append(details.label).append("\n")
                if (details.latitude != 0.0 || details.longitude != 0.0) {
                    append("Coordinates: ").append(details.latitude).append(", ").append(details.longitude).append("\n")
                }
                append("Google Maps: https://maps.google.com/?q=${details.latitude},${details.longitude}")
            }
            is ParsedScanDetails.WhatsApp -> buildString {
                append("WhatsApp: ").append(formatPhoneForDisplay(details.phoneNumber))
                if (details.message.isNotBlank()) {
                    append("\nMessage: ").append(details.message)
                }
            }
            is ParsedScanDetails.Email -> buildString {
                append("To: ").append(details.address)
                if (details.subject.isNotBlank()) append("\nSubject: ").append(details.subject)
                if (details.body.isNotBlank()) append("\nBody: ").append(details.body)
            }
            is ParsedScanDetails.Phone -> {
                "Phone: ${formatPhoneForDisplay(details.phoneNumber)}"
            }
            is ParsedScanDetails.Website -> details.url
            is ParsedScanDetails.Barcode -> buildString {
                append("Code: ").append(details.codeValue)
                append("\nFormat: ").append(details.barcodeFormatName)
            }
            is ParsedScanDetails.MediaFile -> buildString {
                if (details.mediaType == ParsedScanDetails.MediaType.DOCUMENT) {
                    val docName = details.fileName.ifBlank { details.title.ifBlank { "Document" } }
                    append("Document: ").append(docName)
                    if (details.notes.isNotBlank() && !details.notes.equals(docName, ignoreCase = true)) {
                        append("\nDescription: ").append(details.notes)
                    }
                    if (details.isUrl && details.uriOrUrl.isNotBlank() && !details.uriOrUrl.equals(docName, ignoreCase = true)) {
                        append("\nURL: ").append(details.uriOrUrl)
                    }
                } else {
                    if (details.title.isNotBlank()) append("Title: ").append(details.title).append("\n")
                    if (details.fileName.isNotBlank()) append("File: ").append(details.fileName).append("\n")
                    if (details.isUrl) append("URL: ").append(details.uriOrUrl)
                    else if (details.notes.isNotBlank()) append("Notes: ").append(details.notes)
                    else append(details.uriOrUrl)
                }
            }
            is ParsedScanDetails.PlainText -> details.text
        }
    }

    /**
     * Exports all scan items formatted into a structured CSV file with UTF-8 BOM encoding,
     * separate sections for SCANNED and CREATED records, with exactly the requested columns:
     * Category, Title, Content, Date, Timestamp, RecordID.
     */
    fun exportScansToCsv(context: Context, scans: List<ScanItem>, chooserTitle: String = "Share History CSV") {
        if (scans.isEmpty()) {
            Toast.makeText(context, "No history items to export", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val dateOnlyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val fullDateTimeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val fileDateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())

            val scannedItems = scans.filter { !it.isCreated && !it.metadataExtra.equals("CREATED", ignoreCase = true) }
            val createdItems = scans.filter { it.isCreated || it.metadataExtra.equals("CREATED", ignoreCase = true) }

            val csvBuilder = StringBuilder()
            
            // UTF-8 Byte Order Mark (BOM) for seamless UTF-8 detection across Excel, Google Sheets, Numbers, and Calc
            csvBuilder.append("\uFEFF")

            val columnCount = 6
            val headers = listOf(
                "Category",
                "Title",
                "Content",
                "Date",
                "Timestamp",
                "RecordID"
            )

            fun appendRow(cells: List<String>) {
                val paddedCells = if (cells.size < columnCount) {
                    cells + List(columnCount - cells.size) { "" }
                } else {
                    cells.take(columnCount)
                }
                csvBuilder.append(paddedCells.joinToString(",") { cell ->
                    if (cell.isEmpty()) "" else escapeCsvCell(cell)
                }).append("\r\n")
            }

            fun formatCategory(type: com.example.data.model.ScanType): String = when (type) {
                com.example.data.model.ScanType.WIFI -> "Wi-Fi"
                com.example.data.model.ScanType.WEBSITE -> "Website"
                com.example.data.model.ScanType.LOCATION -> "Location"
                com.example.data.model.ScanType.WHATSAPP -> "WhatsApp"
                com.example.data.model.ScanType.CONTACT -> "Contact"
                com.example.data.model.ScanType.PHONE -> "Phone"
                com.example.data.model.ScanType.EMAIL -> "Email"
                com.example.data.model.ScanType.TEXT -> "Text"
                com.example.data.model.ScanType.BARCODE -> "Barcode"
                com.example.data.model.ScanType.IMAGE -> "Image"
                com.example.data.model.ScanType.VIDEO -> "Video"
                com.example.data.model.ScanType.AUDIO -> "Audio"
                com.example.data.model.ScanType.FILE -> "Document"
            }

            val scannedCategoryCounts = mutableMapOf<String, Int>()
            val createdCategoryCounts = mutableMapOf<String, Int>()

            // ==========================================
            // SECTION 1: SCANNED
            // ==========================================
            appendRow(listOf("SECTION: SCANNED", "", "", "", "", ""))
            appendRow(headers)

            if (scannedItems.isEmpty()) {
                appendRow(listOf("No scanned records found", "", "", "", "", ""))
            } else {
                for (item in scannedItems) {
                    val itemDate = Date(item.timestamp)
                    val dateStr = dateOnlyFormat.format(itemDate)
                    val timestampStr = fullDateTimeFormat.format(itemDate)
                    val category = formatCategory(item.scanType)
                    val parsed = ResultParser.parseRawString(item.rawValue, item.format)
                    val readableContent = formatReadableContent(parsed)

                    scannedCategoryCounts[category] = (scannedCategoryCounts[category] ?: 0) + 1

                    appendRow(
                        listOf(
                            category,
                            item.title.ifBlank { category },
                            readableContent,
                            dateStr,
                            timestampStr,
                            item.id.toString()
                        )
                    )
                }
            }

            // Visual separation between the two sections
            appendRow(emptyList())

            // ==========================================
            // SECTION 2: CREATED
            // ==========================================
            appendRow(listOf("SECTION: CREATED", "", "", "", "", ""))
            appendRow(headers)

            if (createdItems.isEmpty()) {
                appendRow(listOf("No created records found", "", "", "", "", ""))
            } else {
                for (item in createdItems) {
                    val itemDate = Date(item.timestamp)
                    val dateStr = dateOnlyFormat.format(itemDate)
                    val timestampStr = fullDateTimeFormat.format(itemDate)
                    val category = formatCategory(item.scanType)
                    val parsed = ResultParser.parseRawString(item.rawValue, item.format)
                    val readableContent = formatReadableContent(parsed)

                    createdCategoryCounts[category] = (createdCategoryCounts[category] ?: 0) + 1

                    appendRow(
                        listOf(
                            category,
                            item.title.ifBlank { category },
                            readableContent,
                            dateStr,
                            timestampStr,
                            item.id.toString()
                        )
                    )
                }
            }

            val cachePath = File(context.cacheDir, "shared_files").apply { if (!exists()) mkdirs() }
            val fileName = "Fizzo_History_${fileDateFormat.format(Date())}.csv"
            val file = File(cachePath, fileName)
            file.writeText(csvBuilder.toString(), Charsets.UTF_8)

            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, file)

            // Summary text for the share intent
            val summaryLines = StringBuilder()
            summaryLines.append("📊 Fizzo Scanner & Studio Export (${scans.size} total items)\n")
            summaryLines.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
            summaryLines.append("Scanned Records: ${scannedItems.size}\n")
            scannedCategoryCounts.forEach { (cat, count) ->
                summaryLines.append("   • $cat: $count\n")
            }
            summaryLines.append("Created Records: ${createdItems.size}\n")
            createdCategoryCounts.forEach { (cat, count) ->
                summaryLines.append("   • $cat: $count\n")
            }
            summaryLines.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
            summaryLines.append("Sections: SCANNED & CREATED | Columns: Category, Title, Content, Date, Timestamp, RecordID")

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "Fizzo History Export (${scannedItems.size} Scanned | ${createdItems.size} Created)")
                putExtra(Intent.EXTRA_TEXT, summaryLines.toString())
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to export CSV: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun escapeCsvCell(raw: String): String {
        val sanitized = sanitizeText(raw)
        val escapedQuotes = sanitized.replace("\"", "\"\"")
        // Prevent CSV formula injection in spreadsheet applications (e.g. =, @, +, -) which cause #NAME? or formula errors
        val safeText = if (escapedQuotes.startsWith("=") || escapedQuotes.startsWith("@") ||
            (escapedQuotes.startsWith("+") && escapedQuotes.length > 1 && !escapedQuotes[1].isDigit()) ||
            (escapedQuotes.startsWith("-") && escapedQuotes.length > 1 && !escapedQuotes[1].isDigit())
        ) {
            "'$escapedQuotes"
        } else {
            escapedQuotes
        }
        return "\"$safeText\""
    }

    /**
     * Connects directly to a Wi-Fi network using Android's NetworkRequest API on Android 10+ (API 29+)
     * or opens Wi-Fi Settings with the password automatically copied to the clipboard.
     */
    fun connectToWifi(context: Context, wifi: ParsedScanDetails.Wifi) {
        if (wifi.ssid.isBlank()) {
            Toast.makeText(context, "Network name (SSID) is missing", Toast.LENGTH_SHORT).show()
            return
        }

        // Always copy the password to clipboard as a helpful fallback
        if (wifi.password.isNotEmpty()) {
            copyToClipboard(context, "Wi-Fi Password", wifi.password)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (connectivityManager != null) {
                try {
                    val specifierBuilder = WifiNetworkSpecifier.Builder()
                        .setSsid(wifi.ssid)

                    val enc = wifi.encryptionType.uppercase(Locale.ROOT)
                    if (wifi.password.isNotEmpty()) {
                        if (enc.contains("WPA3") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            specifierBuilder.setWpa3Passphrase(wifi.password)
                        } else {
                            specifierBuilder.setWpa2Passphrase(wifi.password)
                        }
                    }

                    if (wifi.isHidden) {
                        specifierBuilder.setIsHiddenSsid(true)
                    }

                    val request = NetworkRequest.Builder()
                        .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                        .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        .setNetworkSpecifier(specifierBuilder.build())
                        .build()

                    Toast.makeText(context, "Connecting to ${wifi.ssid}...", Toast.LENGTH_SHORT).show()

                    connectivityManager.requestNetwork(request, object : ConnectivityManager.NetworkCallback() {
                        override fun onAvailable(network: Network) {
                            super.onAvailable(network)
                            try {
                                connectivityManager.bindProcessToNetwork(network)
                            } catch (_: Exception) {}
                            Handler(Looper.getMainLooper()).post {
                                Toast.makeText(context, "Connected to ${wifi.ssid}", Toast.LENGTH_LONG).show()
                            }
                        }

                        override fun onUnavailable() {
                            super.onUnavailable()
                            Handler(Looper.getMainLooper()).post {
                                openWifiSettings(context, wifi)
                            }
                        }
                    })
                    return
                } catch (e: Exception) {
                    openWifiSettings(context, wifi)
                    return
                }
            }
        }

        // Fallback for pre-Q or when specifier fails
        openWifiSettings(context, wifi)
    }

    fun openWifiSettings(context: Context, wifi: ParsedScanDetails.Wifi) {
        try {
            val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            if (wifi.password.isNotEmpty()) {
                Toast.makeText(context, "Password copied to clipboard! Select '${wifi.ssid}' to connect", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "Select '${wifi.ssid}' to connect", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open Wi-Fi settings", Toast.LENGTH_SHORT).show()
        }
    }
}
