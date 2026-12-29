package com.example.data.model

sealed interface ParsedScanDetails {
    val rawValue: String
    val format: String

    data class Website(
        override val rawValue: String,
        override val format: String,
        val url: String,
        val domain: String
    ) : ParsedScanDetails

    data class PlainText(
        override val rawValue: String,
        override val format: String,
        val text: String
    ) : ParsedScanDetails

    data class Phone(
        override val rawValue: String,
        override val format: String,
        val phoneNumber: String
    ) : ParsedScanDetails

    data class Email(
        override val rawValue: String,
        override val format: String,
        val address: String,
        val subject: String = "",
        val body: String = ""
    ) : ParsedScanDetails

    data class Wifi(
        override val rawValue: String,
        override val format: String,
        val ssid: String,
        val password: String,
        val encryptionType: String,
        val isHidden: Boolean = false
    ) : ParsedScanDetails

    data class Location(
        override val rawValue: String,
        override val format: String,
        val latitude: Double,
        val longitude: Double,
        val geoUri: String,
        val label: String = ""
    ) : ParsedScanDetails

    data class Contact(
        override val rawValue: String,
        override val format: String,
        val name: String,
        val phone: String = "",
        val email: String = "",
        val organization: String = "",
        val address: String = "",
        val url: String = ""
    ) : ParsedScanDetails

    data class Barcode(
        override val rawValue: String,
        override val format: String,
        val codeValue: String,
        val barcodeFormatName: String
    ) : ParsedScanDetails

    enum class MediaType(val label: String) {
        VIDEO("Video"),
        AUDIO("Audio"),
        IMAGE("Image"),
        DOCUMENT("Document")
    }

    data class MediaFile(
        override val rawValue: String,
        override val format: String,
        val mediaType: MediaType,
        val uriOrUrl: String,
        val title: String = "",
        val mimeType: String = "*/*",
        val notes: String = "",
        val isUrl: Boolean = false,
        val fileName: String = "",
        val localFilePath: String? = null
    ) : ParsedScanDetails

    data class WhatsApp(
        override val rawValue: String,
        override val format: String,
        val phoneNumber: String,
        val message: String = ""
    ) : ParsedScanDetails
}
