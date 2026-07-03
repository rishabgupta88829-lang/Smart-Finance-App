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
import com.example.data.Transaction
import com.example.ui.theme.*

@Composable
fun TransactionScreen(
    viewModel: FinanceViewModel
) {
    val allTransactions by viewModel.allTransactions.collectAsState()
    val isBusinessMode by viewModel.isBusinessMode.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val familyMembers by viewModel.familyMembers.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterTab by remember { mutableStateOf(0) } // 0 = All, 1 = Income, 2 = Expense

    // SMS Importer States
    val smsSimulationResult by viewModel.smsResult.collectAsState()
    var smsInputText by remember { mutableStateOf("") }

    // Manual Add Transaction Form state
    var showAddForm by remember { mutableStateOf(false) }
    var inputAmount by remember { mutableStateOf("") }
    var inputDesc by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Food") }
    var selectedType by remember { mutableStateOf("EXPENSE") }
    var selectedAccount by remember { mutableStateOf("UPI Wallet") }
    var selectedMember by remember { mutableStateOf("Self") }

    val categories = listOf("Food", "Fuel", "Shopping", "Medical", "Utilities", "Entertainment", "Personal Transfer", "Rent", "Income")

    // Filtered transaction items based on current mode, search, and tab
    val filteredList = remember(allTransactions, isBusinessMode, searchQuery, selectedFilterTab) {
        allTransactions.filter { tx ->
            // Filter by Personal vs Business
            tx.isBusiness == isBusinessMode
        }.filter { tx ->
            // Filter by Search Query (Category, Description, Merchant)
            searchQuery.isEmpty() || 
            tx.description.lowercase().contains(searchQuery.lowercase()) ||
            tx.category.lowercase().contains(searchQuery.lowercase()) ||
            tx.merchantName.lowercase().contains(searchQuery.lowercase())
        }.filter { tx ->
            // Filter by Tab (All, Income, Expense)
            when (selectedFilterTab) {
                1 -> tx.type == "INCOME"
                2 -> tx.type == "EXPENSE"
                else -> true
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("transactions_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- 1. Natural Language Search Bar ---
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by 'Swiggy', 'Amazon', 'Fuel'...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_bar"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = EmeraldTextMuted
                )
            )

            // --- 2. Filter Tab Selector ---
            TabRow(
                selectedTabIndex = selectedFilterTab,
                containerColor = Color.Transparent,
                contentColor = EmeraldPrimary
            ) {
                Tab(
                    selected = selectedFilterTab == 0,
                    onClick = { selectedFilterTab = 0 },
                    text = { Text("All Txns", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedFilterTab == 1,
                    onClick = { selectedFilterTab = 1 },
                    text = { Text("Inflow", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedFilterTab == 2,
                    onClick = { selectedFilterTab = 2 },
                    text = { Text("Outflow", fontWeight = FontWeight.Bold) }
                )
            }

            // --- 3. Dynamic SMS Simulation Panel ---
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Simulate Automated SMS Parsing",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Paste a banking SMS template or use the quick samples below to test automated transaction extraction.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldTextMuted
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Quick SMS Templates
                        val templates = listOf(
                            "Txn of Rs 1,200 on Credit Card XX9876 at HP Petrol Pump",
                            "Your A/C XX1234 credited Rs 50,000 for Salary from TechCorp",
                            "Paid Rs 450 to Swiggy using UPI"
                        )

                        templates.forEachIndexed { i, templateText ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable { smsInputText = templateText }
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Sample ${i+1}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = smsInputText,
                        onValueChange = { smsInputText = it },
                        placeholder = { Text("Paste SMS text here...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = EmeraldTextMuted
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (smsInputText.isNotEmpty()) {
                                    viewModel.simulateSmsImport(smsInputText)
                                }
                            },
                            enabled = smsInputText.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("Simulate Live Parser", color = Color.White)
                        }

                        if (smsSimulationResult != null) {
                            TextButton(onClick = { viewModel.clearSmsResult() }) {
                                Text("Clear", color = EmeraldPrimary)
                            }
                        }
                    }

                    smsSimulationResult?.let { result ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldPrimary.copy(alpha = 0.15f))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = result,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // --- 4. Transaction Entries List ---
            Text(
                text = "Transaction History (${filteredList.size} entries)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (filteredList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No transactions match filters.", color = EmeraldTextMuted)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredList) { tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Category Icon Circle
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (tx.type == "INCOME") EmeraldPrimary.copy(alpha = 0.15f)
                                        else EmeraldAlertRed.copy(alpha = 0.15f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (tx.category.lowercase()) {
                                        "food" -> Icons.Default.Fastfood
                                        "fuel" -> Icons.Default.LocalGasStation
                                        "shopping" -> Icons.Default.ShoppingCart
                                        "medical" -> Icons.Default.MedicalServices
                                        "utilities" -> Icons.Default.ElectricalServices
                                        "income" -> Icons.Default.Payments
                                        "rent" -> Icons.Default.Key
                                        else -> Icons.Default.AccountBalanceWallet
                                    },
                                    contentDescription = "Category Icon",
                                    tint = if (tx.type == "INCOME") EmeraldPrimary else EmeraldAlertRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Transaction Info
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tx.merchantName.ifEmpty { tx.description },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${if (tx.type == "INCOME") "+" else "-"}₹${String.format("%,.0f", tx.amount)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (tx.type == "INCOME") EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = tx.category,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmeraldTextMuted
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        
                                        // "AI" Badge
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(EmeraldPrimary.copy(alpha = 0.1f))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "AI",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldPrimary
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "• ${tx.memberName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = EmeraldTextMuted
                                        )
                                    }

                                    IconButton(
                                        onClick = { viewModel.deleteTransaction(tx) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = EmeraldAlertRed.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 5. Manual Add Transaction FAB & Dialog Sheet ---
        FloatingActionButton(
            onClick = { showAddForm = true },
            containerColor = EmeraldPrimary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp, end = 16.dp)
                .testTag("add_txn_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Transaction")
        }

        if (showAddForm) {
            AlertDialog(
                onDismissRequest = { showAddForm = false },
                title = { Text("Add Manual Entry", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Type Selector Tab
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedType == "EXPENSE") EmeraldAlertRed else Color.Transparent)
                                    .clickable { selectedType = "EXPENSE" }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Expense",
                                    color = if (selectedType == "EXPENSE") Color.White else EmeraldTextMuted,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedType == "INCOME") EmeraldPrimary else Color.Transparent)
                                    .clickable { selectedType = "INCOME" }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Income",
                                    color = if (selectedType == "INCOME") Color.White else EmeraldTextMuted,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Amount Input
                        OutlinedTextField(
                            value = inputAmount,
                            onValueChange = { inputAmount = it },
                            label = { Text("Amount (₹)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        // Description Input
                        OutlinedTextField(
                            value = inputDesc,
                            onValueChange = { inputDesc = it },
                            label = { Text("Description / Merchant") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )

                        // Category Dropdown Simulator
                        Text("Category", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val sampleCats = listOf("Food", "Fuel", "Shopping", "Utilities")
                            sampleCats.forEach { cat ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (selectedCategory == cat) EmeraldPrimary.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { selectedCategory = cat }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedCategory == cat) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Account Selector Dropdown Simulator
                        Text("Source Wallet", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val sourceAccounts = listOf("UPI Wallet", "Savings Account", "Credit Card")
                            sourceAccounts.forEach { acc ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (selectedAccount == acc) EmeraldPrimary.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { selectedAccount = acc }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = acc,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedAccount == acc) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val amount = inputAmount.toDoubleOrNull() ?: 0.0
                            if (amount > 0 && inputDesc.isNotEmpty()) {
                                viewModel.addManualTransaction(
                                    amount = amount,
                                    description = inputDesc,
                                    category = selectedCategory,
                                    type = selectedType,
                                    accountName = selectedAccount,
                                    isBusiness = isBusinessMode,
                                    memberName = selectedMember,
                                    merchantName = inputDesc
                                )
                                showAddForm = false
                                inputAmount = ""
                                inputDesc = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text("Add", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddForm = false }) {
                        Text("Cancel", color = EmeraldPrimary)
                    }
                }
            )
        }
    }
}
