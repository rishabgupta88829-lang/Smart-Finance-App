package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.regex.Pattern

class FinanceRepository private constructor(context: Context) {

    private val database: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "smart_finance_db"
    )
    .fallbackToDestructiveMigration()
    .build()

    private val dao = database.financeDao()

    companion object {
        @Volatile
        private var INSTANCE: FinanceRepository? = null

        fun getInstance(context: Context): FinanceRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = FinanceRepository(context)
                INSTANCE = instance
                instance
            }
        }
    }

    // --- Seeding Status ---
    suspend fun initializeDatabaseIfEmpty() = withContext(Dispatchers.IO) {
        val existingAccounts = dao.getAllAccounts().first()
        if (existingAccounts.isEmpty()) {
            seedInitialData()
        }
    }

    private suspend fun seedInitialData() {
        // Accounts
        val accounts = listOf(
            Account(name = "Savings Account", type = "Savings Account", balance = 45000.0, accountNumberSuffix = "1234"),
            Account(name = "Cash Wallet", type = "Cash Wallet", balance = 3500.0),
            Account(name = "UPI Wallet", type = "UPI Wallet", balance = 8200.0, accountNumberSuffix = "9080"),
            Account(name = "Credit Card", type = "Credit Card", balance = -12400.0, accountNumberSuffix = "9876"),
            Account(name = "Business Account", type = "Business Account", balance = 120000.0, accountNumberSuffix = "5544")
        )
        accounts.forEach { dao.insertAccount(it) }

        // Budgets
        val budgets = listOf(
            Budget(category = "Food", limitAmount = 10000.0, spentAmount = 3450.0),
            Budget(category = "Fuel", limitAmount = 4000.0, spentAmount = 2180.0),
            Budget(category = "Shopping", limitAmount = 12000.0, spentAmount = 5950.0),
            Budget(category = "Medical", limitAmount = 5000.0, spentAmount = 980.0),
            Budget(category = "Utilities", limitAmount = 8000.0, spentAmount = 3200.0),
            Budget(category = "Entertainment", limitAmount = 6000.0, spentAmount = 1200.0)
        )
        budgets.forEach { dao.insertBudget(it) }

        // Goals
        val goals = listOf(
            Goal(name = "Emergency Fund", targetAmount = 100000.0, savedAmount = 45000.0, targetDate = "Dec 2026", aiAdvice = "AI Tip: Save ₹4,500/month. Avoid shopping during weekends to boost savings by 15%."),
            Goal(name = "New Laptop", targetAmount = 60000.0, savedAmount = 15000.0, targetDate = "Oct 2026", aiAdvice = "AI Tip: Transfer freelance income directly to this goal. Expected completion on target!"),
            Goal(name = "Family Trip", targetAmount = 250000.0, savedAmount = 50000.0, targetDate = "June 2027", aiAdvice = "AI Tip: Pool savings with Priya. Set aside ₹15,000 collectively every month.")
        )
        goals.forEach { dao.insertGoal(it) }

        // Family Members
        val members = listOf(
            FamilyMember(name = "Self", role = "Admin", inviteCode = "ADMIN123"),
            FamilyMember(name = "Priya (Spouse)", role = "Member", inviteCode = "SPOUSE456"),
            FamilyMember(name = "Rohan (Son)", role = "Children", inviteCode = "SON789"),
            FamilyMember(name = "Grandpa", role = "View Only", inviteCode = "GRANDPA1")
        )
        members.forEach { dao.insertFamilyMember(it) }

        // Initial Transactions
        val now = System.currentTimeMillis()
        val dayMs = 24 * 60 * 60 * 1000L
        val transactions = listOf(
            Transaction(amount = 450.0, description = "Dinner at Swiggy", category = "Food", timestamp = now - dayMs * 1, type = "EXPENSE", accountName = "UPI Wallet", memberName = "Self", merchantName = "Swiggy"),
            Transaction(amount = 1200.0, description = "Petrol at Pump", category = "Fuel", timestamp = now - dayMs * 2, type = "EXPENSE", accountName = "Credit Card", memberName = "Self", merchantName = "HP Fuel"),
            Transaction(amount = 2400.0, description = "Shopping at Amazon", category = "Shopping", timestamp = now - dayMs * 3, type = "EXPENSE", accountName = "Credit Card", memberName = "Priya (Spouse)", merchantName = "Amazon"),
            Transaction(amount = 58000.0, description = "Monthly Salary Credited", category = "Income", timestamp = now - dayMs * 4, type = "INCOME", accountName = "Savings Account", memberName = "Self", merchantName = "TechCorp"),
            Transaction(amount = 15000.0, description = "House Rent Paid", category = "Rent", timestamp = now - dayMs * 4, type = "EXPENSE", accountName = "Savings Account", memberName = "Self", merchantName = "Owner"),
            Transaction(amount = 3200.0, description = "Electricity Bill", category = "Utilities", timestamp = now - dayMs * 5, type = "EXPENSE", accountName = "Savings Account", memberName = "Self", merchantName = "BESCOM"),
            Transaction(amount = 12000.0, description = "Freelance UI Project", category = "Income", timestamp = now - dayMs * 6, type = "INCOME", accountName = "Savings Account", memberName = "Self", merchantName = "Upwork Client"),
            Transaction(amount = 500.0, description = "Sent to Rohit", category = "Personal Transfer", timestamp = now - dayMs * 1, type = "EXPENSE", accountName = "UPI Wallet", memberName = "Rohan (Son)", merchantName = "Rohit"),
            Transaction(amount = 980.0, description = "Medicines from Apollo", category = "Medical", timestamp = now - dayMs * 7, type = "EXPENSE", accountName = "UPI Wallet", memberName = "Grandpa", merchantName = "Apollo Pharmacy")
        )
        transactions.forEach { dao.insertTransaction(it) }
    }

    // --- Transaction API Access ---
    fun getAllTransactions(): Flow<List<Transaction>> = dao.getAllTransactions()
    fun getTransactionsByMode(isBusiness: Boolean): Flow<List<Transaction>> = dao.getTransactionsByMode(isBusiness)

    suspend fun addTransaction(transaction: Transaction) = withContext(Dispatchers.IO) {
        dao.insertTransaction(transaction)
        
        // Dynamically adjust account balance based on income/expense
        val adjustment = if (transaction.type == "INCOME") transaction.amount else -transaction.amount
        dao.updateAccountBalance(transaction.accountName, adjustment)

        // Also update spentAmount in corresponding budgets if it's an expense
        if (transaction.type == "EXPENSE") {
            val budgets = dao.getAllBudgets().first()
            val budget = budgets.find { it.category.lowercase() == transaction.category.lowercase() }
            if (budget != null) {
                dao.updateBudget(budget.copy(spentAmount = budget.spentAmount + transaction.amount))
            }
        }
    }

    suspend fun deleteTransaction(transaction: Transaction) = withContext(Dispatchers.IO) {
        dao.deleteTransaction(transaction)
        // Reverse account balance update
        val adjustment = if (transaction.type == "INCOME") -transaction.amount else transaction.amount
        dao.updateAccountBalance(transaction.accountName, adjustment)

        // Reverse budget spend
        if (transaction.type == "EXPENSE") {
            val budgets = dao.getAllBudgets().first()
            val budget = budgets.find { it.category.lowercase() == transaction.category.lowercase() }
            if (budget != null) {
                dao.updateBudget(budget.copy(spentAmount = (budget.spentAmount - transaction.amount).coerceAtLeast(0.0)))
            }
        }
    }

    suspend fun clearAllTransactions() = withContext(Dispatchers.IO) {
        dao.clearAllTransactions()
    }

    // --- Accounts API Access ---
    fun getAllAccounts(): Flow<List<Account>> = dao.getAllAccounts()
    suspend fun addAccount(account: Account) = withContext(Dispatchers.IO) {
        dao.insertAccount(account)
    }
    suspend fun updateAccount(account: Account) = withContext(Dispatchers.IO) {
        dao.updateAccount(account)
    }

    // --- Budgets API Access ---
    fun getAllBudgets(): Flow<List<Budget>> = dao.getAllBudgets()
    suspend fun addBudget(budget: Budget) = withContext(Dispatchers.IO) {
        dao.insertBudget(budget)
    }
    suspend fun updateBudget(budget: Budget) = withContext(Dispatchers.IO) {
        dao.updateBudget(budget)
    }
    suspend fun deleteBudgetById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteBudgetById(id)
    }

    // --- Goals API Access ---
    fun getAllGoals(): Flow<List<Goal>> = dao.getAllGoals()
    suspend fun addGoal(goal: Goal) = withContext(Dispatchers.IO) {
        dao.insertGoal(goal)
    }
    suspend fun updateGoal(goal: Goal) = withContext(Dispatchers.IO) {
        dao.updateGoal(goal)
    }
    suspend fun deleteGoal(goal: Goal) = withContext(Dispatchers.IO) {
        dao.deleteGoal(goal)
    }

    // --- Family Member API Access ---
    fun getAllFamilyMembers(): Flow<List<FamilyMember>> = dao.getAllFamilyMembers()
    suspend fun addFamilyMember(member: FamilyMember) = withContext(Dispatchers.IO) {
        dao.insertFamilyMember(member)
    }
    suspend fun removeFamilyMember(member: FamilyMember) = withContext(Dispatchers.IO) {
        dao.deleteFamilyMember(member)
    }

    // --- SMS Parser System ---
    // Takes an SMS message body and returns a Transaction object or null if not a transaction SMS
    fun parseSmsBody(sms: String): Transaction? {
        val smsLower = sms.lowercase()
        
        // Try to match Amount
        val amountRegex = Pattern.compile("(?i)(?:rs\\.?|inr|amt)\\s*([0-9,]+(?:\\.[0-9]{2})?)")
        val amountMatcher = amountRegex.matcher(sms)
        var amount = 0.0
        if (amountMatcher.find()) {
            amount = amountMatcher.group(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
        } else {
            return null // No amount detected, probably not a transaction SMS
        }

        // Detect type (credit vs debit)
        val isIncome = smsLower.contains("credited") || smsLower.contains("received") || smsLower.contains("added") || smsLower.contains("deposit")
        val isExpense = smsLower.contains("debited") || smsLower.contains("spent") || smsLower.contains("withdrawn") || smsLower.contains("paid") || smsLower.contains("txn")

        if (!isIncome && !isExpense) {
            return null // Neither credit nor debit text pattern matched
        }

        val type = if (isIncome) "INCOME" else "EXPENSE"

        // Detect account
        var accountName = "UPI Wallet"
        if (smsLower.contains("a/c") || smsLower.contains("account") || smsLower.contains("bank")) {
            accountName = "Savings Account"
        } else if (smsLower.contains("card")) {
            accountName = "Credit Card"
        }

        // Find Merchant / description
        var merchantName = "Unknown Merchant"
        var category = "Shopping"
        
        if (smsLower.contains("swiggy") || smsLower.contains("zomato") || smsLower.contains("restaurant") || smsLower.contains("hotel") || smsLower.contains("cafe")) {
            merchantName = if (smsLower.contains("swiggy")) "Swiggy" else if (smsLower.contains("zomato")) "Zomato" else "Eatery"
            category = "Food"
        } else if (smsLower.contains("petrol") || smsLower.contains("fuel") || smsLower.contains("shell") || smsLower.contains("hpcl") || smsLower.contains("iocl")) {
            merchantName = "HP Petrol Pump"
            category = "Fuel"
        } else if (smsLower.contains("amazon") || smsLower.contains("flipkart") || smsLower.contains("myntra") || smsLower.contains("meesho")) {
            merchantName = if (smsLower.contains("amazon")) "Amazon" else "Flipkart"
            category = "Shopping"
        } else if (smsLower.contains("hospital") || smsLower.contains("pharmacy") || smsLower.contains("apollo") || smsLower.contains("doctor") || smsLower.contains("medical")) {
            merchantName = "Apollo Pharmacy"
            category = "Medical"
        } else if (smsLower.contains("electricity") || smsLower.contains("power") || smsLower.contains("bescom") || smsLower.contains("bill") || smsLower.contains("utilities")) {
            merchantName = "Electricity Board"
            category = "Utilities"
        } else if (smsLower.contains("salary") || smsLower.contains("employer") || smsLower.contains("pay slip")) {
            merchantName = "TechCorp Inc"
            category = "Income"
        } else if (smsLower.contains("netflix") || smsLower.contains("spotify") || smsLower.contains("disney") || smsLower.contains("youtube")) {
            merchantName = "Subscription Service"
            category = "Entertainment"
        }

        val description = if (type == "INCOME") "Credited: $merchantName" else "Debited: $merchantName"

        return Transaction(
            amount = amount,
            description = description,
            category = category,
            type = type,
            accountName = accountName,
            isBusiness = smsLower.contains("business") || smsLower.contains("current a/c"),
            memberName = "Self",
            merchantName = merchantName
        )
    }
}
