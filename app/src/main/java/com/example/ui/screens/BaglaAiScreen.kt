package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.RoyalMaroon
import com.example.viewmodel.BaglaAiUiState

@Composable
fun BaglaAiScreen(
    language: AppLanguage,
    aiState: BaglaAiUiState,
    members: List<FamilyMember>,
    events: List<FamilyEvent>,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = remember(isGu) {
        if (isGu) {
            listOf(
                "બધા પરિવાર સભ્યોની શાખા પ્રમાણે માહિતી આપો",
                "કયા સભ્યોનું બ્લડ ગ્રુપ B+ અથવા O+ છે?",
                "આવનારા પ્રસંગો અને જન્મદિવસ જણાવો",
                "પરિવારમાં કયા વ્યવસાય અને બિઝનેસ છે?"
            )
        } else {
            listOf(
                "Summarize our Bagla Parivar directory by branch",
                "List members with blood group B+ or O+",
                "What upcoming family events and birthdays do we have?",
                "List professions and businesses in our family"
            )
        }
    }

    LaunchedEffect(aiState.messages.size, aiState.streamingText) {
        val total = aiState.messages.size + if (aiState.streamingText.isNotEmpty()) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // BAGLA AI Banner Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ai_banner_1796696213528),
                contentDescription = "BAGLA AI Header",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(DeepMaroon.copy(alpha = 0.85f), DeepMaroon.copy(alpha = 0.5f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = BrightGold.copy(alpha = 0.2f),
                        shape = CircleShape,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = "BAGLA AI",
                                tint = BrightGold
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "BAGLA AI • બગલા AI",
                            style = MaterialTheme.typography.titleLarge,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isGu) {
                                "${members.size} સભ્યો & ${events.size} પ્રસંગો સાથે લાઇવ જોડાયેલ"
                            } else {
                                "Live grounded in ${members.size} members & ${events.size} events"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
                if (aiState.messages.isNotEmpty()) {
                    IconButton(onClick = onClearChat) {
                        Icon(
                            Icons.Filled.DeleteSweep,
                            contentDescription = "Clear Chat",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (aiState.messages.isEmpty() && aiState.streamingText.isBlank()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isGu) "નમસ્તે! હું BAGLA AI છું." else "Namaste! I am BAGLA AI.",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isGu) {
                                    "તમે ગુજરાતી અથવા અંગ્રેજીમાં પરિવારના સભ્યો, બ્લડ ગ્રુપ, વ્યવસાય, શાખા કે પ્રસંગો વિશે કંઈ પણ પૂછી શકો છો."
                                } else {
                                    "Ask anything in Gujarati or English about your family members, blood groups, professions, branches, or upcoming events."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(aiState.messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.fromUser) RoyalMaroon else MaterialTheme.colorScheme.surface,
                        contentColor = if (msg.fromUser) Color.White else MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.fromUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.fromUser) 4.dp else 18.dp
                        ),
                        tonalElevation = if (msg.fromUser) 0.dp else 2.dp,
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (aiState.busy) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.widthIn(max = 320.dp)
                        ) {
                            if (aiState.streamingText.isNotBlank()) {
                                Text(
                                    text = aiState.streamingText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            } else {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = if (isGu) "BAGLA AI વિચારી રહ્યું છે..." else "BAGLA AI is thinking...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!aiState.errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = aiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Quick Suggestion Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickPrompts) { prompt ->
                AssistChip(
                    onClick = {
                        if (!aiState.busy) onSendMessage(prompt)
                    },
                    label = { Text(prompt, maxLines = 1) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bagla_ai_input"),
                placeholder = {
                    Text(
                        if (isGu) "ગુજરાતી અથવા English માં પ્રશ્ન પૂછો..."
                        else "Ask BAGLA AI in Gujarati or English..."
                    )
                },
                maxLines = 3,
                shape = RoundedCornerShape(20.dp)
            )
            Surface(
                color = if (inputText.isNotBlank() && !aiState.busy) RoyalMaroon else MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape,
                modifier = Modifier.size(52.dp)
            ) {
                IconButton(
                    onClick = {
                        val toSend = inputText.trim()
                        if (toSend.isNotEmpty() && !aiState.busy) {
                            inputText = ""
                            onSendMessage(toSend)
                        }
                    },
                    enabled = inputText.isNotBlank() && !aiState.busy,
                    modifier = Modifier.testTag("bagla_ai_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send to BAGLA AI",
                        tint = if (inputText.isNotBlank() && !aiState.busy) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
