package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.ParsedScanDetails
import com.example.data.model.ScanItem
import com.example.data.preferences.AppSettings
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.ScanRepository
import com.example.service.AppActionsHelper
import com.example.service.FeedbackHelper
import com.example.service.GalleryScanHelper
import com.example.service.ResultParser
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistorySortOrder {
    NEWEST_FIRST,
    OLDEST_FIRST
}

sealed interface GalleryScanState {
    data object Idle : GalleryScanState
    data object Scanning : GalleryScanState
    data class Success(val parsedDetails: ParsedScanDetails, val scanItem: ScanItem) : GalleryScanState
    data class NotFound(val message: String = "No QR code or barcode found.\nTry another image.") : GalleryScanState
    data class Error(val message: String) : GalleryScanState
}

class ScanViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val repository = ScanRepository(db.scanDao())
    private val settingsRepo = SettingsRepository(application)
    private val feedbackHelper = FeedbackHelper(application)

    val settings: StateFlow<AppSettings> = settingsRepo.settings

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(HistorySortOrder.NEWEST_FIRST)
    val sortOrder: StateFlow<HistorySortOrder> = _sortOrder.asStateFlow()

    val recentScans: StateFlow<List<ScanItem>> = repository.recentScans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyScans: StateFlow<List<ScanItem>> = combine(
        _searchQuery,
        _sortOrder
    ) { query, order ->
        Pair(query, order)
    }.flatMapLatest { (query, order) ->
        if (query.isNotBlank()) {
            repository.search(query.trim())
        } else {
            when (order) {
                HistorySortOrder.NEWEST_FIRST -> repository.allScans
                HistorySortOrder.OLDEST_FIRST -> repository.allScansOldestFirst
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active scan result for ResultScreen
    private val _currentResult = MutableStateFlow<Pair<ParsedScanDetails, ScanItem?>?>(null)
    val currentResult: StateFlow<Pair<ParsedScanDetails, ScanItem?>?> = _currentResult.asStateFlow()

    // Gallery scanning state
    private val _galleryScanState = MutableStateFlow<GalleryScanState>(GalleryScanState.Idle)
    val galleryScanState: StateFlow<GalleryScanState> = _galleryScanState.asStateFlow()

    fun onBarcodeScanned(barcode: Barcode, onNavigateToResult: () -> Unit) {
        val parsedDetails = ResultParser.parseBarcode(barcode)
        handleParsedResult(parsedDetails, onNavigateToResult)
    }

    fun onRawStringScanned(raw: String, formatName: String = "QR Code", onNavigateToResult: () -> Unit) {
        val parsedDetails = ResultParser.parseRawString(raw, formatName)
        handleParsedResult(parsedDetails, onNavigateToResult)
    }

    private fun handleParsedResult(parsedDetails: ParsedScanDetails, onNavigateToResult: () -> Unit) {
        val currentSettings = settings.value

        if (currentSettings.scanSoundEnabled) {
            feedbackHelper.playBeep()
        }
        if (currentSettings.vibrationEnabled) {
            feedbackHelper.vibrate()
        }

        val scanItem = ResultParser.toScanItem(parsedDetails)

        viewModelScope.launch {
            val insertedId = if (currentSettings.saveHistory) {
                repository.insert(scanItem)
            } else {
                -1L
            }

            val itemWithId = if (insertedId > 0) scanItem.copy(id = insertedId) else scanItem
            _currentResult.value = Pair(parsedDetails, itemWithId)

            if (currentSettings.autoOpenUrls && parsedDetails is ParsedScanDetails.Website) {
                AppActionsHelper.openUrl(getApplication(), parsedDetails.url)
            }

            onNavigateToResult()
        }
    }

    fun openScanItemResult(item: ScanItem, onNavigateToResult: () -> Unit) {
        val parsedDetails = if (item.scanType == com.example.data.model.ScanType.WIFI) {
            val baseParsed = ResultParser.parseRawString(item.rawValue, item.format)
            if (baseParsed is ParsedScanDetails.Wifi) {
                val resolvedSec = when {
                    baseParsed.encryptionType.isNotBlank() && !baseParsed.encryptionType.equals("nopass", ignoreCase = true) -> baseParsed.encryptionType
                    item.subtitle.isNotBlank() && !item.subtitle.equals("Wi-Fi Network", ignoreCase = true) -> item.subtitle
                    baseParsed.password.isNotEmpty() -> "WPA/WPA2"
                    else -> "Open Network"
                }
                baseParsed.copy(encryptionType = resolvedSec)
            } else {
                ParsedScanDetails.Wifi(
                    rawValue = item.rawValue,
                    format = item.format,
                    ssid = item.title.ifBlank { "Wi-Fi Network" },
                    password = "",
                    encryptionType = item.subtitle.ifBlank { "WPA/WPA2" }
                )
            }
        } else {
            ResultParser.parseRawString(item.rawValue, item.format)
        }
        _currentResult.value = Pair(parsedDetails, item)
        onNavigateToResult()
    }

    fun openOverlayResult(
        scanId: Long,
        rawValue: String,
        format: String,
        onNavigateToResult: () -> Unit
    ) {
        viewModelScope.launch {
            val savedItem = if (scanId > 0L) repository.getScanById(scanId) else null
            if (savedItem != null) {
                openScanItemResult(savedItem, onNavigateToResult)
            } else if (rawValue.isNotBlank()) {
                val safeFormat = format.ifBlank { "QR Code" }
                val parsedDetails = ResultParser.parseRawString(rawValue, safeFormat)
                val transientItem = ResultParser.toScanItem(parsedDetails)
                _currentResult.value = Pair(parsedDetails, transientItem)
                onNavigateToResult()
            }
        }
    }

    fun scanGalleryImage(uri: Uri, onNavigateToResult: () -> Unit) {
        viewModelScope.launch {
            _galleryScanState.value = GalleryScanState.Scanning
            val result = GalleryScanHelper.scanImageUri(getApplication(), uri)
            result.onSuccess { barcodes ->
                val first = barcodes.firstOrNull { it.rawValue?.isNotBlank() == true }
                if (first != null) {
                    val parsed = ResultParser.parseBarcode(first)
                    val scanItem = ResultParser.toScanItem(parsed)

                    if (settings.value.scanSoundEnabled) feedbackHelper.playBeep()
                    if (settings.value.vibrationEnabled) feedbackHelper.vibrate()

                    val insertedId = if (settings.value.saveHistory) {
                        repository.insert(scanItem)
                    } else {
                        -1L
                    }
                    val finalItem = if (insertedId > 0) scanItem.copy(id = insertedId) else scanItem
                    _currentResult.value = Pair(parsed, finalItem)
                    _galleryScanState.value = GalleryScanState.Success(parsed, finalItem)
                    onNavigateToResult()
                } else {
                    _galleryScanState.value = GalleryScanState.NotFound()
                }
            }.onFailure { err ->
                _galleryScanState.value = GalleryScanState.Error(err.message ?: "Failed to process image")
            }
        }
    }

    fun resetGalleryState() {
        _galleryScanState.value = GalleryScanState.Idle
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(order: HistorySortOrder) {
        _sortOrder.value = order
    }

    fun deleteScanItem(id: Long) {
        viewModelScope.launch {
            repository.deleteById(id)
            if (_currentResult.value?.second?.id == id) {
                _currentResult.value = null
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun saveGeneratedQrToHistory(
        rawValue: String,
        title: String,
        scanType: com.example.data.model.ScanType,
        subtitle: String = "",
        onResult: ((isNew: Boolean, message: String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            if (rawValue.isBlank()) return@launch
            val existing = repository.getScanByRawValue(rawValue)
            if (existing != null) {
                val updated = existing.copy(
                    isCreated = true,
                    timestamp = System.currentTimeMillis(),
                    title = title.ifBlank { existing.title },
                    subtitle = subtitle.ifBlank { existing.subtitle },
                    scanType = scanType,
                    metadataExtra = "CREATED"
                )
                repository.insert(updated)
                onResult?.invoke(true, "QR code saved to history.")
                return@launch
            }
            val item = ScanItem(
                rawValue = rawValue,
                format = "QR Code",
                scanType = scanType,
                title = title,
                subtitle = subtitle,
                timestamp = System.currentTimeMillis(),
                metadataExtra = "CREATED",
                isCreated = true
            )
            repository.insert(item)
            onResult?.invoke(true, "QR code saved to history.")
        }
    }

    suspend fun isQrAlreadySaved(rawValue: String): Boolean {
        if (rawValue.isBlank()) return false
        return repository.getScanByRawValue(rawValue) != null
    }

    fun setScanSound(enabled: Boolean) = settingsRepo.setScanSound(enabled)
    fun setVibration(enabled: Boolean) = settingsRepo.setVibration(enabled)
    fun setAutoOpenUrls(enabled: Boolean) = settingsRepo.setAutoOpenUrls(enabled)
    fun setSaveHistory(enabled: Boolean) = settingsRepo.setSaveHistory(enabled)
    fun setThemeMode(mode: AppThemeMode) = settingsRepo.setThemeMode(mode)
    fun setLanguage(code: String) = settingsRepo.setLanguage(code)
    fun completeFirstLaunch(code: String) = settingsRepo.completeFirstLaunch(code)
    fun setHasSeenAppTour(seen: Boolean) = settingsRepo.setHasSeenAppTour(seen)

    override fun onCleared() {
        super.onCleared()
        feedbackHelper.release()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScanViewModel(application) as T
        }
    }
}
