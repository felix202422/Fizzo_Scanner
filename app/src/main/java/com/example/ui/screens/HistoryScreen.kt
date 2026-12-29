package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScanItem
import com.example.service.AppActionsHelper
import com.example.ui.components.ScanItemRow
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FizzoBlue
import com.example.ui.theme.LocalExtraFizzoColors
import com.example.ui.viewmodel.HistorySortOrder
import java.util.Calendar

enum class HistoryType(val icon: ImageVector) {
    SCANNED(Icons.Outlined.QrCodeScanner),
    CREATED(Icons.Outlined.QrCode2);

    fun getLabel(strings: AppStrings): String = when (this) {
        SCANNED -> strings.tabScanned
        CREATED -> strings.tabCreated
    }
}

enum class HistoryTimeFilter {
    ALL,
    TODAY,
    YESTERDAY,
    THIS_WEEK,
    THIS_MONTH,
    OLDER;

    fun getLabel(strings: AppStrings): String = when (this) {
        ALL -> strings.timeAll
        TODAY -> strings.timeToday
        YESTERDAY -> strings.timeYesterday
        THIS_WEEK -> strings.timeThisWeek
        THIS_MONTH -> strings.timeThisMonth
        OLDER -> strings.timeOlder
    }
}

private fun categorizeTimestamp(timestamp: Long): HistoryTimeFilter {
    val now = Calendar.getInstance()
    val cal = Calendar.getInstance().apply { timeInMillis = timestamp }

    val isSameYear = now.get(Calendar.YEAR) == cal.get(Calendar.YEAR)
    val dayDiff = if (isSameYear) {
        now.get(Calendar.DAY_OF_YEAR) - cal.get(Calendar.DAY_OF_YEAR)
    } else {
        val diffMillis = now.timeInMillis - timestamp
        (diffMillis / (1000L * 60 * 60 * 24)).toInt()
    }

    return when {
        dayDiff == 0 -> HistoryTimeFilter.TODAY
        dayDiff == 1 -> HistoryTimeFilter.YESTERDAY
        dayDiff in 2..7 -> HistoryTimeFilter.THIS_WEEK
        dayDiff in 8..30 -> HistoryTimeFilter.THIS_MONTH
        else -> HistoryTimeFilter.OLDER
    }
}

