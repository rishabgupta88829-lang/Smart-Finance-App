package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Account
import com.example.data.Transaction
import com.example.ui.theme.*

@Composable
fun DashboardScreen(
    viewModel: FinanceViewModel,
    onNavigateToTab: (Int) -> Unit
) {
    val isBusinessMode by viewModel.isBusinessMode.collectAsState()
    val transactions by viewModel.filteredTransactions.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val aiCoach by viewModel.aiCoaching.collectAsState()
    val isRefreshingCoach by viewModel.isRefreshingCoach.collectAsState()

    // Calculating summary values
    val totalBalance = accounts.sumOf { it.balance }
    val businessBalance = accounts.find { it.type == "Business Account" }?.balance ?: 0.0
    val displayBalance = if (isBusinessMode) businessBalance else (totalBalance - businessBalance)

    val totalIncome = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val savings = (totalIncome - totalExpense).coerceAtLeast(0.0)

    val totalBudgetLimit = budgets.sumOf { it.limitAmount }
    val totalBudgetSpent = budgets.sumOf { it.spentAmount }
    val budgetLeft = (totalBudgetLimit - totalBudgetSpent).coerceAtLeast(0.0)

    // Demo notification alerts
    val alerts = remember(aiCoach) {
        listOf(
            aiCoach.alertMessage,
            "Electricity bill (BESCOM) of ₹3,200 due in 3 days.",
            "Unusual weekend spending detected in category 'Shopping'."
        ).filter { it.isNotEmpty() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen")
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // --- 1. Mode Selector Slider (Personal vs Business Mode) ---
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!isBusinessMode) EmeraldPrimary else Color.Transparent)
                        .clickable { if (isBusinessMode) viewModel.toggleBusinessMode() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Personal Icon",
                            tint = if (!isBusinessMode) Color.White else EmeraldTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Family Mode",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (!isBusinessMode) Color.White else EmeraldTextMuted
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isBusinessMode) EmeraldAccentBlue else Color.Transparent)
                        .clickable { if (!isBusinessMode) viewModel.toggleBusinessMode() }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.BusinessCenter,
                            contentDescription = "Business Icon",
                            tint = if (isBusinessMode) Color.White else EmeraldTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Business Mode",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isBusinessMode) Color.White else EmeraldTextMuted
                        )
                    }
                }
            }
        }

        // --- 2. Beautiful Balance Hero Card ---
        item {
            val gradientBrush = if (isBusinessMode) {
                Brush.verticalGradient(colors = listOf(Color(0xFF1E3A8A), Color(0xFF1E293B)))
            } else {
                Brush.verticalGradient(colors = listOf(EmeraldPrimary, EmeraldTertiary))
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("balance_hero_card"),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .background(gradientBrush)
                        .padding(24.dp)
                        .fillMaxWidth()
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isBusinessMode) "BUSINESS NET BALANCE" else "FAMILY TOTAL BALANCE",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isBusinessMode) Color(0xFF93C5FD) else EmeraldOnSurface.copy(alpha = 0.8f),
                                letterSpacing = 1.sp
                            )
                            Icon(
                                imageVector = if (isBusinessMode) Icons.Default.Business else Icons.Default.AccountBalance,
                                contentDescription = "Balance Type Icon",
                                tint = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "₹${String.format("%,.2f", displayBalance)}",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // In/Out Stats Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.TrendingUp,
                                        contentDescription = "Income Icon",
                                        tint = EmeraldSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isBusinessMode) "Sales" else "Income",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                                Text(
                                    text = "₹${String.format("%,.0f", totalIncome)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.TrendingDown,
                                        contentDescription = "Expenses Icon",
                                        tint = EmeraldAlertRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Expenses",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                                Text(
                                    text = "₹${String.format("%,.0f", totalExpense)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Savings,
                                        contentDescription = "Savings Icon",
                                        tint = EmeraldSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isBusinessMode) "Profit" else "Savings",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                                Text(
                                    text = "₹${String.format("%,.0f", savings)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- 3. AI Coach Widget Banner ---
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToTab(5) } // Navigate to AI Chat / Coaching Tab
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = "AI Coach",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "AI Financial Coaching Insight",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Coaching Score Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(EmeraldPrimary.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${aiCoach.healthScore} Score",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = aiCoach.savingTips.firstOrNull() ?: "Analyze your spending habits now dynamically.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap for coaching reports & full advice",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Go",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // --- 4. Accounts Horizontal Carousel ---
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Wallets & Accounts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { onNavigateToTab(4) }) { // Navigate to Accounts Configuration
                        Text("Manage", color = EmeraldPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(accounts) { account ->
                        AccountItemCard(account = account)
                    }
                }
            }
        }

        // --- 5. Real-Time Smart Alerts (Upcoming bills, exceeding budgets) ---
        if (alerts.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "Actionable Smart Alerts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        alerts.forEachIndexed { idx, alertText ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (idx == 0) EmeraldAlertRed.copy(alpha = 0.1f)
                                        else EmeraldAlertOrange.copy(alpha = 0.1f)
                                    )
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (idx == 0) Icons.Default.Error else Icons.Default.NotificationImportant,
                                    contentDescription = "Alert Icon",
                                    tint = if (idx == 0) EmeraldAlertRed else EmeraldAlertOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = alertText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (idx == 0) EmeraldAlertRed else EmeraldAlertOrange,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- 6. Quick Recent AI-Categorized Transactions ---
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Transactions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { onNavigateToTab(1) }) { // Navigate to Transactions hub
                        Text("View All", color = EmeraldPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (transactions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No transactions found.", color = EmeraldTextMuted)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        transactions.take(4).forEach { tx ->
                            RecentTransactionRow(transaction = tx, viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountItemCard(account: Account) {
    val isCC = account.type == "Credit Card"
    val isBus = account.type == "Business Account"
    
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isBus) Color(0xFF1E293B) else MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier
            .width(160.dp)
            .height(115.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                    contentDescription = "Wallet Icon",
                    tint = if (isBus) EmeraldAccentBlue else EmeraldPrimary,
                    modifier = Modifier.size(20.dp)
                )

                if (account.accountNumberSuffix.isNotEmpty()) {
                    Text(
                        text = "••${account.accountNumberSuffix}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldTextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Column {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isBus) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "₹${String.format("%,.0f", account.balance)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isCC) EmeraldAlertRed else EmeraldSecondary
                )
            }
        }
    }
}

@Composable
fun RecentTransactionRow(
    transaction: Transaction,
    viewModel: FinanceViewModel
) {
    val isIncome = transaction.type == "INCOME"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon Container
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (isIncome) EmeraldPrimary.copy(alpha = 0.15f)
                    else EmeraldAlertRed.copy(alpha = 0.15f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when (transaction.category.lowercase()) {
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
                tint = if (isIncome) EmeraldPrimary else EmeraldAlertRed,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Text Info Column
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = transaction.merchantName.ifEmpty { transaction.description },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${if (isIncome) "+" else "-"}₹${String.format("%,.0f", transaction.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isIncome) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = transaction.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldTextMuted
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    
                    // AI Categorized Badge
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
                        text = "• ${transaction.memberName}",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = EmeraldTextMuted
                    )
                }

                Text(
                    text = transaction.accountName,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = EmeraldTextMuted
                )
            }
        }
    }
}
