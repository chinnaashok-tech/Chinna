package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiClient
import com.example.data.database.AppDatabase
import com.example.data.model.*
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

class FinanceViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val repository: FinanceRepository
    private val prefs = context.getSharedPreferences("finai_prefs", Context.MODE_PRIVATE)

    // --- Database Data Streams ---
    val expenses: StateFlow<List<Expense>>
    val budgetLimits: StateFlow<List<BudgetLimit>>
    val salaries: StateFlow<List<SalaryRecord>>
    val savingsGoals: StateFlow<List<SavingsGoal>>
    val billReminders: StateFlow<List<BillReminder>>
    val chatMessages: StateFlow<List<ChatMessage>>
    val simulatedSms: StateFlow<List<SimulatedSms>>

    // --- UI/Preferences States ---
    private val _themeMode = MutableStateFlow(prefs.getString("theme_mode", "dark") ?: "dark")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _securityPin = MutableStateFlow(prefs.getString("security_pin", "") ?: "")
    val securityPin: StateFlow<String> = _securityPin.asStateFlow()

    private val _isScreenLocked = MutableStateFlow(true)
    val isScreenLocked: StateFlow<Boolean> = _isScreenLocked.asStateFlow()

    private val _reminderTime = MutableStateFlow(prefs.getString("reminder_time", "21:00") ?: "21:00")
    val reminderTime: StateFlow<String> = _reminderTime.asStateFlow()

    // --- AI Operation States ---
    private val _aiResultText = MutableStateFlow<String?>(null)
    val aiResultText: StateFlow<String?> = _aiResultText.asStateFlow()

    private val _isAiRunning = MutableStateFlow(false)
    val isAiRunning: StateFlow<Boolean> = _isAiRunning.asStateFlow()

    private val _predictedSpend = MutableStateFlow<String?>(null)
    val predictedSpend: StateFlow<String?> = _predictedSpend.asStateFlow()

    private val _weeklyInsights = MutableStateFlow<String?>(null)
    val weeklyInsights: StateFlow<String?> = _weeklyInsights.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(context)
        repository = FinanceRepository(database.financeDao())

        expenses = repository.allExpenses.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        budgetLimits = repository.allBudgetLimits.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        salaries = repository.allSalaries.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        savingsGoals = repository.allSavingsGoals.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        billReminders = repository.allBillReminders.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        chatMessages = repository.allChatMessages.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        simulatedSms = repository.allSimulatedSms.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

        // Lock screen immediately if PIN is configured
        _isScreenLocked.value = _securityPin.value.isNotEmpty()

        // Seed initial simulated SMS inbox to demonstrate Multi-Bank SMS parsing support right away
        seedInitialSmsIfNeeded()
    }

    // --- Preference Setters ---
    fun setThemeMode(mode: String) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode).apply()
    }

    fun setSecurityPin(pin: String) {
        _securityPin.value = pin
        prefs.edit().putString("security_pin", pin).apply()
        if (pin.isEmpty()) {
            _isScreenLocked.value = false
        }
    }

    fun unlockScreen(pin: String): Boolean {
        return if (pin == _securityPin.value) {
            _isScreenLocked.value = false
            true
        } else {
            false
        }
    }

    fun lockScreen() {
        if (_securityPin.value.isNotEmpty()) {
            _isScreenLocked.value = true
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        val formatted = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        _reminderTime.value = formatted
        prefs.edit().putString("reminder_time", formatted).apply()
    }

    // --- Real-time Financial Analytics Calculations ---
    val currentMonth: String
        get() {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
            return sdf.format(Date())
        }

    val liveAnalytics = combine(expenses, salaries, budgetLimits) { expList, salList, limits ->
        val monthStr = currentMonth
        val monthlyExpenses = expList.filter {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
            sdf.format(Date(it.timestamp)) == monthStr
        }

        val totalSpent = monthlyExpenses.sumOf { it.amount }
        val currentSalary = salList.firstOrNull { it.month == monthStr }?.salaryAmount ?: 25000.0 // Default fallback if not inputted
        val balance = currentSalary - totalSpent

        // Category-wise totals
        val categoryTotals = monthlyExpenses.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        // Category budgets & spent levels
        val alerts = mutableListOf<String>()
        limits.forEach { limit ->
            val spent = categoryTotals[limit.category] ?: 0.0
            if (limit.limitAmount > 0) {
                val ratio = spent / limit.limitAmount
                when {
                    ratio >= 0.90 -> alerts.add("CRITICAL: You spent ${String.format("%.0f%%", ratio * 100)} of your ${limit.category} budget (\$${spent}/\$${limit.limitAmount})")
                    ratio >= 0.75 -> alerts.add("WARNING: You spent ${String.format("%.0f%%", ratio * 100)} of your ${limit.category} budget (\$${spent}/\$${limit.limitAmount})")
                    ratio >= 0.50 -> alerts.add("NOTICE: Budget alert at 50% for ${limit.category} (\$${spent}/\$${limit.limitAmount})")
                }
            }
        }

        AnalyticsData(
            salaryAmount = currentSalary,
            totalExpenses = totalSpent,
            balanceAmount = balance,
            categoryTotals = categoryTotals,
            budgetAlerts = alerts
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AnalyticsData()
    )

    // --- Core Operations (Room Mutations) ---
    fun addExpense(amount: Double, category: String, remarks: String, paymentMode: String) {
        viewModelScope.launch {
            repository.insertExpense(
                Expense(
                    amount = amount,
                    category = category,
                    remarks = remarks,
                    paymentMode = paymentMode,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    fun setBudgetLimit(category: String, limitAmount: Double) {
        viewModelScope.launch {
            repository.insertBudgetLimit(BudgetLimit(category, limitAmount))
        }
    }

    fun deleteBudgetLimit(limit: BudgetLimit) {
        viewModelScope.launch {
            repository.deleteBudgetLimit(limit)
        }
    }

    fun updateSalary(salaryAmount: Double) {
        viewModelScope.launch {
            repository.insertSalary(SalaryRecord(currentMonth, salaryAmount))
        }
    }

    fun addSavingsGoal(name: String, targetAmount: Double, currentAmount: Double, targetDate: String) {
        viewModelScope.launch {
            repository.insertSavingsGoal(
                SavingsGoal(
                    name = name,
                    targetAmount = targetAmount,
                    currentAmount = currentAmount,
                    targetDate = targetDate
                )
            )
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoal) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goal)
        }
    }

    fun addBillReminder(title: String, amount: Double, dueDate: String, recurringType: String) {
        viewModelScope.launch {
            repository.insertBillReminder(
                BillReminder(
                    title = title,
                    amount = amount,
                    dueDate = dueDate,
                    isPaid = false,
                    recurringType = recurringType
                )
            )
        }
    }

    fun markBillAsPaid(reminder: BillReminder) {
        viewModelScope.launch {
            repository.insertBillReminder(reminder.copy(isPaid = true))
        }
    }

    fun deleteBillReminder(reminder: BillReminder) {
        viewModelScope.launch {
            repository.deleteBillReminder(reminder)
        }
    }

    // --- CSV Export Utility ---
    fun exportExpensesToCSV(): String {
        val currentExpList = expenses.value
        val header = "ID,Amount,Category,Remarks,Payment Mode,Date\n"
        val builder = java.lang.StringBuilder(header)
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

        currentExpList.forEach {
            val dateStr = sdf.format(Date(it.timestamp))
            builder.append("${it.id},${it.amount},\"${it.category.replace("\"", "\"\"")}\",\"${it.remarks.replace("\"", "\"\"")}\",\"${it.paymentMode}\",${dateStr}\n")
        }

        try {
            val file = File(context.filesDir, "finai_expenses_export.csv")
            val writer = FileWriter(file)
            writer.write(builder.toString())
            writer.flush()
            writer.close()
            return file.absolutePath
        } catch (e: Exception) {
            Log.e("FinanceViewModel", "Error exporting to CSV: ", e)
            return "Error: ${e.message}"
        }
    }

    // --- Smart AI Integrations (Gemini API interactions with local offline fallbacks) ---

    // 1. Expense logs auto-categorizer
    fun getAiCategorization(remarks: String, onCompleted: (String) -> Unit) {
        viewModelScope.launch {
            _isAiRunning.value = true
            val prompt = "Based on this spending remark: \"$remarks\", output just ONE category word from this list (Food, Shopping, Entertainment, Utility, Investment, Medical, Travel, Other). Do not add punctuation, extra explanation, or extra letters."

            val category = if (GeminiClient.isApiKeyAvailable()) {
                val raw = GeminiClient.generateContent(prompt).trim()
                // Sanitize response
                val matches = listOf("Food", "Shopping", "Entertainment", "Utility", "Investment", "Medical", "Travel", "Other")
                matches.firstOrNull { raw.contains(it, ignoreCase = true) } ?: "Other"
            } else {
                // Smart Offline regex categorization fallback map
                val remLower = remarks.lowercase()
                when {
                    remLower.contains("swiggy") || remLower.contains("zomato") || remLower.contains("food") || remLower.contains("cafe") || remLower.contains("chai") || remLower.contains("starbucks") || remLower.contains("kfc") || remLower.contains("mcd") || remLower.contains("dinner") || remLower.contains("lunch") -> "Food"
                    remLower.contains("uber") || remLower.contains("ola") || remLower.contains("fuel") || remLower.contains("petrol") || remLower.contains("cab") || remLower.contains("metro") || remLower.contains("flight") || remLower.contains("train") || remLower.contains("travel") -> "Travel"
                    remLower.contains("amazon") || remLower.contains("flipkart") || remLower.contains("myntra") || remLower.contains("shopp") || remLower.contains("cloth") || remLower.contains("grocery") || remLower.contains("mall") || remLower.contains("mart") -> "Shopping"
                    remLower.contains("netflix") || remLower.contains("spotify") || remLower.contains("movie") || remLower.contains("game") || remLower.contains("show") || remLower.contains("play") || remLower.contains("concert") -> "Entertainment"
                    remLower.contains("electricity") || remLower.contains("bill") || remLower.contains("recharge") || remLower.contains("wifi") || remLower.contains("internet") || remLower.contains("water") || remLower.contains("gas") || remLower.contains("utility") -> "Utility"
                    remLower.contains("share") || remLower.contains("market") || remLower.contains("mutual") || remLower.contains("gold") || remLower.contains("stock") || remLower.contains("sip") || remLower.contains("invest") -> "Investment"
                    remLower.contains("hospital") || remLower.contains("doctor") || remLower.contains("medicine") || remLower.contains("health") || remLower.contains("pharma") || remLower.contains("medical") -> "Medical"
                    else -> "Other"
                }
            }
            _isAiRunning.value = false
            onCompleted(category)
        }
    }

    // 2. Parsed SMS AI
    fun parseSmSContentViaAi(sms: SimulatedSms, onCompleted: (parsedSuccess: Boolean, parsedExpense: Expense?) -> Unit) {
        viewModelScope.launch {
            _isAiRunning.value = true
            val prompt = """
                Extract monetary transaction details from this SMS text. Return the fields inside ONLY a valid minified JSON object with keys "amount" (number), "category" (one of Food, Shopping, Entertainment, Utility, Investment, Medical, Travel, Other), "remarks" (string, short merchant name), and "paymentMode" (one of UPI, Cash, Card, NetBanking, Wallet).
                SMS text: "${sms.body}"
                JSON output:
            """.trimIndent()

            var success = false
            var expense: Expense? = null

            if (GeminiClient.isApiKeyAvailable()) {
                try {
                    val rawJson = GeminiClient.generateContent(prompt).trim()
                    // Strip potential markdown wrappers ```json ... ```
                    val cleanJson = rawJson.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
                    val obj = JSONObject(cleanJson)
                    val amt = obj.optDouble("amount", 0.0)
                    val cat = obj.optString("category", "Other")
                    val rem = obj.optString("remarks", "SMS parsing")
                    val mode = obj.optString("paymentMode", "UPI")

                    if (amt > 0) {
                        expense = Expense(
                            amount = amt,
                            category = cat,
                            remarks = rem,
                            paymentMode = mode,
                            timestamp = System.currentTimeMillis()
                        )
                        success = true
                    }
                } catch (e: Exception) {
                    Log.e("FinanceViewModel", "Failed to parse AI SMS reply, using offline fallback", e)
                }
            }

            // Fallback local regex parsing in case API is offline or returns error
            if (!success) {
                try {
                    val body = sms.body
                    var amt = 0.0
                    val numRegex = Regex("""(?:Rs\.?|INR|INR\.)\s*([0-9,]+(?:\.[0-9]{2})?)""", RegexOption.IGNORE_CASE)
                    val match = numRegex.find(body)
                    if (match != null) {
                        amt = match.groupValues[1].replace(",", "").toDouble()
                    }

                    var rem = "Simulated ${sms.sender} SMS Transaction"
                    val shopKeyword = Regex("""(?:spent|paid|debited|sent)\s(?:Rs\.?|INR)?\s*[0-9.]+\s*via?\s*\w*\s*(?:to|at)\s*([\w\s]{2,15})""", RegexOption.IGNORE_CASE)
                    val shopMatch = shopKeyword.find(body)
                    if (shopMatch != null) {
                        rem = shopMatch.groupValues[1].trim()
                    }

                    val remLower = body.lowercase()
                    val cat = when {
                        remLower.contains("swiggy") || remLower.contains("zomato") || remLower.contains("food") || remLower.contains("chai") || remLower.contains("restaurant") -> "Food"
                        remLower.contains("uber") || remLower.contains("ola") || remLower.contains("fuel") || remLower.contains("petrol") || remLower.contains("cab") -> "Travel"
                        remLower.contains("amazon") || remLower.contains("flipkart") || remLower.contains("groceries") || remLower.contains("bazaar") || remLower.contains("store") -> "Shopping"
                        remLower.contains("electricity") || remLower.contains("wifi") || remLower.contains("recharge") -> "Utility"
                        else -> "Other"
                    }

                    val isUpi = remLower.contains("upi") || remLower.contains("gpay") || remLower.contains("phonepe") || remLower.contains("paytm")
                    val mode = if (isUpi) "UPI" else if (remLower.contains("card") || remLower.contains("xx")) "Card" else "Cash"

                    if (amt > 0) {
                        expense = Expense(
                            amount = amt,
                            category = cat,
                            remarks = rem,
                            paymentMode = mode,
                            timestamp = System.currentTimeMillis()
                        )
                        success = true
                    }
                } catch (e: Exception) {
                    Log.e("FinanceViewModel", "Error in local regex SMS parser: ", e)
                }
            }

            if (success && expense != null) {
                // Update simulated SMS database item flag to prevent re-parsing
                repository.updateSimulatedSms(sms.copy(isParsed = true))
            }

            _isAiRunning.value = false
            onCompleted(success, expense)
        }
    }

    // 3. AI chatbot contextual assistant
    fun sendChatbotQuery(userMessageText: String) {
        viewModelScope.launch {
            val userMsg = ChatMessage(sender = "user", message = userMessageText, timestamp = System.currentTimeMillis())
            repository.insertChatMessage(userMsg)

            _isAiRunning.value = true

            // Gather context to pass to Gemini so the reply is real & functional instead of hallucinated
            val expSnapshot = expenses.value
            val balSnapshot = liveAnalytics.value
            val limitSnapshot = budgetLimits.value

            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val recentStr = expSnapshot.take(20).joinToString("\n") {
                "- Amount \$${it.amount}, Category: ${it.category}, Remark: \"${it.remarks}\", Mode: ${it.paymentMode}, Date: ${sdf.format(Date(it.timestamp))}"
            }

            val limitsStr = limitSnapshot.joinToString("\n") {
                "- ${it.category} Budget limit: \$${it.limitAmount}"
            }

            val systemInstruction = """
                You are a smart Personal Finance AI assistant called "FinAI Bot" integrated in the user's mobile app.
                You are provided with real-time financial data for the user's accounts below. Inform the user of exact numbers whenever asked. Make responses brief, actionable, and encouraging. Speak as a certified financial planner.
                
                USER'S METRICS:
                - Current Month: $currentMonth
                - Salary: $${balSnapshot.salaryAmount}
                - Total Spent: $${balSnapshot.totalExpenses}
                - Remaining Wallet Balance: $${balSnapshot.balanceAmount}
                
                CATEGORY SPENDING BREAKDOWN:
                ${balSnapshot.categoryTotals.map { "${it.key}: \$${it.value}" }.joinToString("\n")}
                
                BUDGET LIMITS SET BY USER:
                $limitsStr
                
                LAST 20 RECENT TRANSACTIONS LIST:
                $recentStr
            """.trimIndent()

            val aiResponse = if (GeminiClient.isApiKeyAvailable()) {
                GeminiClient.generateContent(userMessageText, systemInstruction)
            } else {
                // Generous local helper chat fallback answers based on matching phrases
                val msgLower = userMessageText.lowercase()
                when {
                    msgLower.contains("food") -> "Based on your local offline records, your current spend on Food is \$${balSnapshot.categoryTotals["Food"] ?: 0.0} out of your set budget."
                    msgLower.contains("balance") || msgLower.contains("how much can i spend") || msgLower.contains("left") -> "Your remaining local balance is \$${balSnapshot.balanceAmount} (Salary \$${balSnapshot.salaryAmount} minus Expenses \$${balSnapshot.totalExpenses})."
                    msgLower.contains("how much did i spend") || msgLower.contains("total spend") || msgLower.contains("expense") -> "Your total local expenses recorded are \$${balSnapshot.totalExpenses} for this month."
                    msgLower.contains("hello") || msgLower.contains("hi ") || msgLower.contains("hey") -> "Hello! I'm your offline FinAI chatbot assistant. Check out your balance of \$${balSnapshot.balanceAmount} or type questions about your Food / Shopping spend patterns!"
                    msgLower.contains("budget") || msgLower.contains("tip") || msgLower.contains("saving") -> "Tip: Keep fixed utilities budget under 50% of your earnings. You currently have ${savingsGoals.value.size} active savings goal. Configure a global GEMINI_API_KEY in the Secrets Panel to get real-time tailored plans!"
                    else -> "Offline mode: Record tracked is Balance: \$${balSnapshot.balanceAmount}, spent: \$${balSnapshot.totalExpenses}. Insert a GEMINI_API_KEY in the Secrets Panel to tap into full conversational context and advanced financial predictions!"
                }
            }

            val aiMsg = ChatMessage(sender = "ai", message = aiResponse, timestamp = System.currentTimeMillis())
            repository.insertChatMessage(aiMsg)
            _isAiRunning.value = false
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            repository.clearChatMessages()
        }
    }

    // 4. AI-based monthly predictions
    fun fetchAiPredictions() {
        viewModelScope.launch {
            _isAiRunning.value = true
            val snapshot = expenses.value
            val balSnapshot = liveAnalytics.value

            val prompt = """
                Based on these historical user expenses of the current month:
                ${snapshot.take(30).joinToString("\n") { "Amount $${it.amount}, Category: ${it.category}" }}
                
                And remaining balance metrics:
                - Current Monthly Income: $${balSnapshot.salaryAmount}
                - Current Expenses: $${balSnapshot.totalExpenses}
                
                Generate a custom 2-paragraph financial projection.
                Paragraph 1: Predict the total spending for this end-of-month and whether they will exceed their parameters.
                Paragraph 2: Provide 2 specific practical saving methods based on their top categories.
            """.trimIndent()

            val response = if (GeminiClient.isApiKeyAvailable()) {
                GeminiClient.generateContent(prompt)
            } else {
                "Offline Predictive Mode: Based on your current spend of \$${balSnapshot.totalExpenses} on a salary of \$${balSnapshot.salaryAmount}, you are on track to end the month with \$${balSnapshot.balanceAmount} wallet savings. If you keep spending at this rate, no budget overruns are predicted. Set your Gemini API Key for customized trend projection models."
            }
            _predictedSpend.value = response
            _isAiRunning.value = false
        }
    }

    // 5. Weekly AI-generated financial insights
    fun fetchWeeklyInsights() {
        viewModelScope.launch {
            _isAiRunning.value = true
            val exp = expenses.value.take(15)
            val bal = liveAnalytics.value

            val prompt = """
                Generate a concise, elite 1-paragraph summary containing 3 bullet points of weekly financial insights based on this user data:
                - Recorded Transactions: ${exp.joinToString(", ") { "$${it.amount} on ${it.category}" }}
                - Wallet Balance: $${bal.balanceAmount}
                Keep suggestions modern, specific, and friendly.
            """.trimIndent()

            val response = if (GeminiClient.isApiKeyAvailable()) {
                GeminiClient.generateContent(prompt)
            } else {
                "Offline Insights Mode:\n• Food & dining remains a major candidate for discretionary savings where minor adjustments can free up cash.\n• Recurring subscriptions check: Ensure any unused utility plans are paused.\n• Savings flow: Move your current remaining \$${bal.balanceAmount} to a yields account to beat inflation."
            }
            _weeklyInsights.value = response
            _isAiRunning.value = false
        }
    }

    // 6. AI-generated budget suggestions based on salary
    fun generateBudgetSuggestionForSalary(salary: Double, onCompleted: (String) -> Unit) {
        viewModelScope.launch {
            _isAiRunning.value = true
            val prompt = """
                The user has a salary of ${salary}. Provide a tailored Material-3 card budget recommendation following the 50/30/20 rule. Output exact suggested allocation amounts and percentages for these specific categories: Food, Shopping, Entertainment, Utility, Investment, Medical, Travel, and general savings. Format as clean bullet points.
            """.trimIndent()

            val response = if (GeminiClient.isApiKeyAvailable()) {
                GeminiClient.generateContent(prompt)
            } else {
                val need = salary * 0.50
                val want = salary * 0.30
                val save = salary * 0.20
                """
                    Offline Suggested Budget (50/30/20 Guideline):
                    • Needs (Utility/Medical/Food): \$${String.format("%.0f", need)} (50%)
                    • Wants (Shopping/Entertainment/Travel): \$${String.format("%.0f", want)} (30%)
                    • Future (Investments/Savings goals): \$${String.format("%.0f", save)} (20%)
                    
                    Category-level suggested settings:
                    • Food: \$${String.format("%.0f", salary * 0.15)} (15%)
                    • Utility Bills: \$${String.format("%.0f", salary * 0.15)} (15%)
                    • Medical: \$${String.format("%.0f", salary * 0.10)} (10%)
                    • Traveling: \$${String.format("%.0f", salary * 0.10)} (10%)
                    • Investments/Savings: \$${String.format("%.0f", save)} (20%)
                """.trimIndent()
            }
            _isAiRunning.value = false
            onCompleted(response)
        }
    }

    private fun seedInitialSmsIfNeeded() {
        viewModelScope.launch(Dispatchers.IO) {
            // Check if simulated SMS already exists, if not seed multi-bank formats
            val existing = repository.allSimulatedSms.first()
            if (existing.isEmpty()) {
                val smsList = listOf(
                    SimulatedSms(sender = "SBI", body = "SBI: Your Acct xx4567 debited by INR 350.00 via UPI to Swiggy. Msg ID: 29381.", timestamp = System.currentTimeMillis() - 7200000),
                    SimulatedSms(sender = "HDFC", body = "HDFC Bank: Rs 1500.00 spent on Card xx3847 at Star Bazaar on 29-May-2026. Bal: 42000.00", timestamp = System.currentTimeMillis() - 14400000),
                    SimulatedSms(sender = "ICICI", body = "ICICI Bank: Acct xx609 debited with INR 2000.00 on 28-May-26. Info: Amazon Pay Shopping", timestamp = System.currentTimeMillis() - 86400000),
                    SimulatedSms(sender = "Paytm", body = "Paytm: Paid Rs.99 to Chai Tapri. Wallet Txn ID: 7719482. Insured tx.", timestamp = System.currentTimeMillis() - 120000000),
                    SimulatedSms(sender = "PhonePe", body = "PhonePe: Payment of Rs.550 to HP Petrol Pump successful via UPI.", timestamp = System.currentTimeMillis() - 200000000),
                    SimulatedSms(sender = "GPay", body = "GPay: Sent Rs.120 to Ashok via UPI on SBI Account. Ref: GP-881245.", timestamp = System.currentTimeMillis() - 250000000)
                )
                smsList.forEach { repository.insertSimulatedSms(it) }
            }
        }
    }
}

// --- Companion Data Structures (Non-Entity Objects) ---
data class AnalyticsData(
    val salaryAmount: Double = 25000.0,
    val totalExpenses: Double = 0.0,
    val balanceAmount: Double = 25000.0,
    val categoryTotals: Map<String, Double> = emptyMap(),
    val budgetAlerts: List<String> = emptyList()
)
