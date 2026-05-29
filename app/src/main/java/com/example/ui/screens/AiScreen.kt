package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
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
import com.example.data.model.Expense
import com.example.data.model.SimulatedSms
import com.example.ui.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScreen(
    viewModel: FinanceViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val isAiRunning by viewModel.isAiRunning.collectAsState()
    val rawChatMessages by viewModel.chatMessages.collectAsState()
    val simulatedSmsInbox by viewModel.simulatedSms.collectAsState()

    val predictedSpendText by viewModel.predictedSpend.collectAsState()
    val weeklyInsightsText by viewModel.weeklyInsights.collectAsState()

    var activeTab by remember { mutableStateOf("Chat") } // "Chat", "SMS Parser", "Insights"

    var chatInputField by remember { mutableStateOf("") }
    val chatScrollState = rememberLazyListState()

    // Dialog State for parsed SMS
    var showParsedDialog by remember { mutableStateOf(false) }
    var tempParsedExpense by remember { mutableStateOf<Expense?>(null) }
    var currentProcessingSms by remember { mutableStateOf<SimulatedSms?>(null) }

    // Scroll chat list to bottom when new messages arrive
    LaunchedEffect(rawChatMessages.size) {
        if (rawChatMessages.isNotEmpty()) {
            chatScrollState.animateScrollToItem(rawChatMessages.size - 1)
        }
    }

    // Load initial forecasts if empty
    LaunchedEffect(Unit) {
        if (predictedSpendText == null) {
            viewModel.fetchAiPredictions()
        }
        if (weeklyInsightsText == null) {
            viewModel.fetchWeeklyInsights()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FinAI Cognitive Hub", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("ai_back_btn")) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go Back")
                    }
                },
                actions = {
                    if (activeTab == "Chat") {
                        IconButton(onClick = { viewModel.clearChat() }, modifier = Modifier.testTag("ai_clear_chat_btn")) {
                            Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = "Clear Conversation history", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tab Buttons: Chat, SMS Parser, Insights
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Chat", "SMS Parser", "Insights").forEach { tab ->
                    val isSelected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Central Panel Contents
            when (activeTab) {
                "Chat" -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Quick Query suggestions chips
                        Text(text = "Common Hot Topics", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        val hotQueries = listOf(
                            "How much did I spend on food this month?",
                            "Give me a quick wallet financial health checkup.",
                            "Am I overspending?"
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(hotQueries) { query ->
                                Card(
                                    modifier = Modifier
                                        .clickable {
                                            viewModel.sendChatbotQuery(query)
                                        }
                                        .testTag("hot_query_$query"),
                                    shape = RoundedCornerShape(100.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Text(
                                        text = query,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Divider()

                        // Scrollable chat message list
                        LazyColumn(
                            state = chatScrollState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("chat_messages_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            if (rawChatMessages.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 40.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(imageVector = Icons.Default.SmartToy, contentDescription = null, sizeX = 56.dp, tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f))
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Talk to your real-time FinAI Bot!\nType Qs about your budgets or trends below.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = TextAlign.Center,
                                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(rawChatMessages, key = { it.id }) { message ->
                                    val isUser = message.sender == "user"
                                    val bubbleBg = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                    val bubbleTextColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                    val align = if (isUser) Alignment.End else Alignment.Start

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = align
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(
                                                    RoundedCornerShape(
                                                        topStart = 16.dp,
                                                        topEnd = 16.dp,
                                                        bottomStart = if (isUser) 16.dp else 4.dp,
                                                        bottomEnd = if (isUser) 4.dp else 16.dp
                                                    )
                                                )
                                                .background(bubbleBg)
                                                .padding(12.dp)
                                                .widthIn(max = 280.dp)
                                        ) {
                                            Text(
                                                text = message.message,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = bubbleTextColor
                                            )
                                        }
                                    }
                                }
                            }

                            if (isAiRunning) {
                                item {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text(text = "FinAI Thinking...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }

                        // Send input field action row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = chatInputField,
                                onValueChange = { chatInputField = it },
                                placeholder = { Text("Ask FinAI Bot...") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_text_input"),
                                shape = RoundedCornerShape(24.dp),
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors()
                            )
                            IconButton(
                                onClick = {
                                    if (chatInputField.isNotEmpty()) {
                                        viewModel.sendChatbotQuery(chatInputField)
                                        chatInputField = ""
                                    }
                                },
                                enabled = chatInputField.isNotEmpty() && !isAiRunning,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (chatInputField.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .testTag("chat_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send text",
                                    tint = if (chatInputField.isNotEmpty()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                "SMS Parser" -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Multi-Bank SMS Parsing Inbox",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Simulated bank transactional threads (SBI, HDFC, ICICI, PhonePe, Paytm, etc.). Click parse to trigger AI categorization details extraction.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Divider()

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("sim_sms_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(simulatedSmsInbox, key = { it.id }) { sms ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (sms.isParsed) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(imageVector = Icons.Default.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(text = sms.sender, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                            }

                                            if (sms.isParsed) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(text = "PARSED", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                }
                                            } else {
                                                Button(
                                                    onClick = {
                                                        currentProcessingSms = sms
                                                        viewModel.parseSmSContentViaAi(sms) { success, exp ->
                                                            if (success && exp != null) {
                                                                tempParsedExpense = exp
                                                                showParsedDialog = true
                                                            } else {
                                                                Toast.makeText(context, "Could not extract details from SMS text.", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier
                                                        .height(32.dp)
                                                        .testTag("sms_parse_btn_${sms.id}")
                                                ) {
                                                    Icon(imageVector = Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(text = "Parse with AI", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(
                                            text = sms.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            lineHeight = 16.sp,
                                            color = if (sms.isParsed) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "Insights" -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("insights_tab_container"),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // 1. Weekly Insights block
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(20.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(imageVector = Icons.Default.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = "Weekly AI Financial Insights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(
                                        onClick = { viewModel.fetchWeeklyInsights() },
                                        modifier = Modifier.testTag("insights_reload_weekly")
                                    ) {
                                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reload weekly insights", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = weeklyInsightsText ?: "Computing recent insights...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 20.sp
                                )
                            }
                        }

                        // 2. Monthly Spending Predictions block
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(20.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(imageVector = Icons.Default.Timeline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = "AI Spending Trend Projections", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(
                                        onClick = { viewModel.fetchAiPredictions() },
                                        modifier = Modifier.testTag("insights_reload_predictions")
                                    ) {
                                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reload projections", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = predictedSpendText ?: "Modeling projection forecast based on current monthly metrics...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- Simulated parsed SMS Success Dialog ---
        if (showParsedDialog && tempParsedExpense != null) {
            AlertDialog(
                onDismissRequest = {
                    showParsedDialog = false
                    tempParsedExpense = null
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "AI SMS Detail Extraction")
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "The AI successfully matched transactional parameters from the Bank SMS:", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Merchant / Remark:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(text = tempParsedExpense!!.remarks, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Parsed Class Category:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(text = tempParsedExpense!!.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Extracted Amount:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(text = "$${String.format(Locale.US, "%,.2f", tempParsedExpense!!.amount)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Payment Channel:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(text = tempParsedExpense!!.paymentMode, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val exp = tempParsedExpense!!
                            viewModel.addExpense(
                                amount = exp.amount,
                                category = exp.category,
                                remarks = exp.remarks,
                                paymentMode = exp.paymentMode
                            )
                            showParsedDialog = false
                            tempParsedExpense = null
                            Toast.makeText(context, "Transferred to expenses table!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("sms_parsed_insert_confirm_btn")
                    ) {
                        Text("Add to Expenses")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showParsedDialog = false
                            tempParsedExpense = null
                        }
                    ) {
                        Text("Dismiss")
                    }
                }
            )
        }
    }
}

// Custom Helper for Icon sizing
@Composable
fun Icon(
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    sizeX: androidx.compose.ui.unit.Dp,
    tint: androidx.compose.ui.graphics.Color
) {
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(sizeX)
    )
}
