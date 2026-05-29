package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.FinanceViewModel
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    viewModel: FinanceViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val currentAnalytics by viewModel.liveAnalytics.collectAsState()
    val setBudgets by viewModel.budgetLimits.collectAsState()

    var salaryInputStr by remember { mutableStateOf("") }
    var budgetAmountStr by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Food") }

    var aiSuggestionsText by remember { mutableStateOf<String?>(null) }
    var isGeneratingAiBudget by remember { mutableStateOf(false) }

    val categories = listOf("Food", "Shopping", "Entertainment", "Utility", "Investment", "Medical", "Travel", "Other")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Income & Category Budgets", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("budget_back_btn")) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // 1. Current Salary & Real-time Balance tracking details
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Log Current Month Salary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = salaryInputStr,
                                onValueChange = { salaryInputStr = it },
                                label = { Text("Income Amount ($)") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("budget_salary_input"),
                                shape = RoundedCornerShape(12.dp),
                                maxLines = 1,
                                colors = OutlinedTextFieldDefaults.colors()
                            )
                            Button(
                                onClick = {
                                    val sal = salaryInputStr.toDoubleOrNull() ?: 0.0
                                    if (sal > 0) {
                                        viewModel.updateSalary(sal)
                                        salaryInputStr = ""
                                        Toast.makeText(context, "Salary updated successfully!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Please enter a valid salary amount.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(56.dp)
                                    .testTag("budget_salary_submit_btn")
                            ) {
                                Text("Update")
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Configured Monthly Salary:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "$${String.format(Locale.US, "%,.2f", currentAnalytics.salaryAmount)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // 2. Budget Suggestion Assistant Tool (AI-Powered Budget suggestions based on user salary)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = "AI Assistant symbol",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "AI Budget Planner Advice",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Examine model recommendations based on your recorded salary using the 50/30/20 guideline tailored by AI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                isGeneratingAiBudget = true
                                viewModel.generateBudgetSuggestionForSalary(currentAnalytics.salaryAmount) { result ->
                                    aiSuggestionsText = result
                                    isGeneratingAiBudget = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("budget_ai_suggest_btn")
                        ) {
                            if (isGeneratingAiBudget) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Modeling allocation...")
                            } else {
                                Icon(imageVector = Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Get AI Suggestions")
                            }
                        }

                        if (aiSuggestionsText != null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = "Suggested Outline:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                        IconButton(onClick = { aiSuggestionsText = null }) {
                                            Icon(imageVector = Icons.Default.ArrowDownward, contentDescription = "Collapse advice", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = aiSuggestionsText!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Category limits manager form
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Set Category Limits",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        // Category drop down/horizontal rows
                        Text(text = "Category Name", style = MaterialTheme.typography.labelSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LazyColumn(modifier = Modifier.height(100.dp).fillMaxWidth()) {
                                items(categories) { cat ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selectedCategory == cat) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                            .clickable { selectedCategory = cat }
                                            .padding(vertical = 4.dp, horizontal = 8.dp)
                                    ) {
                                        RadioButton(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat }
                                        )
                                        Text(text = cat, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = budgetAmountStr,
                            onValueChange = { budgetAmountStr = it },
                            label = { Text("Budget Cap Limit ($)") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("budget_limit_input"),
                            shape = RoundedCornerShape(12.dp),
                            maxLines = 1,
                            colors = OutlinedTextFieldDefaults.colors()
                        )

                        Button(
                            onClick = {
                                val amt = budgetAmountStr.toDoubleOrNull() ?: 0.0
                                if (amt > 0) {
                                    viewModel.setBudgetLimit(selectedCategory, amt)
                                    budgetAmountStr = ""
                                    Toast.makeText(context, "Budget caps saved!", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Please enter a valid amount cap.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("budget_limit_submit_btn")
                        ) {
                            Text("Set Category Limit")
                        }
                    }
                }
            }

            // 4. Set Limits Summary Table list
            item {
                Text(text = "Configured Limits", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (setBudgets.isEmpty()) {
                item {
                    Text(
                        text = "No category limits active. Use the set caps form above to define parameters.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(setBudgets) { limit ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_limit_row_${limit.category}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(8.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getCategoryIcon(limit.category),
                                        contentDescription = limit.category,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = limit.category,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "$${String.format(Locale.US, "%,.2f", limit.limitAmount)}",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = { viewModel.deleteBudgetLimit(limit) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete limit cap",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
