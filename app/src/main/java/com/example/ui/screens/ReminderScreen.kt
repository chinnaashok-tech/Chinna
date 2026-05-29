package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.data.model.BillReminder
import com.example.ui.viewmodel.FinanceViewModel
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderScreen(
    viewModel: FinanceViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val currentTheme by viewModel.themeMode.collectAsState()
    val securityPinCode by viewModel.securityPin.collectAsState()
    val checkRemindersList by viewModel.billReminders.collectAsState()
    val activeReminderClock by viewModel.reminderTime.collectAsState()

    var showAddBillDialog by remember { mutableStateOf(false) }
    var currentHour by remember { mutableIntStateOf(activeReminderClock.substringBefore(":").toIntOrNull() ?: 21) }
    var currentMin by remember { mutableIntStateOf(activeReminderClock.substringAfter(":").toIntOrNull() ?: 0) }

    var configPinField by remember { mutableStateOf(securityPinCode) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alerts, Reminders & Themes", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("reminders_back_btn")) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddBillDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("reminders_fab_add_bill")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "New Bill Reminder")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // 1. Theme Selection Personalization Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "App Theme Personalization", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeSelectorButton(
                                label = "Light Mode",
                                isSelected = currentTheme == "light",
                                onClick = { viewModel.setThemeMode("light") },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeSelectorButton(
                                label = "Dark Slate",
                                isSelected = currentTheme == "dark",
                                onClick = { viewModel.setThemeMode("dark") },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeSelectorButton(
                                label = "AMOLED Black",
                                isSelected = currentTheme == "amoled",
                                onClick = { viewModel.setThemeMode("amoled") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Custom daily alert reminders WITH responsive slider-based interactive time picker
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.AccessTime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Primary Daily Notification Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Set what hour you prefer receiving a customized financial brief alert locally.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Large Digital Indicator
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), "%02d:%02d", currentHour, currentMin),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 2.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Hour slider
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Hour: $currentHour", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(64.dp))
                            Slider(
                                value = currentHour.toFloat(),
                                onValueChange = { currentHour = it.toInt() },
                                valueRange = 0f..23f,
                                steps = 23,
                                modifier = Modifier.weight(1f).testTag("time_hour_slider")
                            )
                        }

                        // Minute slider
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "Min: $currentMin", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(64.dp))
                            Slider(
                                value = currentMin.toFloat(),
                                onValueChange = { currentMin = it.toInt() },
                                valueRange = 0f..59f,
                                steps = 59,
                                modifier = Modifier.weight(1f).testTag("time_min_slider")
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.setReminderTime(currentHour, currentMin)
                                Toast.makeText(context, "Daily brief alarm scheduled!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_daily_alarm_btn")
                        ) {
                            Text("Save Brief Reminder Time")
                        }
                    }
                }
            }

            // 3. Security Password / PIN setting configuration
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Security Protection PIN", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Secure your expense parameters with a local 4-digit PIN bypass locker.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = configPinField,
                                onValueChange = {
                                    if (it.length <= 4 && it.all { char -> char.isDigit() }) {
                                        configPinField = it
                                    }
                                },
                                placeholder = { Text("e.g. 1234") },
                                label = { Text("PIN Lock Code") },
                                modifier = Modifier.weight(1f).testTag("settings_pin_field"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Button(
                                onClick = {
                                    if (configPinField.length == 4 || configPinField.isEmpty()) {
                                        viewModel.setSecurityPin(configPinField)
                                        Toast.makeText(context, "PIN code configuration updated!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "PIN must be exactly 4-digits or empty to disable.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.height(56.dp).testTag("settings_save_pin_btn")
                            ) {
                                Text("Set")
                            }
                        }

                        if (securityPinCode.isNotEmpty()) {
                            Text(
                                text = "PIN Lock is active. The application will lock when backgrounded.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "Locker is currently offline (disabled). Set a 4-digit numeric code to protect records.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            // 4. List of Bill Planners / reminders
            item {
                Text(text = "Bill Planners & Payments", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (checkRemindersList.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No upcoming bill reminders recorded.\nTap '+' to log upcoming credit cards or rent utilities.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(checkRemindersList, key = { it.id }) { bill ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bill_reminder_row_${bill.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (bill.isPaid) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = bill.isPaid,
                                    onCheckedChange = { if (!bill.isPaid) viewModel.markBillAsPaid(bill) },
                                    modifier = Modifier.testTag("bill_checkbox_${bill.id}")
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = bill.title,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (bill.isPaid) MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Due: ${bill.dueDate} • ${bill.recurringType}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "$${String.format(Locale.US, "%,.2f", bill.amount)}",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (bill.isPaid) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                IconButton(
                                    onClick = { viewModel.deleteBillReminder(bill) },
                                    modifier = Modifier.testTag("bill_delete_btn_${bill.id}")
                                ) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete Reminder", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Bill Dialog Form ---
        if (showAddBillDialog) {
            var billTitle by remember { mutableStateOf("") }
            var billAmtStr by remember { mutableStateOf("") }
            var billDueDate by remember { mutableStateOf("") }
            var recurringMode by remember { mutableStateOf("Monthly") }

            val modes = listOf("Monthly", "Weekly", "Once")

            AlertDialog(
                onDismissRequest = { showAddBillDialog = false },
                title = { Text(text = "Schedule New Bill Planner") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = billTitle,
                            onValueChange = { billTitle = it },
                            label = { Text("Bill Title (e.g. Internet Broadband)") },
                            modifier = Modifier.fillMaxWidth().testTag("bill_title_field")
                        )

                        OutlinedTextField(
                            value = billAmtStr,
                            onValueChange = { billAmtStr = it },
                            label = { Text("Due Amount ($)") },
                            modifier = Modifier.fillMaxWidth().testTag("bill_amount_field")
                        )

                        OutlinedTextField(
                            value = billDueDate,
                            onValueChange = { billDueDate = it },
                            placeholder = { Text("2026-06-05") },
                            label = { Text("Due Date (YYYY-MM-DD)") },
                            modifier = Modifier.fillMaxWidth().testTag("bill_date_field")
                        )

                        Text(text = "Recurring Pattern", style = MaterialTheme.typography.labelSmall)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            modes.forEach { mode ->
                                FilterChip(
                                    selected = recurringMode == mode,
                                    onClick = { recurringMode = mode },
                                    label = { Text(mode) }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val amt = billAmtStr.toDoubleOrNull() ?: 0.0
                            if (billTitle.isNotEmpty() && amt > 0 && billDueDate.isNotEmpty()) {
                                viewModel.addBillReminder(
                                    title = billTitle,
                                    amount = amt,
                                    dueDate = billDueDate,
                                    recurringType = recurringMode
                                )
                                showAddBillDialog = false
                            } else {
                                Toast.makeText(context, "Please configure details correctly.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("bill_confirm_btn")
                    ) {
                        Text("Save Bill")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddBillDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun ThemeSelectorButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}
