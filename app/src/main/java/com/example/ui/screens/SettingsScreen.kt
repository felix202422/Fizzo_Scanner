package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.AppSettings
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.SupportedLanguages
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FizzoBlue
import com.example.ui.theme.LocalExtraFizzoColors

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSoundToggle: (Boolean) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onAutoOpenUrlsToggle: (Boolean) -> Unit,
    onSaveHistoryToggle: (Boolean) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onLanguageChange: (String) -> Unit = {},
    onClearHistory: () -> Unit,
    onExportCsv: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current

    var showClearDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }

    val currentLang = remember(settings.languageCode) {
        SupportedLanguages.getByCode(settings.languageCode)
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
                        onClearHistory()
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

    // Language Selector Dialog
    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguageCode = settings.languageCode,
            onLanguageSelected = { code ->
                onLanguageChange(code)
                showLanguageDialog = false
                Toast.makeText(
                    context,
                    "${strings.language}: ${SupportedLanguages.getByCode(code).name}",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { showLanguageDialog = false }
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = extraColors.textPrimary
                )
            }
        }

        // Body Settings Sections
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
        ) {
            // Section 1: Scanner Settings
            SectionHeader(title = strings.sectionScanner)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extraColors.cardBackground,
                border = BorderStroke(1.dp, extraColors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    SettingToggleRow(
                        title = strings.scanSoundTitle,
                        subtitle = strings.scanSoundSubtitle,
                        icon = Icons.Filled.VolumeUp,
                        checked = settings.scanSoundEnabled,
                        onCheckedChange = onSoundToggle,
                        tag = "setting_sound_toggle"
                    )

                    HorizontalDivider(color = extraColors.border)

                    SettingToggleRow(
                        title = strings.vibrationTitle,
                        subtitle = strings.vibrationSubtitle,
                        icon = Icons.Filled.Vibration,
                        checked = settings.vibrationEnabled,
                        onCheckedChange = onVibrationToggle,
                        tag = "setting_vibration_toggle"
                    )

                    HorizontalDivider(color = extraColors.border)

                    SettingToggleRow(
                        title = strings.autoOpenUrlsTitle,
                        subtitle = strings.autoOpenUrlsSubtitle,
                        icon = Icons.Filled.Link,
                        checked = settings.autoOpenUrls,
                        onCheckedChange = onAutoOpenUrlsToggle,
                        tag = "setting_auto_open_toggle"
                    )

                    HorizontalDivider(color = extraColors.border)

                    SettingToggleRow(
                        title = strings.saveHistoryTitle,
                        subtitle = strings.saveHistorySubtitle,
                        icon = Icons.Filled.History,
                        checked = settings.saveHistory,
                        onCheckedChange = onSaveHistoryToggle,
                        tag = "setting_save_history_toggle"
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 2: Preferences & Language
            SectionHeader(title = strings.sectionPreferences)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extraColors.cardBackground,
                border = BorderStroke(1.dp, extraColors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Language Setting Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLanguageDialog = true }
                            .padding(vertical = 4.dp)
                            .testTag("btn_select_language")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(FizzoBlue.copy(alpha = 0.12f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Language,
                                    contentDescription = null,
                                    tint = FizzoBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = strings.language,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extraColors.textPrimary
                                )
                                Text(
                                    text = if (currentLang.code.equals("SYSTEM", ignoreCase = true)) {
                                        "System Default"
                                    } else if (currentLang.nativeName.isNotBlank() && currentLang.nativeName != currentLang.name) {
                                        "${currentLang.flagEmoji} ${currentLang.name} (${currentLang.nativeName})"
                                    } else {
                                        "${currentLang.flagEmoji} ${currentLang.name}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extraColors.textSecondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Change language",
                            tint = extraColors.textSecondary
                        )
                    }

                    HorizontalDivider(
                        color = extraColors.border,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )

                    // Theme Mode Setting Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = FizzoBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = strings.themeMode,
                            style = MaterialTheme.typography.titleMedium,
                            color = extraColors.textPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val isSelected = settings.themeMode == mode
                            val modeIcon = when (mode) {
                                AppThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                AppThemeMode.DARK -> Icons.Filled.DarkMode
                            }
                            val modeLabel = when (mode) {
                                AppThemeMode.SYSTEM -> strings.themeSystem
                                AppThemeMode.LIGHT -> strings.themeLight
                                AppThemeMode.DARK -> strings.themeDark
                            }

                            FilterChip(
                                selected = isSelected,
                                onClick = { onThemeModeChange(mode) },
                                label = {
                                    Text(
                                        text = modeLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = modeIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FizzoBlue,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = extraColors.textPrimary,
                                    iconColor = extraColors.textSecondary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_chip_${mode.name}")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 3: Data Management
            SectionHeader(title = strings.sectionData)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extraColors.cardBackground,
                border = BorderStroke(1.dp, extraColors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (onExportCsv != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(FizzoBlue.copy(alpha = 0.12f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = null,
                                        tint = FizzoBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = strings.exportHistoryCsv,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = extraColors.textPrimary
                                    )
                                    Text(
                                        text = strings.exportHistorySubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extraColors.textSecondary
                                    )
                                }
                            }

                            Button(
                                onClick = onExportCsv,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FizzoBlue.copy(alpha = 0.15f),
                                    contentColor = FizzoBlue
                                ),
                                modifier = Modifier.testTag("btn_export_history_settings")
                            ) {
                                Text(strings.export)
                            }
                        }

                        HorizontalDivider(
                            color = extraColors.border,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(extraColors.error.copy(alpha = 0.1f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = null,
                                    tint = extraColors.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = strings.clearHistory,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extraColors.textPrimary
                                )
                                Text(
                                    text = strings.clearHistorySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extraColors.textSecondary
                                )
                            }
                        }

                        Button(
                            onClick = { showClearDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extraColors.error.copy(alpha = 0.15f),
                                contentColor = extraColors.error
                            ),
                            modifier = Modifier.testTag("btn_clear_history_settings")
                        ) {
                            Text(strings.clear)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 4: Help & Feedback
            SectionHeader(title = strings.sectionHelpFeedback)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extraColors.cardBackground,
                border = BorderStroke(1.dp, extraColors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Send Feedback Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:felixhaule24@gmail.com")
                                    putExtra(Intent.EXTRA_SUBJECT, "[Fizzo Scanner] Feedback")
                                }
                                try {
                                    context.startActivity(Intent.createChooser(emailIntent, "Send Feedback"))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Email: felixhaule24@gmail.com", Toast.LENGTH_LONG).show()
                                }
                            }
                            .padding(vertical = 6.dp)
                            .testTag("btn_send_feedback")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(FizzoBlue.copy(alpha = 0.12f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Feedback,
                                    contentDescription = null,
                                    tint = FizzoBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = strings.sendFeedback,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extraColors.textPrimary
                                )
                                Text(
                                    text = strings.sendFeedbackSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extraColors.textSecondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = extraColors.textSecondary
                        )
                    }

                    HorizontalDivider(
                        color = extraColors.border,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )

                    // Contact Support Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:felixhaule24@gmail.com")
                                    putExtra(Intent.EXTRA_SUBJECT, "[Fizzo Scanner] Support Request")
                                }
                                try {
                                    context.startActivity(Intent.createChooser(emailIntent, "Contact Support"))
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Email: felixhaule24@gmail.com", Toast.LENGTH_LONG).show()
                                }
                            }
                            .padding(vertical = 6.dp)
                            .testTag("btn_contact_support")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(FizzoBlue.copy(alpha = 0.12f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Email,
                                    contentDescription = null,
                                    tint = FizzoBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = strings.contactSupport,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extraColors.textPrimary
                                )
                                Text(
                                    text = strings.contactSupportSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extraColors.textSecondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = extraColors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 5: About & Branding
            SectionHeader(title = strings.sectionAbout)

            Surface(
                shape = RoundedCornerShape(16.dp),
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FizzoBlue.copy(alpha = 0.12f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = null,
                            tint = FizzoBlue,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Fizzo_Scanner",
                        style = MaterialTheme.typography.titleLarge,
                        color = extraColors.textPrimary
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Scan.Create.Connect",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extraColors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "${strings.version} 1.0.0",
                        style = MaterialTheme.typography.labelSmall,
                        color = FizzoBlue
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "© 2026 Fizzo. All rights reserved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extraColors.textSecondary.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LanguagePickerDialog(
    currentLanguageCode: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }

    val filteredLanguages = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            SupportedLanguages.list
        } else {
            val q = searchQuery.trim().lowercase()
            SupportedLanguages.list.filter {
                it.name.lowercase().contains(q) ||
                        it.nativeName.lowercase().contains(q) ||
                        it.code.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.selectLanguage,
                        style = MaterialTheme.typography.titleLarge,
                        color = extraColors.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = strings.close,
                            tint = extraColors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchLanguagePlaceholder) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = extraColors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FizzoBlue,
                        unfocusedBorderColor = extraColors.border,
                        focusedContainerColor = extraColors.cardBackground,
                        unfocusedContainerColor = extraColors.cardBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filteredLanguages, key = { it.code }) { lang ->
                    val isSelected = lang.code.equals(currentLanguageCode, ignoreCase = true)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) FizzoBlue.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { onLanguageSelected(lang.code) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = lang.flagEmoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = lang.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) FizzoBlue else extraColors.textPrimary
                                )
                                if (lang.nativeName.isNotBlank()) {
                                    Text(
                                        text = lang.nativeName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extraColors.textSecondary
                                    )
                                }
                            }
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = FizzoBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        containerColor = extraColors.cardBackground,
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
private fun SectionHeader(title: String) {
    val extraColors = LocalExtraFizzoColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = extraColors.textSecondary,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    val extraColors = LocalExtraFizzoColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) FizzoBlue else extraColors.textSecondary,
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = extraColors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = extraColors.textSecondary
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = FizzoBlue,
                uncheckedThumbColor = extraColors.textSecondary,
                uncheckedTrackColor = extraColors.border
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
