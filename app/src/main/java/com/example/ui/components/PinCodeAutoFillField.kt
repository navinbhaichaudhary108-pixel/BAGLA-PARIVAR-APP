package com.example.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.domain.PinCodeLookupResult
import com.example.domain.PostOfficeOption
import com.example.ui.theme.RoyalMaroon

/**
 * Manual-entry 6-digit numeric PIN Code input field.
 * Automatic address/village/taluka/district/state lookup from PIN code is permanently disabled
 * across the entire app so every address field remains strictly manual user input.
 */
@Composable
fun PinCodeAutoFillField(
    pinCode: String,
    onPinCodeChange: (String) -> Unit,
    language: AppLanguage,
    onAddressAutoFilled: (PinCodeLookupResult.Success) -> Unit = {},
    onPostOfficeSelected: (PostOfficeOption, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    showNativeVsCurrentToggle: Boolean = false,
    testTagPrefix: String = "pincode"
) {
    val isGu = language == AppLanguage.GUJARATI

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = pinCode,
            onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(6)
                if (digits != pinCode) {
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
                if (pinCode.isNotEmpty()) {
                    IconButton(
                        onClick = { onPinCodeChange("") },
                        modifier = Modifier.testTag("${testTagPrefix}_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = if (isGu) "સાફ કરો" else "Clear PIN"
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            supportingText = {
                Text(
                    text = if (isGu) "૬ અંકનો પિન કોડ જાતે દાખલ કરો."
                    else "Enter 6-digit PIN code manually.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_input")
        )
    }
}
