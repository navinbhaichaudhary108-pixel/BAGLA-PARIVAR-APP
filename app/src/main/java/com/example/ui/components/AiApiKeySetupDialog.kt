package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.GeminiApiException
import com.example.ai.GeminiDirectClient
import com.example.data.AppLanguage
import com.example.data.LocalEcosystemStore
import com.example.sync.AiSettingsRepository
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ModalAntiqueGold = Color(0xFFC5A059)
private val ModalSoftSage = Color(0xFFE8F0EC)
private val ModalErrorBg = Color(0xFFFEF2F2)
private val ModalErrorInk = Color(0xFFB91C1C)
private val ModalSuccessBg = Color(0xFFECFDF5)
private val ModalSuccessInk = Color(0xFF1E4635)

/**
 * Royal Sage-Green (#1E4635) Gemini API Key Manager Dialog.
 * Works inside standalone APKs with zero build-time secrets: verifies the key live via
 * GET /v1beta/models?key=<KEY>, saves the discovered working Flash model & encrypted API key locally,
 * and syncs to Firestore `app_config/ai_settings` for the entire family app when permitted.
 */
@Composable
fun AiApiKeySetupDialog(
    store: LocalEcosystemStore,
    language: AppLanguage,
    onSavedAndVerified: (verifiedModel: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isGu = language == AppLanguage.GUJARATI
    val dark = isSystemInDarkTheme()

    val surfaceBg = if (dark) HomeCardDarkSurface else HomeCreamBackground
    val inputBg = if (dark) Color(0xFF161E1A) else Color.White
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleInk = if (dark) Color(0xFFF1F5F2) else DeepInk
    val mutedInk = if (dark) Color(0xFFA7B7AF) else HomeMutedGray

    var apiKeyInput by remember { mutableStateOf(store.loadGeminiApiKey()) }
    var showPlainKey by remember { mutableStateOf(false) }
    var verifying by remember { mutableStateOf(false) }
    var statusIsError by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var currentModelLabel by remember { mutableStateOf(store.loadGeminiModel()) }

    Dialog(
        onDismissRequest = { if (!verifying) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("ai_api_key_setup_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = surfaceBg,
            border = BorderStroke(1.5.dp, ModalAntiqueGold.copy(alpha = 0.75f)),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoyalSageGreen,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(9.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "🔑 AI API Key સેટિંગ" else "🔑 AI API Key Settings",
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = accent
                        )
                        Text(
                            text = if (isGu) {
                                "બગલા સ્માર્ટ નોટબુક અને Navin AI માટે"
                            } else {
                                "For Bagla Smart Notebook & Navin AI"
                            },
                            fontSize = 12.sp,
                            color = mutedInk
                        )
                    }
                }

                Text(
                    text = if (isGu) {
                        "Google AI Studio માંથી મળેલી Gemini API Key અહીં પેસ્ટ કરો. Admin દ્વારા સેવ કરેલી Key સમગ્ર પરિવાર એપમાં આપમેળે ચાલુ થઈ જશે."
                    } else {
                        "Paste your Gemini API Key from Google AI Studio below. Keys saved by an Admin sync automatically across all approved family devices."
                    },
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = titleInk.copy(alpha = 0.88f)
                )

                if (currentModelLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (dark) Color(0xFF1F2B25) else ModalSoftSage,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = if (isGu) {
                                "સક્રિય મોડલ: $currentModelLabel"
                            } else {
                                "Active model: $currentModelLabel"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = {
                        apiKeyInput = it
                        statusMessage = null
                    },
                    enabled = !verifying,
                    singleLine = true,
                    visualTransformation = if (showPlainKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    placeholder = {
                        Text(
                            text = if (isGu) {
                                "Google AI Studio API Key પેસ્ટ કરો (AIzaSy...)"
                            } else {
                                "Paste Google AI Studio API Key (AIzaSy...)"
                            },
                            fontSize = 12.5.sp,
                            color = mutedInk
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (apiKeyInput.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        apiKeyInput = ""
                                        statusMessage = null
                                    },
                                    modifier = Modifier.testTag("ai_api_key_clear_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = if (isGu) "સાફ કરો" else "Clear",
                                        tint = mutedInk
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showPlainKey = !showPlainKey },
                                modifier = Modifier.testTag("ai_api_key_visibility_btn")
                            ) {
                                Icon(
                                    imageVector = if (showPlainKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (isGu) "કી બતાવો/છુપાવો" else "Toggle key visibility",
                                    tint = accent
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = inputBg,
                        unfocusedContainerColor = inputBg,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = accent.copy(alpha = 0.45f),
                        focusedTextColor = titleInk,
                        unfocusedTextColor = titleInk
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_api_key_input")
                )

                statusMessage?.let { msg ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_api_key_status_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (statusIsError) ModalErrorBg else ModalSuccessBg,
                        border = BorderStroke(
                            1.dp,
                            if (statusIsError) ModalErrorInk.copy(alpha = 0.35f) else ModalSuccessInk.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = msg,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 18.sp,
                            color = if (statusIsError) ModalErrorInk else ModalSuccessInk,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !verifying,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("ai_api_key_close_btn")
                    ) {
                        Text(
                            text = if (isGu) "બંધ કરો" else "Close",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent
                        )
                    }

                    Button(
                        onClick = {
                            val trimmed = apiKeyInput.trim()
                            if (trimmed.isEmpty()) {
                                statusIsError = true
                                statusMessage = if (isGu) {
                                    "કૃપા કરીને Google AI Studio API Key પેસ્ટ કરો."
                                } else {
                                    "Please paste a valid Google AI Studio API Key."
                                }
                                return@Button
                            }
                            verifying = true
                            statusMessage = null
                            scope.launch {
                                val verifyRes = runCatching {
                                    GeminiDirectClient.shared.verifyApiKeyAndDiscoverFlashModel(trimmed)
                                }
                                verifyRes.fold(
                                    onSuccess = { verifiedModel ->
                                        val saveRes = AiSettingsRepository.saveKeyAndModel(
                                            context = context,
                                            store = store,
                                            apiKey = trimmed,
                                            verifiedModel = verifiedModel
                                        )
                                        currentModelLabel = verifiedModel
                                        verifying = false
                                        statusIsError = false
                                        val baseSuccess = if (isGu) {
                                            "✅ સફળતાપૂર્વક સેવ થઈ ગયું! (મોડલ: $verifiedModel)"
                                        } else {
                                            "✅ Verified & Saved! (Model: $verifiedModel)"
                                        }
                                        statusMessage = if (saveRes.cloudNote != null) {
                                            "$baseSuccess\n${saveRes.cloudNote}"
                                        } else {
                                            baseSuccess
                                        }
                                        delay(650L)
                                        onSavedAndVerified(verifiedModel)
                                    },
                                    onFailure = { err ->
                                        verifying = false
                                        statusIsError = true
                                        statusMessage = formatKeyVerifyError(err, isGu)
                                    }
                                )
                            }
                        },
                        enabled = !verifying,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalSageGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                            .testTag("ai_api_key_verify_save_btn")
                    ) {
                        if (verifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isGu) "ચકાસી રહ્યા છીએ..." else "Verifying...",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = if (isGu) "🧪 ચકાસો & સેવ કરો" else "🧪 Verify & Save",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatKeyVerifyError(err: Throwable, isGu: Boolean): String {
    val msg = err.message.orEmpty().trim()
    val apiEx = err as? GeminiApiException
    if (apiEx != null) {
        val code = apiEx.httpCode
        if (code == 401 || code == 403 || (code == 400 && msg.contains("API key", ignoreCase = true))) {
            return if (isGu) {
                "API Key ખોટી છે ($code): $msg"
            } else {
                "Invalid API Key ($code): $msg"
            }
        }
        if (code == 429) {
            return if (isGu) {
                "Quota પૂરો થયો છે (429): $msg"
            } else {
                "Quota exceeded (429): $msg"
            }
        }
        return if (isGu) {
            "ચકાસણી નિષ્ફળ ($code): $msg"
        } else {
            "Verification failed ($code): $msg"
        }
    }
    return if (msg.isNotBlank()) msg else "API Key verification failed"
}
