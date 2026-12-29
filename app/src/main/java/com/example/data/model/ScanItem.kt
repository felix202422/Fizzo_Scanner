package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ScanType {
    WEBSITE,
    TEXT,
    PHONE,
    EMAIL,
    WIFI,
    LOCATION,
    CONTACT,
    BARCODE,
    VIDEO,
    AUDIO,
    IMAGE,
    FILE,
    WHATSAPP
}

@Entity(tableName = "scan_history")
data class ScanItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val rawValue: String,
    val format: String,
    val scanType: ScanType,
    val title: String,
    val subtitle: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val metadataExtra: String = "",
    val isCreated: Boolean = false
)
