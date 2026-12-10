package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.domain.IndianPinCodeLookup
import com.example.domain.PinCodeLookupResult
import com.example.domain.PostOfficeOption
import com.example.ui.theme.HeritageTeal
import com.example.ui.theme.RoyalMaroon

private val PinSuccessGreen = Color(0xFF15803D)
private val PinWarningAmber = Color(0xFFB45309)

/**
 * Reusable Indian PIN Code Auto-Fill input with numeric keyboard (max 6 digits),
 * automatic lookup via India Post API, live Gujarati/English status indicator,
 * and quick selectable Village / Area chips when PostOffice[] returns options.
 *
 * All downstream address fields remain freely editable and offline/invalid PINs
 * never block form submission.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PinCodeAutoFillField(
    pinCode: String,
    onPinCodeChange: (String) -> Unit,
    language: AppLanguage,
    onAddressAutoFilled: (PinCodeLookupResult.Success) -> Unit,
    onPostOfficeSelected: (PostOfficeOption, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showNativeVsCurrentToggle: Boolean = false,
    testTagPrefix: String = "pincode"
) {
    val isGu = language == AppLanguage.GUJARATI
    var lookupState by remember { mutableStateOf<PinCodeLookupResult>(PinCodeLookupResult.Idle) }
    var userInitiatedLookup by remember { mutableStateOf(false) }
    var retryCounter by remember { mutableIntStateOf(0) }
    var selectedPostOfficeName by remember { mutableStateOf<String?>(null) }
    // When showNativeVsCurrentToggle = true: true -> Native Village (મૂળ ગામ), false -> Current Location / City
    var fillNativeVillageTarget by remember { mutableStateOf(true) }

    LaunchedEffect(pinCode, userInitiatedLookup, retryCounter) {
        val clean = pinCode.trim()
        if (!IndianPinCodeLookup.isValidPinCode(clean)) {
            lookupState = PinCodeLookupResult.Idle
            selectedPostOfficeName = null
            return@LaunchedEffect
        }
        if (!userInitiatedLookup) {
            return@LaunchedEffect
        }
        lookupState = PinCodeLookupResult.Loading
        val result = IndianPinCodeLookup.lookup(clean)
        lookupState = result
        if (result is PinCodeLookupResult.Success) {
            onAddressAutoFilled(result)
            if (result.postOffices.size == 1) {
                val single = result.postOffices.first()
                selectedPostOfficeName = single.name
                onPostOfficeSelected(single, fillNativeVillageTarget)
            } else {
                selectedPostOfficeName = null
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = pinCode,
            onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(6)
                if (digits != pinCode) {
                    userInitiatedLookup = true
                    onPinCodeChange(digits)
                }
            },
            label = { Text(if (isGu) "પિન કોડ (PIN Code)" else "PIN Code (6 Digits)") },
            placeholder = { Text(if (isGu) "ઉદા. 382225 (૬ અંક)" else "e.g. 382225 (6 digits)") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.PinDrop,
                    contentDescription = if (isGu) "પિન કોડ" else "PIN Code",
                    tint = RoyalMaroon
                )
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (lookupState) {
                        is PinCodeLookupResult.Loading -> {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(end = 10.dp)
                                    .size(18.dp),
                                strokeWidth = 2.dp,
                                color = RoyalMaroon
                            )
                        }

                        is PinCodeLookupResult.Success -> {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = if (isGu) "સરનામું ભરાઈ ગયું" else "Address auto-filled",
                                tint = PinSuccessGreen,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(20.dp)
                            )
                        }

                        else -> {
                            if (IndianPinCodeLookup.isValidPinCode(pinCode) && !userInitiatedLookup) {
                                IconButton(
                                    onClick = {
                                        userInitiatedLookup = true
                                        retryCounter++
                                    },
                                    modifier = Modifier.testTag("${testTagPrefix}_manual_lookup_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = if (isGu) "પિનકોડથી શોધો" else "Lookup PIN",
                                        tint = RoyalMaroon
                                    )
                                }
                            }
                        }
                    }
                    if (pinCode.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                userInitiatedLookup = false
                                selectedPostOfficeName = null
                                lookupState = PinCodeLookupResult.Idle
                                onPinCodeChange("")
                            },
                            modifier = Modifier.testTag("${testTagPrefix}_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = if (isGu) "સાફ કરો" else "Clear PIN"
                            )
                        }
                    }
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            supportingText = {
                when (val state = lookupState) {
                    is PinCodeLookupResult.Loading -> {
                        Text(
                            text = if (isGu) "પિનકોડ પરથી માહિતી શોધાઈ રહી છે..."
                            else "Fetching address from PIN code...",
                            color = RoyalMaroon,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    is PinCodeLookupResult.Success -> {
                        Text(
                            text = if (isGu) "✅ સરનામું આપમેળે ભરાઈ ગયું"
                            else "✅ Address auto-filled automatically",
                            color = PinSuccessGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    is PinCodeLookupResult.NotFound -> {
                        Text(
                            text = if (isGu) "પિન કોડ (${state.pinCode}) ની માહિતી મળી નથી — તમે જાતે સરનામું ભરી શકો છો."
                            else "PIN code (${state.pinCode}) not found — you can type the address manually.",
                            color = PinWarningAmber
                        )
                    }

                    is PinCodeLookupResult.NetworkError -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isGu) "ઓફલાઇન / નેટવર્ક ભૂલ — જાતે સરનામું લખો."
                                else "Offline / network error — fill address manually.",
                                color = PinWarningAmber,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            TextButton(
                                onClick = {
                                    userInitiatedLookup = true
                                    retryCounter++
                                },
                                modifier = Modifier.testTag("${testTagPrefix}_retry_button")
                            ) {
                                Text(
                                    text = if (isGu) "ફરી શોધો" else "Retry",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is PinCodeLookupResult.Idle -> {
                        Text(
                            text = if (isGu) "૬ અંકનો પિનકોડ લખતા જ તાલુકો, જિલ્લો, રાજ્ય આપમેળે ભરાઈ જશે."
                            else "Enter a 6-digit Indian PIN code to auto-fill Taluka, District & State.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_input")
        )

        // Quick selectable Village / Area (PostOffice[]) picker
        val successResult = lookupState as? PinCodeLookupResult.Success
        AnimatedVisibility(visible = successResult != null && successResult.postOffices.isNotEmpty()) {
            if (successResult != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationCity,
                                contentDescription = null,
                                tint = HeritageTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isGu) {
                                    "ગામ / વિસ્તાર પસંદ કરો (${successResult.postOffices.size}):"
                                } else {
                                    "Select Village / Area (${successResult.postOffices.size}):"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (showNativeVsCurrentToggle) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = fillNativeVillageTarget,
                                    onClick = { fillNativeVillageTarget = true },
                                    label = {
                                        Text(
                                            if (isGu) "મૂળ ગામ ભરો" else "Fill Native Village",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalMaroon,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("${testTagPrefix}_target_native")
                                )
                                FilterChip(
                                    selected = !fillNativeVillageTarget,
                                    onClick = { fillNativeVillageTarget = false },
                                    label = {
                                        Text(
                                            if (isGu) "હાલનું રહેઠાણ / શહેર ભરો" else "Fill Current Location / City",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = HeritageTeal,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("${testTagPrefix}_target_current")
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            successResult.postOffices.forEach { po ->
                                val isSelected = selectedPostOfficeName.equals(po.name, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedPostOfficeName = po.name
                                        onPostOfficeSelected(po, fillNativeVillageTarget)
                                    },
                                    leadingIcon = {
                                        MapPinIcon(
                                            tint = if (isSelected) Color.White else LocationPinAccentColor,
                                            size = 14.dp
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = po.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalMaroon,
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("${testTagPrefix}_po_chip_${po.name}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
