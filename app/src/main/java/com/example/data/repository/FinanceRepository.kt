package com.example.data.repository

import com.example.data.dao.FinanceDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

class FinanceRepository(private val financeDao: FinanceDao) {
    val allExpenses: Flow<List<Expense>> = financeDao.getAllExpenses()
    val allBudgetLimits: Flow<List<BudgetLimit>> = financeDao.getAllBudgetLimits()
    val allSalaries: Flow<List<SalaryRecord>> = financeDao.getAllSalaries()
    val allSavingsGoals: Flow<List<SavingsGoal>> = financeDao.getAllSavingsGoals()
    val allBillReminders: Flow<List<BillReminder>> = financeDao.getAllBillReminders()
    val allChatMessages: Flow<List<ChatMessage>> = financeDao.getAllChatMessages()
    val allSimulatedSms: Flow<List<SimulatedSms>> = financeDao.getAllSimulatedSms()

    suspend fun insertExpense(expense: Expense) = financeDao.insertExpense(expense)
    suspend fun deleteExpense(expense: Expense) = financeDao.deleteExpense(expense)
    suspend fun deleteExpenseById(id: Int) = financeDao.deleteExpenseById(id)

    suspend fun insertBudgetLimit(limit: BudgetLimit) = financeDao.insertBudgetLimit(limit)
    suspend fun deleteBudgetLimit(limit: BudgetLimit) = financeDao.deleteBudgetLimit(limit)

    suspend fun insertSalary(salary: SalaryRecord) = financeDao.insertSalary(salary)

    suspend fun insertSavingsGoal(goal: SavingsGoal) = financeDao.insertSavingsGoal(goal)
    suspend fun deleteSavingsGoal(goal: SavingsGoal) = financeDao.deleteSavingsGoal(goal)

    suspend fun insertBillReminder(reminder: BillReminder) = financeDao.insertBillReminder(reminder)
    suspend fun deleteBillReminder(reminder: BillReminder) = financeDao.deleteBillReminder(reminder)

    suspend fun insertChatMessage(message: ChatMessage) = financeDao.insertChatMessage(message)
    suspend fun clearChatMessages() = financeDao.clearChatMessages()

    suspend fun insertSimulatedSms(sms: SimulatedSms) = financeDao.insertSimulatedSms(sms)
    suspend fun updateSimulatedSms(sms: SimulatedSms) = financeDao.updateSimulatedSms(sms)
}
