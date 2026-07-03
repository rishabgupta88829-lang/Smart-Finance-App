package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FinanceRepository
import com.example.ui.*
import com.example.ui.components.VoiceCommandDialog
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainLayout()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainLayout() {
    val context = LocalContext.current
    val repository = remember { FinanceRepository.getInstance(context) }
    
    // ViewModel setup
    val viewModel: FinanceViewModel = viewModel(
        factory = FinanceViewModelFactory(
            application = context.applicationContext as android.app.Application,
            repository = repository
        )
    )

    var currentScreenTab by remember { mutableStateOf(0) } // 0=Dashboard, 1=Txns, 2=Family, 3=Goals/Budgets, 4=Accounts, 5=AI Coach
    var showVoiceDialog by remember { mutableStateOf(false) }
    var voiceFeedbackText by remember { mutableStateOf<String?>(null) }
    var showSecurityLock by remember { mutableStateOf(true) } // Enable passcode simulation on cold start

    // Pin Keypad code state
    var enteredPin by remember { mutableStateOf("") }
    val correctPin = "1234"

    if (showSecurityLock) {
        // --- 1. PREMIUM DARK EMERALD PIN SECURITY LOCK SCREEN ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(EmeraldBackground)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Glow Shield Icon
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(EmeraldPrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Shield Locked",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Smart Finance AI Security",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Biometric Passcode Verification",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldTextMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(32.dp))

                // PIN dots indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx < enteredPin.length) EmeraldPrimary 
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(44.dp))

                // Passcode Keyboard Grid (3x4)
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    val keys = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("fingerprint", "0", "delete")
                    )

                    keys.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        .clickable {
                                            when (key) {
                                                "delete" -> {
                                                    if (enteredPin.isNotEmpty()) {
                                                        enteredPin = enteredPin.dropLast(1)
                                                    }
                                                }
                                                "fingerprint" -> {
                                                    // Simulate instant biometric scan success!
                                                    enteredPin = "1234"
                                                }
                                                else -> {
                                                    if (enteredPin.length < 4) {
                                                        enteredPin += key
                                                    }
                                                }
                                            }

                                            // Trigger unlock check
                                            if (enteredPin == correctPin) {
                                                showSecurityLock = false
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (key) {
                                        "delete" -> Icon(Icons.Default.Backspace, "Clear", tint = Color.White)
                                        "fingerprint" -> Icon(Icons.Default.Fingerprint, "Biometric Scan", tint = EmeraldPrimary, modifier = Modifier.size(28.dp))
                                        else -> Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 22.sp,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Hint: Enter '1234' or tap fingerprint icon",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldTextMuted
                )
            }
        }
    } else {
        // --- 2. MAIN APPLICATION INTERFACE SCROLL WITH APPBARS ---
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = "Logo",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (currentScreenTab) {
                                    0 -> "Smart Finance Dashboard"
                                    1 -> "Transaction Hub"
                                    2 -> "Family Shared"
                                    3 -> "Budgets & Goals"
                                    4 -> "Wallets & Accounts"
                                    else -> "Gemini AI Coach"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                    },
                    actions = {
                        // Persistent floating voice assistant launcher button at top bar
                        IconButton(
                            onClick = { showVoiceDialog = true },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary.copy(alpha = 0.15f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice Assistant Launcher",
                                tint = EmeraldPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = EmeraldBackground
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = EmeraldBackground,
                    contentColor = EmeraldPrimary
                ) {
                    val navItems = listOf(
                        Triple("Dashboard", Icons.Default.SpaceDashboard, 0),
                        Triple("Txns", Icons.Default.ReceiptLong, 1),
                        Triple("Family", Icons.Default.Groups, 2),
                        Triple("Budgets", Icons.Default.TrackChanges, 3),
                        Triple("Accounts", Icons.Default.AccountBalanceWallet, 4),
                        Triple("AI Coach", Icons.Default.Psychology, 5)
                    )

                    navItems.forEach { item ->
                        val isSelected = currentScreenTab == item.third
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { currentScreenTab = item.third },
                            icon = {
                                Icon(
                                    imageVector = item.second,
                                    contentDescription = item.first,
                                    tint = if (isSelected) EmeraldPrimary else EmeraldTextMuted
                                )
                            },
                            label = {
                                Text(
                                    text = item.first,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) EmeraldPrimary else EmeraldTextMuted
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = EmeraldSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(EmeraldBackground)
            ) {
                // Render corresponding screen based on state tab
                when (currentScreenTab) {
                    0 -> DashboardScreen(
                        viewModel = viewModel,
                        onNavigateToTab = { currentScreenTab = it }
                    )
                    1 -> TransactionScreen(viewModel = viewModel)
                    2 -> FamilyScreen(viewModel = viewModel)
                    3 -> GoalsBudgetsScreen(viewModel = viewModel)
                    4 -> AccountsScreen(viewModel = viewModel)
                    5 -> AICoachScreen(
                        viewModel = viewModel,
                        onVoiceClick = { showVoiceDialog = true }
                    )
                }

                // Voice feedback overlay message
                voiceFeedbackText?.let { feedback ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldPrimary)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = feedback,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = { voiceFeedbackText = null },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Voice processing dialog sheet ---
    if (showVoiceDialog) {
        val isLoading by viewModel.isLoadingAiResponse.collectAsState()
        VoiceCommandDialog(
            onDismiss = { showVoiceDialog = false },
            onVoiceCommandSubmit = { command ->
                viewModel.processVoiceCommand(command) { feedback ->
                    voiceFeedbackText = feedback
                }
            },
            isLoading = isLoading
        )
    }
}
