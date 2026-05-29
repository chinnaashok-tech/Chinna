package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amount: Double,
    val category: String,
    val remarks: String,
    val paymentMode: String, // UPI, Cash, Card
    val timestamp: Long
)

@Entity(tableName = "budget_limits")
data class BudgetLimit(
    @PrimaryKey val category: String,
    val limitAmount: Double
)

@Entity(tableName = "salary_records")
data class SalaryRecord(
    @PrimaryKey val month: String, // e.g. "2026-05"
    val salaryAmount: Double
)

@Entity(tableName = "savings_goals")
data class SavingsGoal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val targetDate: String // e.g., "2026-12"
)

@Entity(tableName = "bill_reminders")
data class BillReminder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val amount: Double,
    val dueDate: String, // e.g. "2026-06-05"
    val isPaid: Boolean,
    val recurringType: String // "Monthly", "Weekly", "Once"
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // "user", "ai"
    val message: String,
    val timestamp: Long
)

@Entity(tableName = "simulated_sms")
data class SimulatedSms(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // "HDFC", "SBI", "ICICI", "Paytm", "PhonePe", "GPay"
    val body: String,
    val timestamp: Long,
    val isParsed: Boolean = false
)
