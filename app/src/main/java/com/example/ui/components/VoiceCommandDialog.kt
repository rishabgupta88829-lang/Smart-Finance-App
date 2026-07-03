package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldTextMuted

@Composable
fun VoiceCommandDialog(
    onDismiss: () -> Unit,
    onVoiceCommandSubmit: (String) -> Unit,
    isLoading: Boolean
) {
    var customText by remember { mutableStateOf("") }
    var isSimulatingRecord by remember { mutableStateOf(false) }

    val sampleCommands = listOf(
        "500 rupaye grocery add karo",
        "Salary 30000 receive hui",
        "Fuel expense 1200",
        "1500 electricity bill business",
        "Dinner at swiggy rs 650",
        "3000 rs received from Upwork client"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("voice_command_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "AI Voice Entry Simulation",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Say or select a command in Hindi, English, or Hinglish. Gemini will automatically extract and create the transaction details.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldTextMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Pulsing Mic Icon Simulator
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSimulatingRecord) EmeraldPrimary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                        )
                        .clickable {
                            isSimulatingRecord = !isSimulatingRecord
                            if (isSimulatingRecord) {
                                customText = "Listening..."
                            } else {
                                customText = ""
                            }
                        }
                ) {
                    Icon(
                        imageVector = if (isSimulatingRecord) Icons.Default.Mic else Icons.Default.MicNone,
                        contentDescription = "Microphone Icon",
                        tint = if (isSimulatingRecord) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isSimulatingRecord) {
                    Text(
                        text = "Recording your voice... Tap Mic to stop.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom Voice Text Input Field
                OutlinedTextField(
                    value = if (customText == "Listening...") "" else customText,
                    onValueChange = { customText = it },
                    label = { Text("Or Type Spoken Query...") },
                    placeholder = { Text("e.g., 500 rupaye grocery add karo") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_input_field"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = EmeraldTextMuted
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Submit Custom Text Button
                Button(
                    onClick = {
                        if (customText.isNotEmpty() && customText != "Listening...") {
                            onVoiceCommandSubmit(customText)
                            onDismiss()
                        }
                    },
                    enabled = customText.isNotEmpty() && customText != "Listening..." && !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_voice_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                    } else {
                        Text("Process Speech via Gemini", color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Suggested Demo Voice Entries:",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // List of quick voice command samples
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    items(sampleCommands) { command ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onVoiceCommandSubmit(command)
                                    onDismiss()
                                }
                                .padding(vertical = 8.dp, horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Run",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "\"$command\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = onDismiss) {
                    Text("Close", color = EmeraldPrimary)
                }
            }
        }
    }
}
