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
import com.example.data.Budget
import com.example.data.Goal
import com.example.ui.theme.*

@Composable
fun GoalsBudgetsScreen(
    viewModel: FinanceViewModel
) {
    val budgets by viewModel.budgets.collectAsState()
    val goals by viewModel.goals.collectAsState()
    val aiCoach by viewModel.aiCoaching.collectAsState()

    var showAddBudgetDialog by remember { mutableStateOf(false) }
    var budgetCategory by remember { mutableStateOf("") }
    var budgetLimit by remember { mutableStateOf("") }

    var showAddGoalDialog by remember { mutableStateOf(false) }
    var goalName by remember { mutableStateOf("") }
    var goalTarget by remember { mutableStateOf("") }
    var goalTargetDate by remember { mutableStateOf("") }

    var showDepositDialog by remember { mutableStateOf(false) }
    var selectedGoalForDeposit by remember { mutableStateOf<Goal?>(null) }
    var depositAmount by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("goals_budgets_screen")
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // --- SECTION 1: SMART BUDGETS ---
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Smart Category Budgets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { showAddBudgetDialog = true }) {
                    Icon(Icons.Default.AddCircle, contentDescription = "Add Budget", tint = EmeraldPrimary)
                }
            }
        }

        // --- AI Budget Prediction Banner ---
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "AI Prediction",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "AI Budget Predictor Engine",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (aiCoach.alertMessage.contains("exceeded")) aiCoach.alertMessage 
                                   else "Based on current spending trends, you are predicted to stay 92% within budget this month. Avoid shopping sprees during weekends.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        items(budgets) { budget ->
            val ratio = (budget.spentAmount / budget.limitAmount).coerceIn(0.0, 1.0).toFloat()
            val ratioColor = if (ratio >= 1.0) EmeraldAlertRed 
                             else if (ratio >= 0.8) EmeraldAlertOrange 
                             else EmeraldPrimary

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (budget.category.lowercase()) {
                                    "food" -> Icons.Default.Fastfood
                                    "fuel" -> Icons.Default.LocalGasStation
                                    "shopping" -> Icons.Default.ShoppingCart
                                    "medical" -> Icons.Default.MedicalServices
                                    "utilities" -> Icons.Default.ElectricalServices
                                    else -> Icons.Default.Category
                                },
                                contentDescription = "Budget Icon",
                                tint = ratioColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = budget.category,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(
                            onClick = { viewModel.deleteBudget(budget.id) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = EmeraldAlertRed.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Spent ₹${String.format("%,.0f", budget.spentAmount)} of ₹${String.format("%,.0f", budget.limitAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${(ratio * 100).toInt()}% Used",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = ratioColor
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = ratioColor,
                        trackColor = MaterialTheme.colorScheme.surface
                    )
                }
            }
        }

        // --- SECTION 2: SAVINGS GOALS ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Smart Savings Goals",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { showAddGoalDialog = true }) {
                    Icon(Icons.Default.AddCircle, contentDescription = "Add Goal", tint = EmeraldPrimary)
                }
            }
        }

        items(goals) { goal ->
            val ratio = (goal.savedAmount / goal.targetAmount).coerceIn(0.0, 1.0).toFloat()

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
                            Icon(
                                imageVector = when (goal.name.lowercase()) {
                                    "emergency fund" -> Icons.Default.Shield
                                    "new laptop" -> Icons.Default.Laptop
                                    "family trip" -> Icons.Default.FlightTakeoff
                                    else -> Icons.Default.Savings
                                },
                                contentDescription = "Goal Icon",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = goal.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(
                            onClick = { viewModel.deleteGoal(goal) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = EmeraldAlertRed.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Saved ₹${String.format("%,.0f", goal.savedAmount)} of ₹${String.format("%,.0f", goal.targetAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Target: ${goal.targetDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldTextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = EmeraldPrimary,
                        trackColor = MaterialTheme.colorScheme.surface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // AI Suggestion Text
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = goal.aiAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldTextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Fund/Deposit Buttons
                    Button(
                        onClick = {
                            selectedGoalForDeposit = goal
                            showDepositDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Payment, contentDescription = "Fund")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Funds from Savings", color = Color.White)
                    }
                }
            }
        }
    }

    // Add Budget dialog
    if (showAddBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showAddBudgetDialog = false },
            title = { Text("Configure Category Budget", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = budgetCategory,
                        onValueChange = { budgetCategory = it },
                        label = { Text("Category (e.g. Food, Fuel, etc.)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = budgetLimit,
                        onValueChange = { budgetLimit = it },
                        label = { Text("Limit Amount (₹)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val limit = budgetLimit.toDoubleOrNull() ?: 0.0
                        if (budgetCategory.isNotEmpty() && limit > 0) {
                            viewModel.addBudget(budgetCategory, limit)
                            showAddBudgetDialog = false
                            budgetCategory = ""
                            budgetLimit = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBudgetDialog = false }) {
                    Text("Cancel", color = EmeraldPrimary)
                }
            }
        )
    }

    // Add Goal dialog
    if (showAddGoalDialog) {
        AlertDialog(
            onDismissRequest = { showAddGoalDialog = false },
            title = { Text("New Savings Goal", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = goalName,
                        onValueChange = { goalName = it },
                        label = { Text("Goal Name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = goalTarget,
                        onValueChange = { goalTarget = it },
                        label = { Text("Target Amount (₹)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = goalTargetDate,
                        onValueChange = { goalTargetDate = it },
                        label = { Text("Target Completion Month (e.g. Dec 2026)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = goalTarget.toDoubleOrNull() ?: 0.0
                        if (goalName.isNotEmpty() && target > 0) {
                            viewModel.addGoal(goalName, target, goalTargetDate.ifEmpty { "Dec 2026" })
                            showAddGoalDialog = false
                            goalName = ""
                            goalTarget = ""
                            goalTargetDate = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Create", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddGoalDialog = false }) {
                    Text("Cancel", color = EmeraldPrimary)
                }
            }
        )
    }

    // Goal Deposit dialog
    if (showDepositDialog && selectedGoalForDeposit != null) {
        AlertDialog(
            onDismissRequest = { showDepositDialog = false },
            title = { Text("Allocate Funds to ${selectedGoalForDeposit!!.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Transfer money from your Savings Account directly into this goal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldTextMuted
                    )
                    OutlinedTextField(
                        value = depositAmount,
                        onValueChange = { depositAmount = it },
                        label = { Text("Amount (₹)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = depositAmount.toDoubleOrNull() ?: 0.0
                        if (amount > 0) {
                            viewModel.depositToGoal(selectedGoalForDeposit!!, amount)
                            showDepositDialog = false
                            selectedGoalForDeposit = null
                            depositAmount = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Transfer Now", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDepositDialog = false }) {
                    Text("Cancel", color = EmeraldPrimary)
                }
            }
        )
    }
}
