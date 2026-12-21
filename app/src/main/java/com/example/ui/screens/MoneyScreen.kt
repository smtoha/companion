package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryBudget
import com.example.data.CurrencyHelper
import com.example.data.DefaultCategories
import com.example.data.FinanceTransaction
import com.example.data.RecurringTransaction
import com.example.data.SavingsGoal
import com.example.data.UserSettings
import com.example.ui.components.AnalyticsBarChart
import com.example.ui.components.BarDatum
import com.example.ui.components.CategoryBreakdownDonut
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.CompanionCard
import com.example.ui.components.GlassIconCircleButton
import com.example.ui.components.LeatherWalletArtwork
import com.example.ui.components.SavingsLaptopArtwork
import com.example.ui.components.SectionHeader
import com.example.ui.i18n.strings
import com.example.ui.theme.BalanceGlassEnd
import com.example.ui.theme.BalanceGlassStart
import com.example.ui.theme.BalanceHeroEnd
import com.example.ui.theme.BalanceHeroStart
import com.example.ui.theme.CompanionTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyScreen(
    settings: UserSettings,
    transactions: List<FinanceTransaction>,
    categoryBudgets: List<CategoryBudget>,
    savingsGoals: List<SavingsGoal>,
    recurringTransactions: List<RecurringTransaction>,
    todayDateKey: String,
    currentMonthKey: String,
    onAddOrUpdateTransaction: (FinanceTransaction, Boolean) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onSaveCategoryBudget: (String, Double, Boolean) -> Unit,
    onAddSavingsGoal: (String, Double, Double, String) -> Unit,
    onAddGoalFunds: (SavingsGoal, Double) -> Unit,
    onDeleteSavingsGoal: (String) -> Unit,
    onAddRecurring: (RecurringTransaction) -> Unit,
    onApplyRecurring: (RecurringTransaction) -> Unit,
    onDeleteRecurring: (String) -> Unit,
    onScanReceiptUri: (Uri) -> Unit,
    onExportPdf: () -> Unit
) {
    val s = strings()
    val c = CompanionTheme.colors
    val haptic = LocalHapticFeedback.current
    val currencySym = CurrencyHelper.symbol(settings.currencyCode)
    var chartTab by rememberSaveable { mutableIntStateOf(0) } // 0: This Week, 1: This Month, 2: Daily, 3: In vs Out
    var showTxDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showRecurringDialog by remember { mutableStateOf(false) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onScanReceiptUri(uri)
    }

    val monthTxs = remember(transactions, currentMonthKey) {
        transactions.filter { it.monthKey == currentMonthKey }
    }
    val prevMonthKey = remember(currentMonthKey) { previousMonthKeyOf(currentMonthKey) }
    val prevMonthExpense = remember(transactions, prevMonthKey) {
        transactions.filter { it.monthKey == prevMonthKey && it.type == "expense" }.sumOf { it.amount }
    }
    val totalIncome = remember(monthTxs) { monthTxs.filter { it.type == "income" }.sumOf { it.amount } }
    val totalExpense = remember(monthTxs) { monthTxs.filter { it.type == "expense" }.sumOf { it.amount } }
    val momDeltaPct: Int? = remember(totalExpense, prevMonthExpense) {
        if (prevMonthExpense > 0.0) (((totalExpense - prevMonthExpense) / prevMonthExpense) * 100.0).toInt()
        else null
    }
    val allTimeBalance = remember(transactions) {
        transactions.sumOf { if (it.type == "income") it.amount else -it.amount }
    }
    val remainingBudget = settings.monthlyBudget - totalExpense
    val savingsRatePct = if (totalIncome > 0) (((totalIncome - totalExpense) / totalIncome) * 100.0).toInt() else 0
    val budgetRatio = if (settings.monthlyBudget > 0) (totalExpense / settings.monthlyBudget).toFloat() else 0f

    val categoryExpenses = remember(monthTxs) {
        monthTxs.filter { it.type == "expense" }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }

    val allExpenseCategories = remember(categoryBudgets) {
        (DefaultCategories.expenseCategories + categoryBudgets.map { it.categoryName }).distinct()
    }

    val chartData = remember(transactions, chartTab, todayDateKey) {
        when (chartTab) {
            0 -> buildLast7DaysData(transactions)
            1 -> buildLast6MonthsData(transactions, includeIncome = false)
            2 -> buildDailyBreakdownData(monthTxs)
            else -> buildLast6MonthsData(transactions, includeIncome = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header Bar (Exact Companion v1.0 Money Management Header)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(c.successMuted)
                            .border(1.dp, c.success.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = c.success,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = s.moneyManagement,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconCircleButton(
                        icon = Icons.Filled.DocumentScanner,
                        contentDescription = if (s.isBangla) "রসিদ স্ক্যান" else "Scan Receipt",
                        onClick = {
                            receiptPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        tint = Color(0xFF7B68EE),
                        modifier = Modifier.testTag("scan_receipt_button")
                    )
                    GlassIconCircleButton(
                        icon = Icons.Filled.PictureAsPdf,
                        contentDescription = s.exportPdf,
                        onClick = onExportPdf,
                        tint = c.accentBlue,
                        modifier = Modifier.testTag("export_pdf_button")
                    )
                    GlassIconCircleButton(
                        icon = Icons.Filled.Add,
                        contentDescription = s.addTransaction,
                        onClick = {
                            editingTx = null
                            showTxDialog = true
                        },
                        tint = if (c.isDark) Color.White else Color(0xFF285CE0),
                        containerBrush = if (c.isDark) {
                            Brush.linearGradient(listOf(Color(0xFF4C80FF), Color(0xFF2F5CE0)))
                        } else {
                            Brush.linearGradient(listOf(Color(0xFFD2E2FF), Color(0xFFB3CEFF)))
                        },
                        borderColor = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.testTag("add_transaction_button")
                    )
                }
            }
        }

        // 2. Frosted Icy-Blue Glass Current Balance Card with Royal-Blue 3D Wallet (Exact Companion v1.0!)
        item {
            val heroBg = if (c.isDark) {
                Brush.linearGradient(listOf(BalanceHeroStart, BalanceHeroEnd))
            } else {
                Brush.linearGradient(listOf(BalanceGlassStart, BalanceGlassEnd))
            }
            val heroText = if (c.isDark) Color.White else Color(0xFF111B33)
            val heroSub = if (c.isDark) Color(0xFFD5E4FF) else Color(0xFF4A5B7C)
            val heroGreen = if (c.isDark) Color(0xFF79F5B4) else Color(0xFF159A60)
            val heroRed = if (c.isDark) Color(0xFFFF9AA2) else Color(0xFFD63B4C)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(heroBg)
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f), Color(0x6692B8FF))),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.currentBalance,
                                style = MaterialTheme.typography.labelLarge,
                                color = heroSub
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = CurrencyHelper.format(allTimeBalance, settings.currencyCode),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 27.sp,
                                    color = heroText,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (savingsRatePct >= 0) "↑ +$savingsRatePct%" else "↓ $savingsRatePct%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (savingsRatePct >= 0) heroGreen else heroRed
                                )
                            }
                        }

                        LeatherWalletArtwork(modifier = Modifier.size(66.dp))
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${s.monthlyBudget}: ${CurrencyHelper.format(settings.monthlyBudget, settings.currencyCode)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = heroSub
                        )
                        Text(
                            text = "${s.remainingBudget}: ${CurrencyHelper.format(remainingBudget, settings.currencyCode)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (remainingBudget < 0) heroRed else heroGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { budgetRatio.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                        color = if (budgetRatio >= 1f) heroRed else Color(0xFF3B74FF),
                        trackColor = Color.White.copy(alpha = if (c.isDark) 0.25f else 0.65f)
                    )
                }
            }
        }

        // Overspending / Budget Alert Glass Banner
        if (budgetRatio >= 0.85f && settings.monthlyBudget > 0) {
            item {
                val isOver = budgetRatio >= 1f
                CompanionCard(
                    cornerRadius = 18.dp,
                    containerColor = if (isOver) c.dangerMuted else c.accentGoldMuted,
                    borderColor = if (isOver) c.danger else c.warning
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (isOver) c.danger else c.warning,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isOver) s.budgetAlertOver else "${s.budgetAlertNear} (${(budgetRatio * 100).toInt()}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 3. Income vs Expenses Frosted White Glass Cards (Exact Companion v1.0 Dual Cards)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompanionCard(modifier = Modifier.weight(1f), cornerRadius = 22.dp) {
                    Text(s.income, style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = CurrencyHelper.format(totalIncome, settings.currencyCode),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = c.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "↗",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = c.success
                        )
                    }
                }
                CompanionCard(modifier = Modifier.weight(1f), cornerRadius = 22.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.expenses, style = MaterialTheme.typography.labelLarge, color = c.textSecondary)
                        if (momDeltaPct != null) {
                            val improved = momDeltaPct <= 0
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (improved) c.success.copy(alpha = 0.14f) else c.danger.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${if (momDeltaPct > 0) "↑+" else "↓"}$momDeltaPct% mo",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (improved) c.success else c.danger,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = CurrencyHelper.format(totalExpense, settings.currencyCode),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = c.danger,
                            maxLines = 1
                        )
                        Text(
                            text = "→",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = c.danger
                        )
                    }
                }
            }
        }

        // 4. Smooth Area Spline Analytics Glass Card with Soft Blue Pill Switcher
        item {
            CompanionCard(cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(s.thisWeek, s.thisMonth, s.daily, "In vs Out").forEachIndexed { idx, label ->
                        val active = chartTab == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) {
                                        if (c.isDark) Color(0xFF3B74FF) else Color(0xFFC5DAFF)
                                    } else Color.Transparent
                                )
                                .clickable { chartTab = idx }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) {
                                    if (c.isDark) Color.White else Color(0xFF2152D4)
                                } else c.textSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                AnalyticsBarChart(
                    data = chartData,
                    currencySymbol = currencySym,
                    showSecondary = chartTab == 3
                )
            }
        }

        // 5. Categories Circular Icon Strip + Live Donut Breakdown (Exact Poster Showcase!)
        item {
            SectionHeader(
                title = s.categories,
                actionLabel = "${s.viewAll} →",
                onActionClick = { showCategoryDialog = true }
            )
            Spacer(Modifier.height(6.dp))

            // Quick Pastel-Glass Category Circles Strip + Add Button
            CompanionCard(cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    allExpenseCategories.take(6).forEach { cat ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showCategoryDialog = true }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            CategoryIconBadge(category = cat, size = 48.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    // Add Custom Category / Budget Circle Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showCategoryDialog = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(c.accentBlueMuted)
                                .border(1.dp, c.accentBlue.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add category budget", tint = c.accentBlue)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.borderSubtle.copy(alpha = 0.3f)))
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryBreakdownDonut(
                        slices = categoryExpenses.take(6),
                        centerTitle = CurrencyHelper.format(totalExpense, settings.currencyCode),
                        centerSubtitle = s.expenses
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (categoryExpenses.isEmpty()) {
                            Text(
                                text = "Add expenses to see live category analytics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        } else {
                            categoryExpenses.take(4).forEach { (cat, amt) ->
                                val limit = categoryBudgets.firstOrNull { it.categoryName.equals(cat, ignoreCase = true) }?.monthlyLimit
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cat, style = MaterialTheme.typography.labelMedium, color = c.textPrimary, maxLines = 1)
                                        Text(
                                            CurrencyHelper.format(amt, settings.currencyCode),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = if (limit != null && limit > 0 && amt > limit) c.danger else c.textSecondary
                                        )
                                    }
                                    if (limit != null && limit > 0) {
                                        Spacer(Modifier.height(3.dp))
                                        LinearProgressIndicator(
                                            progress = { (amt / limit).toFloat().coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                                            color = if (amt > limit) c.danger else c.accentGold,
                                            trackColor = c.borderSubtle.copy(alpha = 0.4f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Savings Goals Section with Custom Laptop Emblem (Exact Poster Card!)
        item {
            SectionHeader(
                title = s.savingsGoals,
                actionLabel = "+ Goal",
                onActionClick = { showGoalDialog = true }
            )
            Spacer(Modifier.height(6.dp))
            if (savingsGoals.isEmpty()) {
                CompanionCard(cornerRadius = 22.dp, onClick = { showGoalDialog = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SavingsLaptopArtwork(modifier = Modifier.size(48.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Create your first Savings Goal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary
                            )
                            Text(
                                text = "Track goals like Buy a Laptop, Emergency Fund, or Hajj.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    savingsGoals.forEach { goal ->
                        val pct = if (goal.targetAmount > 0) (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f) else 0f
                        CompanionCard(cornerRadius = 22.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SavingsLaptopArtwork(modifier = Modifier.size(48.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Savings Goal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textSecondary
                                    )
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = c.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${CurrencyHelper.format(goal.savedAmount, settings.currencyCode)} / ${CurrencyHelper.format(goal.targetAmount, settings.currencyCode)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = c.textSecondary
                                    )
                                }
                                Text(
                                    text = "${(pct * 100).toInt()}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = c.accentBlue
                                )
                                IconButton(onClick = { onDeleteSavingsGoal(goal.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete goal", tint = c.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                                color = c.success,
                                trackColor = c.borderSubtle.copy(alpha = 0.45f)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (goal.targetAmount > 0 && goal.savedAmount + 500.0 >= goal.targetAmount) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        onAddGoalFunds(goal, 500.0)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("+${currencySym}500", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (goal.targetAmount > 0 && goal.savedAmount + 1000.0 >= goal.targetAmount) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        onAddGoalFunds(goal, 1000.0)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("+${currencySym}1,000", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6b. Recurring Bills & Monthly Salary Templates
        item {
            SectionHeader(
                title = if (s.isBangla) "নিয়মিত বিল ও আয়" else "Recurring Bills & Income",
                actionLabel = "+ Recurring",
                onActionClick = { showRecurringDialog = true }
            )
            Spacer(Modifier.height(6.dp))
            if (recurringTransactions.isEmpty()) {
                CompanionCard(cornerRadius = 22.dp, onClick = { showRecurringDialog = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(c.accentBlueMuted),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Autorenew,
                                contentDescription = null,
                                tint = c.accentBlue,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (s.isBangla) "মাসিক বিল বা বেতন সেট করুন" else "Set up monthly bills or salary",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary
                            )
                            Text(
                                text = if (s.isBangla) "ভাড়া, বিদ্যুৎ বিল বা বেতন এক ট্যাপে যোগ করুন" else "Log Rent, Electricity, Tuition, or Salary in one tap each month.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recurringTransactions.forEach { item ->
                        val loggedThisMonth = item.lastAppliedMonthKey == currentMonthKey
                        val isInc = item.type == "income"
                        CompanionCard(
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(category = item.category, size = 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = c.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Day ${item.dayOfMonth} • ${CurrencyHelper.format(item.amount, settings.currencyCode)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = if (isInc) c.success else c.textSecondary
                                    )
                                }
                                if (loggedThisMonth) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = c.success.copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = c.success, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Logged", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = c.success)
                                        }
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onApplyRecurring(item)
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Log Now", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                                IconButton(onClick = { onDeleteRecurring(item.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete recurring", tint = c.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Recent Transactions List
        item {
            SectionHeader(
                title = s.recentTransactions,
                actionLabel = s.exportPdf,
                onActionClick = onExportPdf
            )
        }

        if (transactions.isEmpty()) {
            item {
                CompanionCard(cornerRadius = 22.dp) {
                    Text(
                        text = "No transactions recorded yet. Tap + above or use Companion Voice AI to add income or expenses.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                }
            }
        } else {
            items(transactions.take(30), key = { it.id }) { tx ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDeleteTransaction(tx.id)
                            true
                        } else false
                    }
                )
                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = false,
                    backgroundContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(c.danger.copy(alpha = 0.88f))
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete transaction",
                                tint = Color.White
                            )
                        }
                    }
                ) {
                    CompanionCard(
                        cornerRadius = 20.dp,
                        onClick = {
                            editingTx = tx
                            showTxDialog = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(category = tx.category, size = 42.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tx.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${tx.category} • ${tx.paymentMethod} • ${tx.dateKey}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary
                                )
                                if (tx.note.isNotBlank()) {
                                    Text(
                                        text = tx.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            val isIncome = tx.type == "income"
                            Text(
                                text = "${if (isIncome) "+" else "-"}${CurrencyHelper.format(tx.amount, settings.currencyCode)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = if (isIncome) c.success else c.danger
                            )
                            IconButton(onClick = { onDeleteTransaction(tx.id) }) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete transaction",
                                    tint = c.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTxDialog) {
        TransactionEditorDialog(
            initial = editingTx,
            defaultDateKey = todayDateKey,
            expenseCategories = allExpenseCategories,
            currencySymbol = currencySym,
            onDismiss = { showTxDialog = false },
            onSave = { tx, isEdit ->
                onAddOrUpdateTransaction(tx, isEdit)
                showTxDialog = false
            }
        )
    }

    if (showCategoryDialog) {
        CategoryBudgetDialog(
            existingCategories = allExpenseCategories,
            currencySymbol = currencySym,
            onDismiss = { showCategoryDialog = false },
            onSave = { name, limit, custom ->
                onSaveCategoryBudget(name, limit, custom)
                showCategoryDialog = false
            }
        )
    }

    if (showGoalDialog) {
        SavingsGoalDialog(
            currencySymbol = currencySym,
            onDismiss = { showGoalDialog = false },
            onSave = { title, target, saved, deadline ->
                onAddSavingsGoal(title, target, saved, deadline)
                showGoalDialog = false
            }
        )
    }

    if (showRecurringDialog) {
        RecurringTransactionDialog(
            expenseCategories = allExpenseCategories,
            currencySymbol = currencySym,
            onDismiss = { showRecurringDialog = false },
            onSave = { item ->
                onAddRecurring(item)
                showRecurringDialog = false
            }
        )
    }
}

@Composable
private fun TransactionEditorDialog(
    initial: FinanceTransaction?,
    defaultDateKey: String,
    expenseCategories: List<String>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (FinanceTransaction, Boolean) -> Unit
) {
    var type by remember { mutableStateOf(initial?.type ?: "expense") }
    var amountText by remember { mutableStateOf(if (initial != null && initial.amount > 0) initial.amount.toString() else "") }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Food") }
    var paymentMethod by remember { mutableStateOf(initial?.paymentMethod ?: "Cash") }
    var dateKey by remember { mutableStateOf(initial?.dateKey?.ifBlank { defaultDateKey } ?: defaultDateKey) }

    val cats = if (type == "income") DefaultCategories.incomeCategories else expenseCategories

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Transaction" else "Edit Transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == "expense",
                        onClick = { type = "expense"; if (category !in expenseCategories) category = "Food" },
                        label = { Text("Expense") }
                    )
                    FilterChip(
                        selected = type == "income",
                        onClick = { type = "income"; if (category !in DefaultCategories.incomeCategories) category = "Salary" },
                        label = { Text("Income") }
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_amount_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g., Lunch, Tuition, Salary)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tx_title_input")
                )
                Text("Category", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cats.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Text("Payment Method", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DefaultCategories.paymentMethods.forEach { pm ->
                        FilterChip(
                            selected = paymentMethod == pm,
                            onClick = { paymentMethod = pm },
                            label = { Text(pm) }
                        )
                    }
                }
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt > 0 && title.isNotBlank() && dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
                        onSave(
                            FinanceTransaction(
                                id = initial?.id ?: "",
                                type = type,
                                amount = amt,
                                category = category,
                                title = title.trim(),
                                note = note.trim(),
                                paymentMethod = paymentMethod,
                                dateKey = dateKey,
                                monthKey = dateKey.take(7)
                            ),
                            initial != null
                        )
                    }
                },
                modifier = Modifier.testTag("tx_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CategoryBudgetDialog(
    existingCategories: List<String>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (String, Double, Boolean) -> Unit
) {
    var catName by remember { mutableStateOf("") }
    var limitText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Category Budget / Custom Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select existing or type a new custom category:", style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    existingCategories.forEach { cat ->
                        FilterChip(
                            selected = catName == cat,
                            onClick = { catName = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = catName,
                    onValueChange = { catName = it },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Monthly Limit ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val limit = limitText.toDoubleOrNull() ?: 0.0
                if (catName.isNotBlank() && limit >= 0.0) {
                    val isCustom = catName.trim() !in DefaultCategories.expenseCategories
                    onSave(catName.trim(), limit, isCustom)
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SavingsGoalDialog(
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var savedText by remember { mutableStateOf("0") }
    var deadline by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Savings Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Name (e.g., Buy a Laptop)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Target Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = savedText,
                    onValueChange = { savedText = it },
                    label = { Text("Already Saved ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("Target Date (YYYY-MM-DD, optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val target = targetText.toDoubleOrNull() ?: 0.0
                val saved = savedText.toDoubleOrNull() ?: 0.0
                if (title.isNotBlank() && target > 0) {
                    onSave(title.trim(), target, saved.coerceAtLeast(0.0), deadline.trim())
                }
            }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun buildLast7DaysData(transactions: List<FinanceTransaction>): List<BarDatum> {
    val dayFmt = SimpleDateFormat("EEE", Locale.US)
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val result = mutableListOf<BarDatum>()
    for (offset in 6 downTo 0) {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -offset) }
        val key = keyFmt.format(cal.time)
        val label = dayFmt.format(cal.time)
        val exp = transactions.filter { it.type == "expense" && it.dateKey == key }.sumOf { it.amount }
        result.add(BarDatum(label = label, value = exp))
    }
    return result
}

private fun buildLast6MonthsData(transactions: List<FinanceTransaction>, includeIncome: Boolean): List<BarDatum> {
    val mFmt = SimpleDateFormat("MMM", Locale.US)
    val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val result = mutableListOf<BarDatum>()
    for (offset in 5 downTo 0) {
        val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }
        val key = keyFmt.format(cal.time)
        val label = mFmt.format(cal.time)
        val exp = transactions.filter { it.type == "expense" && it.monthKey == key }.sumOf { it.amount }
        val inc = if (includeIncome) transactions.filter { it.type == "income" && it.monthKey == key }.sumOf { it.amount } else 0.0
        result.add(BarDatum(label = label, value = exp, secondaryValue = inc))
    }
    return result
}

private fun buildDailyBreakdownData(monthTxs: List<FinanceTransaction>): List<BarDatum> {
    val buckets = listOf(1..5 to "1-5", 6..10 to "6-10", 11..15 to "11-15", 16..20 to "16-20", 21..25 to "21-25", 26..31 to "26-31")
    return buckets.map { (range, label) ->
        val sum = monthTxs.filter { tx ->
            tx.type == "expense" && (tx.dateKey.takeLast(2).toIntOrNull() in range)
        }.sumOf { it.amount }
        BarDatum(label = label, value = sum)
    }
}

private fun previousMonthKeyOf(monthKey: String): String {
    return try {
        val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val cal = Calendar.getInstance().apply {
            time = fmt.parse(monthKey)!!
            add(Calendar.MONTH, -1)
        }
        fmt.format(cal.time)
    } catch (_: Exception) {
        ""
    }
}

@Composable
private fun RecurringTransactionDialog(
    expenseCategories: List<String>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (RecurringTransaction) -> Unit
) {
    var type by remember { mutableStateOf("expense") }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Bills") }
    var dayText by remember { mutableStateOf("1") }
    val cats = if (type == "income") DefaultCategories.incomeCategories else expenseCategories

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Monthly Recurring Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == "expense",
                        onClick = { type = "expense"; if (category !in expenseCategories) category = "Bills" },
                        label = { Text("Bill / Expense") }
                    )
                    FilterChip(
                        selected = type == "income",
                        onClick = { type = "income"; if (category !in DefaultCategories.incomeCategories) category = "Salary" },
                        label = { Text("Salary / Income") }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Name (e.g., Rent, Wi-Fi, Salary)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = dayText,
                        onValueChange = { dayText = it },
                        label = { Text("Day (1-28)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cats.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                val day = (dayText.toIntOrNull() ?: 1).coerceIn(1, 28)
                if (title.isNotBlank() && amt > 0.0) {
                    onSave(
                        RecurringTransaction(
                            type = type,
                            title = title.trim(),
                            amount = amt,
                            category = category,
                            dayOfMonth = day
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
