package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.service.AppActionsHelper
import com.example.ui.theme.StatusSuccess
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Country
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.FizzoBlue
import com.example.ui.theme.LocalExtraFizzoColors
import kotlinx.coroutines.launch

@Composable
fun PhoneInputWithCountryPicker(
    selectedCountry: Country,
    onCountryChange: (Country) -> Unit,
    phoneNumber: String,
    onPhoneNumberChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Phone Number",
    placeholder: String = "712 345 678",
    testTagPrefix: String = "phone",
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {}
) {
    val extraColors = LocalExtraFizzoColors.current
    var showPickerSheet by remember { mutableStateOf(false) }

    // Clean display of the number with country code without modifying user input
    val fullFormattedInternational = remember(selectedCountry, phoneNumber) {
        val trimmed = phoneNumber.trim()
        if (trimmed.isBlank()) ""
        else {
            if (trimmed.startsWith("+")) trimmed
            else "${selectedCountry.dialCode} $trimmed"
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Country Code Trigger / Scroll Button with National Flag
            Surface(
                onClick = { showPickerSheet = true },
                shape = RoundedCornerShape(14.dp),
                color = extraColors.cardBackground,
                border = BorderStroke(1.dp, extraColors.border),
                modifier = Modifier
                    .height(56.dp)
                    .testTag("${testTagPrefix}_country_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = selectedCountry.flagEmoji,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    Text(
                        text = selectedCountry.dialCode,
                        style = MaterialTheme.typography.bodyLarge,
                        color = extraColors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Select Country",
                        tint = extraColors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Local Phone Number Input Field - Full access, no auto-correction, no auto-country switching
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = onPhoneNumberChange,
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                placeholder = {
                    Text(
                        text = placeholder,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                maxLines = 1,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = imeAction
                ),
                keyboardActions = KeyboardActions(
                    onNext = { onImeAction() },
                    onDone = { onImeAction() }
                ),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (phoneNumber.isNotEmpty()) {
                            IconButton(onClick = { onPhoneNumberChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear phone number",
                                    tint = extraColors.textSecondary
                                )
                            }
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FizzoBlue,
                    unfocusedBorderColor = extraColors.border,
                    focusedTextColor = extraColors.textPrimary,
                    unfocusedTextColor = extraColors.textPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_phone_input")
            )
        }

        // Status Banner showing the combined country code and number
        if (fullFormattedInternational.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FizzoBlue.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, FizzoBlue.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Valid international number",
                        tint = StatusSuccess,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Number: $fullFormattedInternational",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = extraColors.textPrimary
                    )
                }
            }
        }
    }

    if (showPickerSheet) {
        CountryCodePickerModalSheet(
            currentSelected = selectedCountry,
            onCountrySelected = { country ->
                onCountryChange(country)
                showPickerSheet = false
            },
            onDismiss = { showPickerSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryCodePickerModalSheet(
    currentSelected: Country,
    onCountrySelected: (Country) -> Unit,
    onDismiss: () -> Unit
) {
    val extraColors = LocalExtraFizzoColors.current
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    val filteredCountries by remember(searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) {
                Country.ALL_COUNTRIES
            } else {
                Country.ALL_COUNTRIES.filter { country ->
                    country.name.lowercase().contains(q) ||
                            country.dialCode.replace("+", "").contains(q.replace("+", "")) ||
                            country.isoCode.lowercase().contains(q)
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = extraColors.cardBackground,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(top = 16.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Select Country",
                    style = MaterialTheme.typography.titleLarge,
                    color = extraColors.textPrimary,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = extraColors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Bar
            Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchCountryPlaceholder) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = FizzoBlue
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = extraColors.textSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FizzoBlue,
                        unfocusedBorderColor = extraColors.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("country_search_input")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = extraColors.border.copy(alpha = 0.6f))

            // Scrollable List of Countries with National Flags & Dial Codes
            if (filteredCountries.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "🌐",
                            fontSize = 40.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No country found for \"$searchQuery\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extraColors.textSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("country_picker_list")
                ) {
                    items(
                        items = filteredCountries,
                        key = { it.isoCode + it.dialCode }
                    ) { country ->
                        val isSelected = country.isoCode == currentSelected.isoCode && country.dialCode == currentSelected.dialCode

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                                        onCountrySelected(country)
                                    }
                                }
                                .background(if (isSelected) FizzoBlue.copy(alpha = 0.1f) else Color.Transparent)
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .testTag("country_item_${country.isoCode}")
                        ) {
                            // National Flag
                            Text(
                                text = country.flagEmoji,
                                fontSize = 28.sp,
                                modifier = Modifier.padding(end = 14.dp)
                            )

                            // Country Name & ISO
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = country.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) FizzoBlue else extraColors.textPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = country.isoCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extraColors.textSecondary
                                )
                            }

                            // Dialing Code Badge
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) FizzoBlue else extraColors.border.copy(alpha = 0.35f),
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Text(
                                    text = country.dialCode,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else extraColors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            if (isSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = FizzoBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        HorizontalDivider(
                            color = extraColors.border.copy(alpha = 0.3f),
                            modifier = Modifier.padding(start = 64.dp)
                        )
                    }
                }
            }
        }
    }
}
