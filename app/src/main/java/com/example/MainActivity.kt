package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.*
import com.example.ui.theme.FinAiTheme
import com.example.ui.viewmodel.FinanceViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: FinanceViewModel = viewModel()
      val themeMode by viewModel.themeMode.collectAsState()
      val isLocked by viewModel.isScreenLocked.collectAsState()

      FinAiTheme(themeMode = themeMode) {
        if (isLocked) {
          PinLockScreen(
            viewModel = viewModel,
            modifier = Modifier.fillMaxSize()
          )
        } else {
          val navController = rememberNavController()
          NavHost(
            navController = navController,
            startDestination = "home_screen"
          ) {
            composable("home_screen") {
              HomeScreen(
                viewModel = viewModel,
                onNavigateToExpenses = { navController.navigate("expense_screen") },
                onNavigateToBudget = { navController.navigate("budget_screen") },
                onNavigateToSavings = { navController.navigate("savings_screen") },
                onNavigateToAi = { navController.navigate("ai_screen") },
                onNavigateToReminders = { navController.navigate("reminder_screen") }
              )
            }
            composable("expense_screen") {
              ExpenseScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
              )
            }
            composable("budget_screen") {
              BudgetScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
              )
            }
            composable("savings_screen") {
              SavingsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
              )
            }
            composable("ai_screen") {
              AiScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
              )
            }
            composable("reminder_screen") {
              ReminderScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
              )
            }
          }
        }
      }
    }
  }
}
