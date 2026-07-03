package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.data.FamilyMember
import com.example.ui.theme.*
import kotlin.random.Random

@Composable
fun FamilyScreen(
    viewModel: FinanceViewModel
) {
    val familyMembers by viewModel.familyMembers.collectAsState()
    val transactions by viewModel.allTransactions.collectAsState()

    var showAddMemberDialog by remember { mutableStateOf(false) }
    var inputName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("Member") }

    // Calculate individual spending stats
    val spendingMap = remember(transactions, familyMembers) {
        val map = mutableMapOf<String, Double>()
        familyMembers.forEach { map[it.name] = 0.0 }
        transactions.filter { it.type == "EXPENSE" }.forEach { tx ->
            val existing = map[tx.memberName] ?: 0.0
            map[tx.memberName] = existing + tx.amount
        }
        map
    }

    val totalFamilySpent = spendingMap.values.sum()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("family_screen")
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // --- 1. Shared Invite Hub Banner ---
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Family Shared Space Active",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary
                        )
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = "Family",
                            tint = EmeraldPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Your household accounts, monthly budgets, and joint savings goals are synchronizing in real-time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showAddMemberDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = "Add")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Invite Member", color = Color.White)
                        }

                        Button(
                            onClick = { },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan", tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan QR", color = EmeraldPrimary)
                        }
                    }
                }
            }
        }

        // --- 2. Joint Budget Aggregation Progress ---
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Monthly Shared Spending Outflow",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "₹${String.format("%,.0f", totalFamilySpent)} spent",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSecondary
                        )
                        Text(
                            text = "Joint Target: ₹45,000",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldTextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val progressRatio = (totalFamilySpent / 45000.0).coerceIn(0.0, 1.0).toFloat()
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (progressRatio > 0.85) EmeraldAlertRed else EmeraldPrimary,
                        trackColor = MaterialTheme.colorScheme.surface
                    )
                }
            }
        }

        // --- 3. Individual Member Spending Rows ---
        item {
            Text(
                text = "Family Members & Activity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(familyMembers) { member ->
            val spentAmount = spendingMap[member.name] ?: 0.0

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Avatar Placeholder
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EmeraldPrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (member.role) {
                            "Admin" -> Icons.Default.AdminPanelSettings
                            "Member" -> Icons.Default.Person
                            "Children" -> Icons.Default.ChildCare
                            else -> Icons.Default.Visibility
                        },
                        contentDescription = "Avatar",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "₹${String.format("%,.0f", spentAmount)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (spentAmount > 10000) EmeraldAlertOrange else EmeraldSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Role Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = member.role,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Code: ${member.inviteCode}",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = EmeraldTextMuted
                            )
                        }

                        if (member.name != "Self") {
                            IconButton(
                                onClick = { viewModel.removeFamilyMember(member) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove Member",
                                    tint = EmeraldAlertRed.copy(alpha = 0.8f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- 4. Role Permissions Guild Sheet ---
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Household Roles & Permissions Matrix",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "• Admin: Full configurations of Budgets, Goals, and Wallet accounts.\n" +
                               "• Member: Add manual transactions and allocate goals.\n" +
                               "• Children: Submit pocket expenses. Budgets and Goals are read-only.\n" +
                               "• View Only: Observe dashboards without transaction modification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldTextMuted,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }

    if (showAddMemberDialog) {
        AlertDialog(
            onDismissRequest = { showAddMemberDialog = false },
            title = { Text("Invite Family Member", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("Member Name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Text("Access Role", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val roles = listOf("Member", "Children", "View Only")
                        roles.forEach { role ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selectedRole == role) EmeraldPrimary.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { selectedRole = role }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = role,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedRole == role) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputName.isNotEmpty()) {
                            // Generate random unique invite code
                            val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
                            val code = (1..6)
                                .map { chars[Random.nextInt(chars.length)] }
                                .joinToString("")
                            
                            viewModel.addFamilyMember(inputName, selectedRole, code)
                            showAddMemberDialog = false
                            inputName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Generate Invite", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemberDialog = false }) {
                    Text("Cancel", color = EmeraldPrimary)
                }
            }
        )
    }
}