@Composable
fun HistoryScreen(
    scans: List<ScanItem>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortOrder: HistorySortOrder,
    onToggleSortOrder: () -> Unit,
    onItemClick: (ScanItem) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onStartScan: () -> Unit,
    onCreateQr: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current
    var showClearDialog by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf(HistoryType.SCANNED) }
    var selectedTimeFilter by remember { mutableStateOf(HistoryTimeFilter.ALL) }

    val scannedItems = remember(scans) {
        scans.filter { !it.isCreated && !it.metadataExtra.equals("CREATED", ignoreCase = true) }
    }
    val createdItems = remember(scans) {
        scans.filter { it.isCreated || it.metadataExtra.equals("CREATED", ignoreCase = true) }
    }

    val currentItems = when (selectedType) {
        HistoryType.SCANNED -> scannedItems
        HistoryType.CREATED -> createdItems
    }

    // Filter by Time
    val filteredByTimeItems = remember(currentItems, selectedTimeFilter) {
        if (selectedTimeFilter == HistoryTimeFilter.ALL) {
            currentItems
        } else {
            currentItems.filter { categorizeTimestamp(it.timestamp) == selectedTimeFilter }
        }
    }

    // Counts per time bucket
    val timeFilterCounts = remember(currentItems) {
        val map = mutableMapOf<HistoryTimeFilter, Int>()
        map[HistoryTimeFilter.ALL] = currentItems.size
        HistoryTimeFilter.entries.filter { it != HistoryTimeFilter.ALL }.forEach { filter ->
            map[filter] = currentItems.count { categorizeTimestamp(it.timestamp) == filter }
        }
        map
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = {
                Text(
                    text = strings.clearHistoryConfirmTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = extraColors.textPrimary
                )
            },
            text = {
                Text(
                    text = strings.clearHistoryConfirmMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extraColors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearAllHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = extraColors.error)
                ) {
                    Text(strings.clearAll)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel, color = extraColors.textSecondary)
                }
            },
            containerColor = extraColors.cardBackground
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Unified Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extraColors.border.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = if (onNavigateBack != null) 8.dp else 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (onNavigateBack != null) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("history_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.back,
                                tint = extraColors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Column {
                        Text(
                            text = strings.historyTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = extraColors.textPrimary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Export CSV Button
                    if (scans.isNotEmpty()) {
                        IconButton(
                            onClick = { AppActionsHelper.exportScansToCsv(context, scans) },
                            modifier = Modifier.testTag("history_export_csv_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = strings.export,
                                tint = extraColors.textSecondary
                            )
                        }
                    }

                    // Sort Toggle
                    IconButton(
                        onClick = onToggleSortOrder,
                        modifier = Modifier.testTag("history_sort_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapVert,
                            contentDescription = "Sort",
                            tint = if (sortOrder == HistorySortOrder.OLDEST_FIRST) FizzoBlue else extraColors.textSecondary
                        )
                    }

                    // Clear All Button
                    if (scans.isNotEmpty() || searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("history_clear_all_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = strings.clearAll,
                                tint = extraColors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Two-Type History Selector (Scanned / Created)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, extraColors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HistoryType.entries.forEach { type ->
                    val isSelected = selectedType == type
                    val count = when (type) {
                        HistoryType.SCANNED -> scannedItems.size
                        HistoryType.CREATED -> createdItems.size
                    }

                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) FizzoBlue else Color.Transparent,
                        animationSpec = tween(150),
                        label = "tab_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White else extraColors.textSecondary,
                        animationSpec = tween(150),
                        label = "tab_content_color"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bgColor)
                            .clickable {
                                selectedType = type
                                selectedTimeFilter = HistoryTimeFilter.ALL
                            }
                            .padding(vertical = 10.dp)
                            .testTag("history_tab_${type.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = type.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = type.getLabel(strings),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor
                            )
                            if (count > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White.copy(alpha = 0.25f) else extraColors.border)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = contentColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search Input Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = when (selectedType) {
                        HistoryType.SCANNED -> strings.searchScannedPlaceholder
                        HistoryType.CREATED -> strings.searchCreatedPlaceholder
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = extraColors.textSecondary
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = extraColors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "Clear search",
                            tint = extraColors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FizzoBlue,
                unfocusedBorderColor = extraColors.border,
                focusedContainerColor = extraColors.cardBackground,
                unfocusedContainerColor = extraColors.cardBackground,
                focusedTextColor = extraColors.textPrimary,
                unfocusedTextColor = extraColors.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
                .testTag("history_search_input")
        )

        // Time Filters Row (Today, Yesterday, This Week, This Month, Older)
        if (currentItems.isNotEmpty() || searchQuery.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HistoryTimeFilter.entries) { filter ->
                    val isSelected = selectedTimeFilter == filter
                    val count = timeFilterCounts[filter] ?: 0

                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedTimeFilter = filter },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = filter.getLabel(strings),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                if (count > 0 && filter != HistoryTimeFilter.ALL) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "($count)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        },
                        leadingIcon = if (filter == HistoryTimeFilter.TODAY || filter == HistoryTimeFilter.YESTERDAY) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FizzoBlue,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = extraColors.cardBackground,
                            labelColor = extraColors.textPrimary,
                            iconColor = extraColors.textSecondary
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) FizzoBlue else extraColors.border
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("history_time_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // List Content or Empty States
        if (currentItems.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp)
            ) {
                if (searchQuery.isNotEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SearchOff,
                            contentDescription = null,
                            tint = extraColors.textSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = strings.noMatchingItems,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = extraColors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.noHistoryMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = extraColors.textSecondary
                        )
                    }
                } else {
                    when (selectedType) {
                        HistoryType.SCANNED -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(FizzoBlue.copy(alpha = 0.1f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CenterFocusStrong,
                                        contentDescription = null,
                                        tint = FizzoBlue,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = strings.noScannedYet,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = extraColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.noScannedSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extraColors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = onStartScan,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FizzoBlue),
                                    modifier = Modifier.testTag("history_empty_start_scan")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCodeScanner,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.startScanning)
                                }
                            }
                        }
                        HistoryType.CREATED -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(FizzoBlue.copy(alpha = 0.1f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCode2,
                                        contentDescription = null,
                                        tint = FizzoBlue,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = strings.noCreatedYet,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = extraColors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.noCreatedSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extraColors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = onCreateQr,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FizzoBlue),
                                    modifier = Modifier.testTag("history_empty_create_qr")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCode2,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.createQrCode)
                                }
                            }
                        }
                    }
                }
            }
        } else if (filteredByTimeItems.isEmpty()) {
            // Empty state for specific time filter
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = extraColors.textSecondary.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "${strings.noItemsFor} ${selectedTimeFilter.getLabel(strings)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = extraColors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.noTimeframeItemsFound,
                        style = MaterialTheme.typography.bodyMedium,
                        color = extraColors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { selectedTimeFilter = HistoryTimeFilter.ALL },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FizzoBlue)
                    ) {
                        Text(strings.showAllTime)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = filteredByTimeItems,
                    key = { it.id }
                ) { item ->
                    ScanItemRow(
                        item = item,
                        onClick = { onItemClick(item) },
                        onDelete = { onDeleteItem(item.id) }
                    )
                }
            }
        }
    }
}
