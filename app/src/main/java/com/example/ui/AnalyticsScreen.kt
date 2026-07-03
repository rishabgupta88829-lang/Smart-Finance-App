package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertChart
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Transaction
import com.example.ui.theme.*

@Composable
fun AnalyticsScreen(
    viewModel: FinanceViewModel
) {
    val isBusinessMode by viewModel.isBusinessMode.collectAsState()
    val transactions by viewModel.filteredTransactions.collectAsState()

    // Aggregate category-wise expenses
    val expensesByCategory = remember(transactions) {
        val map = mutableMapOf<String, Double>()
        transactions.filter { it.type == "EXPENSE" }.forEach { tx ->
            val existing = map[tx.category] ?: 0.0
            map[tx.category] = existing + tx.amount
        }
        map.toList().sortedByDescending { it.second }
    }

    val totalExpenses = expensesByCategory.sumOf { it.second }

    // Color list for pie wedges
    val wedgeColors = listOf(
        EmeraldPrimary,
        EmeraldSecondary,
        EmeraldTertiary,
        EmeraldAlertOrange,
        EmeraldAccentBlue,
        Color(0xFF8B5CF6), // Purple
        Color(0xFFEC4899)  // Pink
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("analytics_screen")
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isBusinessMode) "Business Analytics & GST" else "Family Expense Breakdown",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // --- SECTION 1: NATIVE CANVAS PIE CHART ---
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
                    Text(
                        text = "Outflow Distribution",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    if (totalExpenses == 0.0) {
                        Box(
                            modifier = Modifier
                                .height(200.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No expenses recorded to analyze.", color = EmeraldTextMuted)
                        }
                    } else {
                        // Drawing the Pie Chart natively on Compose Canvas
                        Box(
                            modifier = Modifier.size(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(180.dp)) {
                                var startAngle = -90f
                                expensesByCategory.forEachIndexed { idx, pair ->
                                    val sweepAngle = ((pair.second / totalExpenses) * 360f).toFloat()
                                    val color = wedgeColors[idx % wedgeColors.size]
                                    
                                    drawArc(
                                        color = color,
                                        startAngle = startAngle,
                                        sweepAngle = sweepAngle,
                                        useCenter = true,
                                        size = Size(size.width, size.height)
                                    )
                                    startAngle += sweepAngle
                                }

                                // Create a hollow center ring for "Donut" effect (elegant Material Design)
                                drawCircle(
                                    color = EmeraldSurface, // Matches surface background
                                    radius = size.width / 4f
                                )
                            }

                            // Center text
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Total",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldTextMuted
                                )
                                Text(
                                    text = "₹${String.format("%,.0f", totalExpenses)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Legends layout grid
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            expensesByCategory.forEachIndexed { idx, pair ->
                                val color = wedgeColors[idx % wedgeColors.size]
                                val percentage = (pair.second / totalExpenses) * 100

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = pair.first,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }

                                    Text(
                                        text = "₹${String.format("%,.0f", pair.second)} (${String.format("%.1f", percentage)}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldTextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- SECTION 2: DYNAMIC BAR CHART FOR INCOME VS EXPENSE ---
        item {
            val totalInflow = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
            val totalOutflow = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Cash Flow Analytics",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Live comparative Bar charts
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        val maxVal = maxOf(totalInflow, totalOutflow, 1.0)
                        val inflowHeightRatio = (totalInflow / maxVal).toFloat()
                        val outflowHeightRatio = (totalOutflow / maxVal).toFloat()

                        // Inflow Bar
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Text(
                                text = "₹${String.format("%,.0f", totalInflow)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .fillMaxHeight(inflowHeightRatio.coerceAtLeast(0.05f))
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(EmeraldPrimary)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Inflow",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldTextMuted
                            )
                        }

                        // Outflow Bar
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Text(
                                text = "₹${String.format("%,.0f", totalOutflow)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldAlertRed
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .fillMaxHeight(outflowHeightRatio.coerceAtLeast(0.05f))
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(EmeraldAlertRed)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Outflow",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldTextMuted
                            )
                        }
                    }
                }
            }
        }

        // --- SECTION 3: BUSINESS EXCLUSIVE TAX/GST STATEMENT ---
        if (isBusinessMode) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.BusinessCenter,
                                contentDescription = "GST",
                                tint = EmeraldAccentBlue
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "GST-Ready P&L Statement (Simulated)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val totalSales = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
                        val totalExpenses = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                        val taxableIncome = (totalSales - totalExpenses).coerceAtLeast(0.0)
                        val estimatedGST = taxableIncome * 0.18 // 18% GST tier

                        Text(
                            text = "• Gross Sales: ₹${String.format("%,.2f", totalSales)}\n" +
                                   "• Deductible Business Outflow: ₹${String.format("%,.2f", totalExpenses)}\n" +
                                   "• Net Taxable Profits: ₹${String.format("%,.2f", taxableIncome)}\n" +
                                   "• Est. GST Liability (18% Slab): ₹${String.format("%,.2f", estimatedGST)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldTextMuted,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldAccentBlue.copy(alpha = 0.15f))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "GST Report export ready. Go to Web Dashboard or tap download to get details.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
