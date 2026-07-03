package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.Account
import com.example.data.Budget
import com.example.data.FamilyMember
import com.example.data.FinanceRepository
import com.example.data.GeminiAiController
import com.example.data.Goal
import com.example.data.Transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.regex.Pattern

class FinanceViewModel(
    application: Application,
    private val repository: FinanceRepository
) : AndroidViewModel(application) {

    // --- Core State Flows ---
    val allTransactions: StateFlow<List<Transaction>> = repository.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<Account>> = repository.getAllAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<Budget>> = repository.getAllBudgets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<Goal>> = repository.getAllGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val familyMembers: StateFlow<List<FamilyMember>> = repository.getAllFamilyMembers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Mode / Toggle States ---
    private val _isBusinessMode = MutableStateFlow(false)
    val isBusinessMode: StateFlow<Boolean> = _isBusinessMode.asStateFlow()

    fun toggleBusinessMode() {
        _isBusinessMode.value = !_isBusinessMode.value
    }

    // Filtered transactions based on business/personal mode
    val filteredTransactions: StateFlow<List<Transaction>> = combine(
        allTransactions,
        isBusinessMode
    ) { txs, isBus ->
        txs.filter { it.isBusiness == isBus }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active UI Chat State ---
    data class ChatMessage(val sender: String, val text: String, val timestamp: Long = System.currentTimeMillis())
    
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(listOf(
        ChatMessage("gemini", "Hello! I am your AI Financial Assistant. Ask me anything about your family or business expenses, budgets, or savings goals! Try typing or using voice in English, Hindi, or Hinglish.")
    ))
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isLoadingAiResponse = MutableStateFlow(false)
    val isLoadingAiResponse: StateFlow<Boolean> = _isLoadingAiResponse.asStateFlow()

    // --- AI Coaching Metrics State ---
    data class AiCoachingResult(
        val healthScore: Int = 78,
        val savingTips: List<String> = listOf(
            "Set aside ₹3,500 by limiting weekend dinners at Swiggy.",
            "Transfer ₹5,000 to your Emergency Fund on the 1st of every month.",
            "Consider canceling your unused Spotify subscription."
        ),
        val cashFlowPrediction: String = "Based on your income of ₹58,000 and current monthly expenses, you are on track to save ₹14,700 next month.",
        val unnecessaryExpenses: List<String> = listOf("Frequent Swiggy meals (₹3,450 total)", "Impulsive Amazon shopping (₹5,950 total)"),
        val alertMessage: String = "Warning: Your Shopping budget is currently exceeded by ₹1,450."
    )

    private val _aiCoaching = MutableStateFlow(AiCoachingResult())
    val aiCoaching: StateFlow<AiCoachingResult> = _aiCoaching.asStateFlow()

    private val _isRefreshingCoach = MutableStateFlow(false)
    val isRefreshingCoach: StateFlow<Boolean> = _isRefreshingCoach.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDatabaseIfEmpty()
            generateAiCoachingAdvice()
        }
    }

    // --- Business Functions ---

    fun addManualTransaction(
        amount: Double,
        description: String,
        category: String,
        type: String,
        accountName: String,
        isBusiness: Boolean = false,
        memberName: String = "Self",
        merchantName: String = ""
    ) {
        viewModelScope.launch {
            repository.addTransaction(
                Transaction(
                    amount = amount,
                    description = description,
                    category = category,
                    type = type,
                    accountName = accountName,
                    isBusiness = isBusiness,
                    memberName = memberName,
                    merchantName = merchantName
                )
            )
            // Re-analyze after additions
            generateAiCoachingAdvice()
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            generateAiCoachingAdvice()
        }
    }

    fun addAccount(name: String, type: String, balance: Double, suffix: String = "") {
        viewModelScope.launch {
            repository.addAccount(Account(name = name, type = type, balance = balance, accountNumberSuffix = suffix))
        }
    }

    fun addBudget(category: String, limit: Double) {
        viewModelScope.launch {
            repository.addBudget(Budget(category = category, limitAmount = limit, spentAmount = 0.0))
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch {
            repository.deleteBudgetById(id)
        }
    }

    fun addGoal(name: String, targetAmount: Double, targetDate: String) {
        viewModelScope.launch {
            repository.addGoal(
                Goal(
                    name = name,
                    targetAmount = targetAmount,
                    savedAmount = 0.0,
                    targetDate = targetDate,
                    aiAdvice = "AI Advice: Save ₹${(targetAmount / 12).toInt()}/month to achieve this by $targetDate."
                )
            )
        }
    }

    fun depositToGoal(goal: Goal, amount: Double) {
        viewModelScope.launch {
            if (goal.savedAmount + amount <= goal.targetAmount) {
                repository.updateGoal(goal.copy(savedAmount = goal.savedAmount + amount))
                // Deduct from Savings Account
                val savings = accounts.value.find { it.name == "Savings Account" }
                if (savings != null) {
                    repository.updateAccount(savings.copy(balance = savings.balance - amount))
                }
            }
        }
    }

    fun deleteGoal(goal: Goal) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
        }
    }

    fun addFamilyMember(name: String, role: String, inviteCode: String) {
        viewModelScope.launch {
            repository.addFamilyMember(FamilyMember(name = name, role = role, inviteCode = inviteCode))
        }
    }

    fun removeFamilyMember(member: FamilyMember) {
        viewModelScope.launch {
            repository.removeFamilyMember(member)
        }
    }

    // --- Voice Command & Chat AI Processing ---

    fun sendChatMessage(text: String) {
        if (text.trim().isEmpty()) return
        
        // Add User Message
        _chatMessages.value = _chatMessages.value + ChatMessage("user", text)
        _isLoadingAiResponse.value = true

        viewModelScope.launch {
            val transactionsText = filteredTransactions.value.take(15).joinToString("\n") { 
                "${it.type} of ₹${it.amount} on category ${it.category} (${it.description}) on timestamp ${it.timestamp}"
            }
            val accountsText = accounts.value.joinToString("\n") { "${it.name}: ₹${it.balance}" }
            val budgetsText = budgets.value.joinToString("\n") { "${it.category} spent ₹${it.spentAmount} of limit ₹${it.limitAmount}" }
            val goalsText = goals.value.joinToString("\n") { "${it.name} saved ₹${it.savedAmount} of target ₹${it.targetAmount}" }

            val systemPrompt = """
                You are a Smart AI Family & Personal Finance Assistant. 
                Answer the user's question accurately in English, Hindi, or Hinglish (Hindi written in Latin script) as appropriate to the query.
                You have access to the user's live financial data:
                Accounts Balance:
                $accountsText
                
                Budgets Status:
                $budgetsText
                
                Savings Goals:
                $goalsText
                
                Recent Transactions:
                $transactionsText

                Be concise, empathetic, and clear. Avoid listing raw markdown headers where unnecessary. Speak like a friendly financial coach or Chartered Accountant.
            """.trimIndent()

            val aiResponse = GeminiAiController.generateText(prompt = text, systemInstruction = systemPrompt)
            
            val cleanResponse = if (aiResponse == "API_KEY_MISSING") {
                getSimulatedChatResponse(text)
            } else {
                aiResponse
            }

            _chatMessages.value = _chatMessages.value + ChatMessage("gemini", cleanResponse)
            _isLoadingAiResponse.value = false
        }
    }

    fun processVoiceCommand(voiceText: String, onProcessed: (String) -> Unit) {
        if (voiceText.trim().isEmpty()) return
        
        _isLoadingAiResponse.value = true
        viewModelScope.launch {
            val systemPrompt = """
                You are a parser that extracts transaction details from a voice command or spoken message.
                The command could be in English, Hindi, or Hinglish.
                Examples:
                "500 rupaye grocery add karo" -> {"amount": 500, "description": "Grocery Shopping", "category": "Food", "type": "EXPENSE", "accountName": "UPI Wallet"}
                "Salary 30000 receive hui" -> {"amount": 30000, "description": "Salary Credited", "category": "Income", "type": "INCOME", "accountName": "Savings Account"}
                "Fuel expense 1200" -> {"amount": 1200, "description": "Fuel Refill", "category": "Fuel", "type": "EXPENSE", "accountName": "Credit Card"}
                "1500 electricity bill business" -> {"amount": 1500, "description": "Electric Bill", "category": "Utilities", "type": "EXPENSE", "accountName": "Business Account", "isBusiness": true}

                You MUST return a JSON block containing ONLY the following keys:
                - amount: Double
                - description: String
                - category: String (Choose from "Food", "Fuel", "Shopping", "Medical", "Utilities", "Entertainment", "Personal Transfer", "Income")
                - type: String (Either "INCOME" or "EXPENSE")
                - accountName: String (Choose one from "Savings Account", "Cash Wallet", "UPI Wallet", "Credit Card", "Business Account")
                - isBusiness: Boolean (true if business mode is mentioned, false otherwise)

                Respond ONLY with valid JSON. No markdown code blocks, no other text.
            """.trimIndent()

            val response = GeminiAiController.generateText(prompt = voiceText, systemInstruction = systemPrompt, responseJson = true)
            
            if (response == "API_KEY_MISSING") {
                // Parse locally as robust fallback
                parseVoiceLocally(voiceText, onProcessed)
            } else {
                try {
                    val cleanedJson = response.trim().removeSurrounding("```json", "```").trim()
                    val jsonObj = JSONObject(cleanedJson)
                    val amount = jsonObj.optDouble("amount", 0.0)
                    val desc = jsonObj.optString("description", "Voice Transaction")
                    val cat = jsonObj.optString("category", "Shopping")
                    val type = jsonObj.optString("type", "EXPENSE")
                    val acc = jsonObj.optString("accountName", "UPI Wallet")
                    val isBus = jsonObj.optBoolean("isBusiness", _isBusinessMode.value)

                    if (amount > 0) {
                        addManualTransaction(amount, desc, cat, type, acc, isBus)
                        onProcessed("Successfully added voice entry: ₹$amount for $desc in $cat via $acc.")
                    } else {
                        onProcessed("Could not find a valid transaction amount. Try saying something like '500 rupees added to savings'.")
                    }
                } catch (e: Exception) {
                    parseVoiceLocally(voiceText, onProcessed)
                }
            }
            _isLoadingAiResponse.value = false
        }
    }

    private fun parseVoiceLocally(voiceText: String, onProcessed: (String) -> Unit) {
        val lower = voiceText.lowercase()
        // Simple regex amount extractor
        val amountRegex = Pattern.compile("([0-9]+)")
        val matcher = amountRegex.matcher(lower)
        val amount = if (matcher.find()) matcher.group(1)?.toDoubleOrNull() ?: 0.0 else 0.0

        if (amount == 0.0) {
            onProcessed("Simulated (Local Fallback): Could not parse amount. Please state an amount like '₹1200 petrol expense'.")
            return
        }

        var category = "Shopping"
        var desc = "Voice Transaction"
        var type = "EXPENSE"
        var account = "UPI Wallet"

        if (lower.contains("food") || lower.contains("grocery") || lower.contains("swiggy") || lower.contains("dinner") || lower.contains("lunch") || lower.contains("khana")) {
            category = "Food"
            desc = "Food / Grocery"
        } else if (lower.contains("petrol") || lower.contains("fuel") || lower.contains("diesel") || lower.contains("gaadi")) {
            category = "Fuel"
            desc = "Fuel Refill"
            account = "Credit Card"
        } else if (lower.contains("salary") || lower.contains("receive") || lower.contains("income") || lower.contains("kamayi")) {
            category = "Income"
            desc = "Salary Credited"
            type = "INCOME"
            account = "Savings Account"
        } else if (lower.contains("medical") || lower.contains("dawai") || lower.contains("hospital") || lower.contains("doctor")) {
            category = "Medical"
            desc = "Medical Expense"
        } else if (lower.contains("electricity") || lower.contains("bijli") || lower.contains("bill") || lower.contains("rent")) {
            category = "Utilities"
            desc = "Utilities Bill"
            account = "Savings Account"
        }

        addManualTransaction(amount, desc, category, type, account, _isBusinessMode.value)
        onProcessed("Voice Entry (Fallback Added): ₹$amount for $desc in $category via $account.")
    }

    // --- Generate Coaching Reports dynamically ---

    fun generateAiCoachingAdvice() {
        _isRefreshingCoach.value = true
        viewModelScope.launch {
            val accountsSummary = accounts.value.joinToString { "${it.name}: ₹${it.balance}" }
            val budgetsSummary = budgets.value.joinToString { "${it.category} Budget: ₹${it.spentAmount} of ₹${it.limitAmount}" }
            val goalsSummary = goals.value.joinToString { "${it.name} Goal: ₹${it.savedAmount} of ₹${it.targetAmount}" }
            val recentTransactionsSummary = filteredTransactions.value.take(10).joinToString { "${it.type} of ₹${it.amount} on ${it.category} (${it.description})" }

            val systemInstruction = """
                You are a premium AI financial coaching assistant. Analyze the user's financial status and generate a JSON response summarizing their financial health score, tips, prediction, unnecessary expenses, and urgent alerts.
                You MUST return a JSON block containing ONLY the following keys:
                - healthScore: Int (1 to 100)
                - savingTips: List of String (at least 3 practical tips based on the data)
                - cashFlowPrediction: String (prediction about next month savings)
                - unnecessaryExpenses: List of String (identified areas of high spend)
                - alertMessage: String (exceeded budgets or unusual spending)

                Respond ONLY with valid JSON. No markdown tags.
            """.trimIndent()

            val prompt = """
                Accounts: $accountsSummary
                Budgets: $budgetsSummary
                Goals: $goalsSummary
                Recent Transactions: $recentTransactionsSummary
            """.trimIndent()

            val response = GeminiAiController.generateText(prompt = prompt, systemInstruction = systemInstruction, responseJson = true)

            if (response != "API_KEY_MISSING") {
                try {
                    val cleanedJson = response.trim().removeSurrounding("```json", "```").trim()
                    val jsonObj = JSONObject(cleanedJson)
                    val score = jsonObj.optInt("healthScore", 75)
                    
                    val tipsArray = jsonObj.optJSONArray("savingTips")
                    val tipsList = mutableListOf<String>()
                    if (tipsArray != null) {
                        for (i in 0 until tipsArray.length()) {
                            tipsList.add(tipsArray.getString(i))
                        }
                    }

                    val pred = jsonObj.optString("cashFlowPrediction", "Cash flow is looking steady for next month.")
                    
                    val unArray = jsonObj.optJSONArray("unnecessaryExpenses")
                    val unList = mutableListOf<String>()
                    if (unArray != null) {
                        for (i in 0 until unArray.length()) {
                            unList.add(unArray.getString(i))
                        }
                    }

                    val alert = jsonObj.optString("alertMessage", "All budgets within control.")

                    _aiCoaching.value = AiCoachingResult(
                        healthScore = score,
                        savingTips = if (tipsList.isEmpty()) _aiCoaching.value.savingTips else tipsList,
                        cashFlowPrediction = pred,
                        unnecessaryExpenses = if (unList.isEmpty()) _aiCoaching.value.unnecessaryExpenses else unList,
                        alertMessage = alert
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            } else {
                // Run local analysis to give realistic local results!
                calculateLocalMetrics()
            }
            _isRefreshingCoach.value = false
        }
    }

    private fun calculateLocalMetrics() {
        val txs = filteredTransactions.value
        val totalSpent = txs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val totalIncome = txs.filter { it.type == "INCOME" }.sumOf { it.amount }
        
        var score = 80
        val unnecessary = mutableListOf<String>()
        val tips = mutableListOf<String>()
        var alert = "All budgets are healthy!"

        // Food budget check
        val foodExpense = txs.filter { it.type == "EXPENSE" && it.category.lowercase() == "food" }.sumOf { it.amount }
        if (foodExpense > 3000) {
            score -= 10
            unnecessary.add("Swiggy & dining food (₹${foodExpense.toInt()})")
            tips.add("Reduce dining out frequency to save up to ₹1,500.")
        }

        // Shopping budget check
        val shopExpense = txs.filter { it.type == "EXPENSE" && it.category.lowercase() == "shopping" }.sumOf { it.amount }
        if (shopExpense > 5000) {
            score -= 12
            unnecessary.add("Impulse Amazon shopping (₹${shopExpense.toInt()})")
            tips.add("Wait 48 hours before purchasing shopping items to reduce impulse buying.")
            alert = "Shopping budget limit is exceeded by ₹${(shopExpense - 5000).toInt()}"
        }

        if (totalSpent > totalIncome && totalIncome > 0) {
            score -= 15
            tips.add("Critical: Your monthly spending exceeds your income. Prioritize cutting non-essential expenditures.")
        } else {
            tips.add("Excellent! You are spending less than your earnings. Direct the remaining ₹${(totalIncome - totalSpent).toInt()} to your emergency fund.")
        }

        tips.add("Automate ₹2,000 monthly investments into mutual funds for long-term growth.")

        _aiCoaching.value = AiCoachingResult(
            healthScore = score.coerceIn(10, 100),
            savingTips = tips,
            cashFlowPrediction = "With an income of ₹${totalIncome.toInt()} and spending of ₹${totalSpent.toInt()}, you are set to save around ₹${(totalIncome - totalSpent).coerceAtLeast(0.0).toInt()} next month.",
            unnecessaryExpenses = if (unnecessary.isEmpty()) listOf("No high unnecessary spending detected!") else unnecessary,
            alertMessage = alert
        )
    }

    private fun getSimulatedChatResponse(userQuery: String): String {
        val query = userQuery.lowercase()
        return when {
            query.contains("kal") || query.contains("yesterday") -> {
                "Kal aapne total ₹450 Swiggy par kharch kiye aur Priya ne ₹2,400 Amazon shopping par spend kiya. Savings healthy hai!"
            }
            query.contains("food") || query.contains("swiggy") || query.contains("khana") -> {
                "Is mahine abhi tak Food category me total ₹3,450 spent ho chuka hai. Aapka budget limit ₹10,000 hai, so you have ₹6,550 remaining."
            }
            query.contains("budget") || query.contains("bacha") || query.contains("saving") -> {
                "Aapka current budget total ₹45,000 limit me se ₹13,980 utilized ho chuka hai. Shopping budget exceed hone wala hai, baaki categories safe hain."
            }
            query.contains("electricity") || query.contains("bill") || query.contains("due") -> {
                "Aapka BESCOM Electricity bill ₹3,200 already Savings account se auto-pay ho chuka hai. Next bill is due in 25 days."
            }
            query.contains("unnecessary") || query.contains("fuzul") || query.contains("kam") -> {
                "Aapke top unnecessary expenses: \n1. Amazon Shopping (₹5,950)\n2. Swiggy Dinners (₹3,450)\nAgar aap weekend dining half kar dete hain, toh ₹1,800 direct savings badh jayegi!"
            }
            else -> {
                "Aapka net savings rate 25% hai. UPI Wallet and Savings accounts healthy balance dikha rahe hain. Agar koi custom query hai (jaise: 'Fuel expenses are too high?'), toh clarify karein!"
            }
        }
    }

    // --- Simulating SMS imports ---
    private val _smsResult = MutableStateFlow<String?>(null)
    val smsResult: StateFlow<String?> = _smsResult.asStateFlow()

    fun simulateSmsImport(smsText: String) {
        val parsedTransaction = repository.parseSmsBody(smsText)
        if (parsedTransaction != null) {
            viewModelScope.launch {
                repository.addTransaction(parsedTransaction)
                _smsResult.value = "SMS Detected! Imported automatically: ${parsedTransaction.description} of ₹${parsedTransaction.amount} in ${parsedTransaction.category}."
                generateAiCoachingAdvice()
            }
        } else {
            _smsResult.value = "SMS could not be parsed. Ensure it contains transaction text patterns like 'credited', 'debited', 'INR', or 'A/C'."
        }
    }

    fun clearSmsResult() {
        _smsResult.value = null
    }
}

// --- Factory for ViewModel ---

class FinanceViewModelFactory(
    private val application: Application,
    private val repository: FinanceRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FinanceViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
