package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AICoachScreen(
    viewModel: FinanceViewModel,
    onVoiceClick: () -> Unit
) {
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isLoadingResponse by viewModel.isLoadingAiResponse.collectAsState()
    val aiCoach by viewModel.aiCoaching.collectAsState()
    val isRefreshingCoach by viewModel.isRefreshingCoach.collectAsState()

    var activeTab by remember { mutableStateOf(0) } // 0 = Chat Room, 1 = Coaching Report
    var inputMessage by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val chatListState = rememberLazyListState()

    // Suggestions chips
    val querySuggestions = listOf(
        "Kal kitna kharch hua?",
        "Mere unnecessary expenses batao.",
        "Mera budget kitna bacha hai?",
        "Electricity bill kab due hai?"
    )

    // Scroll to bottom on message additions
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ai_coach_screen")
    ) {
        // --- 1. Tab Selector: Chat vs Report ---
        TabRow(
            selectedTabIndex = activeTab,
            containerColor = Color.Transparent,
            contentColor = EmeraldPrimary
        ) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Gemini AI Chat", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("Coaching Report", fontWeight = FontWeight.Bold) }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (activeTab == 0) {
            // --- TAB 0: GEMINI CHAT ROOM ---
            Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                
                // Messages List
                LazyColumn(
                    state = chatListState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    items(chatMessages) { message ->
                        val isGemini = message.sender == "gemini"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isGemini) Arrangement.Start else Arrangement.End
                        ) {
                            if (isGemini) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Psychology,
                                        contentDescription = "AI",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            Card(
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isGemini) 4.dp else 16.dp,
                                    bottomEnd = if (isGemini) 16.dp else 4.dp
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isGemini) MaterialTheme.colorScheme.surfaceVariant 
                                                     else EmeraldPrimary
                                ),
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = message.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isGemini) MaterialTheme.colorScheme.onSurface 
                                                else Color.White
                                    )
                                }
                            }
                        }
                    }

                    if (isLoadingResponse) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Psychology, "AI", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Gemini is thinking...", style = MaterialTheme.typography.bodySmall, color = EmeraldTextMuted)
                                Spacer(modifier = Modifier.width(8.dp))
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), color = EmeraldPrimary, strokeWidth = 2.dp)
                            }
                        }
                    }
                }

                // Quick Suggestion Chips Carousel
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    items(querySuggestions) { query ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { viewModel.sendChatMessage(query) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = query,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                    }
                }

                // Chat Input Panel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Speech/Transcribe Mic Button
                    IconButton(
                        onClick = onVoiceClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary.copy(alpha = 0.15f))
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Voice", tint = EmeraldPrimary)
                    }

                    OutlinedTextField(
                        value = inputMessage,
                        onValueChange = { inputMessage = it },
                        placeholder = { Text("Ask financial coach...") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = EmeraldTextMuted
                        ),
                        trailingIcon = {
                            if (inputMessage.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        viewModel.sendChatMessage(inputMessage)
                                        inputMessage = ""
                                    }
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = "Send", tint = EmeraldPrimary)
                                }
                            }
                        }
                    )
                }
            }
        } else {
            // --- TAB 1: COACHING INSIGHT REPORT ---
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // Circular Financial Health Scorecard
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Monthly Financial Health Score",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                IconButton(onClick = { viewModel.generateAiCoachingAdvice() }) {
                                    if (isRefreshingCoach) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = EmeraldPrimary)
                                    } else {
                                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = EmeraldPrimary)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(110.dp)
                            ) {
                                CircularProgressIndicator(
                                    progress = { aiCoach.healthScore / 100f },
                                    modifier = Modifier.fillMaxSize(),
                                    color = if (aiCoach.healthScore > 75) EmeraldPrimary else EmeraldAlertOrange,
                                    strokeWidth = 10.dp,
                                    trackColor = MaterialTheme.colorScheme.surface
                                )
                                Text(
                                    text = "${aiCoach.healthScore}/100",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Your finance coach gives you an overall healthy score. Avoid shopping spikes during month-ends.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldTextMuted,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                // AI Saving Tips List
                item {
                    Text(
                        text = "AI Personalized Savings Advice",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(aiCoach.savingTips) { tip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "Tip",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Unnecessary Expenses Area
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = EmeraldAlertRed.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TrendingDown, "Avoid", tint = EmeraldAlertRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Fuzul Expenses identified",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldAlertRed
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            aiCoach.unnecessaryExpenses.forEach { area ->
                                Text(
                                    text = "• $area",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldAlertRed,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Future cash flow predictions
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TrendingUp, "Predict", tint = EmeraldSecondary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Future Cash Flow Prediction",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = aiCoach.cashFlowPrediction,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldTextMuted,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
