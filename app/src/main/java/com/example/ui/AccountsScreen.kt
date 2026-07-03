package com.example.ui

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
import com.example.data.Account
import com.example.ui.theme.*
import kotlin.random.Random

@Composable
fun AccountsScreen(
    viewModel: FinanceViewModel
) {
    val accounts by viewModel.accounts.collectAsState()
    val transactions by viewModel.allTransactions.collectAsState()

    var showAddAccountDialog by remember { mutableStateOf(false) }
    var inputName by remember { mutableStateOf("") }
    var inputBalance by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Savings Account") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("accounts_screen")
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Add Account Header
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Manage Wallets & Accounts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { showAddAccountDialog = true }) {
                    Icon(Icons.Default.AddCircle, contentDescription = "Add Account", tint = EmeraldPrimary)
                }
            }
        }

        items(accounts) { account ->
            val isCC = account.type == "Credit Card"
            val isBus = account.type == "Business Account"

            // Calculate specific account txs inflow / outflow
            val accountTxs = transactions.filter { it.accountName == account.name }
            val accountInflow = accountTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
            val accountOutflow = accountTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isBus) EmeraldAccentBlue.copy(alpha = 0.15f)
                                        else EmeraldPrimary.copy(alpha = 0.15f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (account.type) {
                                        "Savings Account" -> Icons.Default.Savings
                                        "Cash Wallet" -> Icons.Default.Wallet
                                        "UPI Wallet" -> Icons.Default.QrCode
                                        "Credit Card" -> Icons.Default.CreditCard
                                        "Business Account" -> Icons.Default.BusinessCenter
                                        else -> Icons.Default.AccountBalanceWallet
                                    },
                                    contentDescription = "Account Type Icon",
                                    tint = if (isBus) EmeraldAccentBlue else EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = account.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = account.type,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldTextMuted
                                )
                            }
                        }

                        Text(
                            text = "₹${String.format("%,.2f", account.balance)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isCC) EmeraldAlertRed else EmeraldSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // mini statement
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Total Inflow",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldTextMuted
                            )
                            Text(
                                text = "₹${String.format("%,.0f", accountInflow)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }

                        Column {
                            Text(
                                text = "Total Outflow",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldTextMuted
                            )
                            Text(
                                text = "₹${String.format("%,.0f", accountOutflow)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldAlertRed
                            )
                        }

                        Column {
                            Text(
                                text = "Activity count",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldTextMuted
                            )
                            Text(
                                text = "${accountTxs.size} txns",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAddAccountDialog = false },
            title = { Text("Add Wallet or Bank Account", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("Account Name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = inputBalance,
                        onValueChange = { inputBalance = it },
                        label = { Text("Initial Balance (₹)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Text("Wallet Category Type", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    val types = listOf("Savings Account", "UPI Wallet", "Credit Card", "Cash Wallet")
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        types.forEach { type ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selectedType == type) EmeraldPrimary.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { selectedType = type }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedType == type,
                                    onClick = { selectedType = type },
                                    colors = RadioButtonDefaults.colors(selectedColor = EmeraldPrimary)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = type, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val bal = inputBalance.toDoubleOrNull() ?: 0.0
                        if (inputName.isNotEmpty()) {
                            // Generate random 4 digits suffix
                            val suf = (1000..9999).random().toString()
                            viewModel.addAccount(inputName, selectedType, bal, suf)
                            showAddAccountDialog = false
                            inputName = ""
                            inputBalance = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Add Account", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAccountDialog = false }) {
                    Text("Cancel", color = EmeraldPrimary)
                }
            }
        )
    }
}
