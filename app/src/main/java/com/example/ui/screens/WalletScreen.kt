package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.core.MoneyUtils
import com.example.data.local.BudgetEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.WalletTransactionEntity
import com.example.data.repository.LinkedReminderRequest
import com.example.ui.components.*
import com.example.ui.theme.AureliaSticker
import com.example.ui.theme.LocalAureliaPalette
import com.example.ui.theme.LocalAureliaStrings
import com.example.ui.viewmodel.AureliaViewModel
import java.math.BigDecimal

private val expenseCategories = listOf(
    "Food", "Shopping", "Education", "Transport", "Health",
    "Personal Care", "Entertainment", "Travel", "Other"
)
private val incomeCategories = listOf("Salary", "Allowance", "Freelance", "Gift", "Business", "Other")
private val paymentMethods = listOf("Cash", "Card", "bKash / Mobile", "Bank Transfer")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletScreen(
    vm: AureliaViewModel,
    onBack: () -> Unit
) {
    val s = LocalAureliaStrings.current
    val palette = LocalAureliaPalette.current
    val prefs by vm.preferences.collectAsState()
    val transactions by vm.transactions.collectAsState()
    val budgets by vm.budgets.collectAsState()
    val goals by vm.goalsFlowCompat()
    val reminders by vm.reminders.collectAsState()
    val isBangla = prefs.language.code == "bn"

    var selectedTab by remember { mutableStateOf(0) } // 0=Transactions, 1=Budgets, 2=Goals, 3=Recurring
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var showTxDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<WalletTransactionEntity?>(null) }
    var newTxIsIncome by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var previewReceiptPath by remember { mutableStateOf<String?>(null) }

    val actualTx = remember(transactions) { transactions.filter { !it.isProjected } }
    val recurringTx = remember(transactions) { transactions.filter { it.isRecurring } }

    val totalIncome = remember(actualTx) { MoneyUtils.sum(actualTx.filter { it.isIncome }.map { it.amountString }) }
    val totalExpense = remember(actualTx) { MoneyUtils.sum(actualTx.filter { !it.isIncome }.map { it.amountString }) }
    val balance = remember(totalIncome, totalExpense) { totalIncome.subtract(totalExpense) }

    val currentMonthKey = remember { DateUtils.monthKeyFromMillis(System.currentTimeMillis()) }
    val monthlyExpense = remember(actualTx, currentMonthKey) {
        MoneyUtils.sum(
            actualTx.filter { !it.isIncome && DateUtils.monthKeyFromMillis(it.dateMillis) == currentMonthKey }
                .map { it.amountString }
        )
    }

    val categorySlices = remember(actualTx) {
        actualTx.filter { !it.isIncome }
            .groupBy { it.category }
            .map { (cat, list) -> cat to MoneyUtils.sum(list.map { it.amountString }).toFloat() }
            .filter { it.second > 0f }
            .sortedByDescending { it.second }
    }

    val filteredTx = remember(actualTx, searchQuery, categoryFilter) {
        actualTx.filter { tx ->
            val catOk = categoryFilter == "ALL" || tx.category == categoryFilter
            val searchOk = searchQuery.isBlank() || tx.title.contains(searchQuery, true) || tx.category.contains(searchQuery, true)
            catOk && searchOk
        }
    }

    BackHandler(enabled = showTxDialog || showBudgetDialog || showGoalDialog || previewReceiptPath != null) {
        when {
            previewReceiptPath != null -> previewReceiptPath = null
            showTxDialog -> showTxDialog = false
            showBudgetDialog -> showBudgetDialog = false
            showGoalDialog -> showGoalDialog = false
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        1 -> showBudgetDialog = true
                        2 -> showGoalDialog = true
                        else -> {
                            editingTx = null
                            newTxIsIncome = false
                            showTxDialog = true
                        }
                    }
                },
                modifier = Modifier.testTag("wallet_add_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = s.add)
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AureliaTopBar(
                title = s.wallet,
                subtitle = "${s.currentBalance}: ${MoneyUtils.format(balance, prefs.currencyCode)}",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { vm.exportWalletCsv() }) {
                        Icon(Icons.Default.TableChart, contentDescription = s.exportCsv)
                    }
                    IconButton(onClick = {
                        val summary = "Income: ${MoneyUtils.format(totalIncome, prefs.currencyCode)} | Expenses: ${MoneyUtils.format(totalExpense, prefs.currencyCode)} | Balance: ${MoneyUtils.format(balance, prefs.currencyCode)}"
                        vm.exportWalletPdf(summary)
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = s.exportLabel)
                    }
                }
            )

            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(s.transactionsTab, maxLines = 1, softWrap = false) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(s.budgetsTab, maxLines = 1, softWrap = false) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(s.goalsTab, maxLines = 1, softWrap = false) })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(s.recurringTab, maxLines = 1, softWrap = false) })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Financial Summary Card
                item {
                    AureliaCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                        Text(s.currentBalance, style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = MoneyUtils.format(balance, prefs.currencyCode),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("wallet_balance_text")
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(s.totalIncome, style = MaterialTheme.typography.labelSmall)
                                Text(MoneyUtils.format(totalIncome, prefs.currencyCode), style = MaterialTheme.typography.titleSmall, color = palette.successColor)
                            }
                            Column {
                                Text(s.totalExpenses, style = MaterialTheme.typography.labelSmall)
                                Text(MoneyUtils.format(totalExpense, prefs.currencyCode), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                            }
                            Column {
                                Text("This Month", style = MaterialTheme.typography.labelSmall)
                                Text(MoneyUtils.format(monthlyExpense, prefs.currencyCode), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { editingTx = null; newTxIsIncome = true; showTxDialog = true },
                                modifier = Modifier.testTag("add_income_btn")
                            ) { Text(s.addIncome, maxLines = 1, softWrap = false) }
                            FilledTonalButton(
                                onClick = { editingTx = null; newTxIsIncome = false; showTxDialog = true },
                                modifier = Modifier.testTag("add_expense_btn")
                            ) { Text(s.addExpense, maxLines = 1, softWrap = false) }
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (categorySlices.isNotEmpty()) {
                            item {
                                AureliaCard {
                                    Text("Expense Category Breakdown", style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.height(6.dp))
                                    DonutBreakdownChart(slices = categorySlices, colors = palette.chartColors)
                                }
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(s.search) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item { FilterChip(selected = categoryFilter == "ALL", onClick = { categoryFilter = "ALL" }, label = { Text(s.all) }) }
                                items(expenseCategories) { cat ->
                                    FilterChip(selected = categoryFilter == cat, onClick = { categoryFilter = cat }, label = { Text(cat) })
                                }
                            }
                        }
                        if (filteredTx.isEmpty()) {
                            item {
                                AureliaEmptyState(
                                    title = s.noDataTitle,
                                    description = "Record income, daily expenses, and receipts with exact decimal accuracy.",
                                    icon = Icons.Default.AccountBalanceWallet,
                                    sticker = AureliaSticker.BOW
                                )
                            }
                        } else {
                            items(filteredTx, key = { it.id }) { tx ->
                                val linkedRem = tx.reminderId?.let { rId -> reminders.find { it.id == rId } }
                                AureliaCard {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(tx.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${tx.category} • ${tx.paymentMethod} • ${DateUtils.formatDate(tx.dateMillis, prefs.dateFormatPattern, isBangla)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (tx.notes.isNotBlank()) Text(tx.notes, style = MaterialTheme.typography.bodySmall)
                                            if (linkedRem != null && linkedRem.isEnabled && linkedRem.status != "COMPLETED" && linkedRem.status != "DISMISSED") {
                                                Spacer(Modifier.height(3.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("Reminder Active", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                    ReminderPriorityBadge(linkedRem.priority)
                                                }
                                            }
                                        }
                                        Text(
                                            text = (if (tx.isIncome) "+" else "-") + MoneyUtils.format(tx.amountString, prefs.currencyCode),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (tx.isIncome) palette.successColor else MaterialTheme.colorScheme.error
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (tx.receiptUri.isNotBlank()) {
                                            TextButton(onClick = { previewReceiptPath = tx.receiptUri }) {
                                                Text("View Receipt", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                            }
                                        }
                                        TextButton(onClick = { editingTx = tx; newTxIsIncome = tx.isIncome; showTxDialog = true }) {
                                            Text(s.edit, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                        }
                                        TextButton(onClick = { vm.deleteTransaction(tx) }) {
                                            Text(s.delete, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item { SectionHeader(title = "Monthly & Category Budgets ($currentMonthKey)") }
                        if (budgets.isEmpty()) {
                            item {
                                AureliaEmptyState(
                                    title = s.noDataTitle,
                                    description = "Set a monthly or category spending limit to receive gentle budget warnings.",
                                    icon = Icons.Default.PieChart,
                                    actionLabel = s.add,
                                    onAction = { showBudgetDialog = true },
                                    sticker = AureliaSticker.BOW
                                )
                            }
                        } else {
                            items(budgets, key = { it.id }) { b ->
                                val spent = if (b.category == "TOTAL") monthlyExpense else {
                                    MoneyUtils.sum(
                                        actualTx.filter {
                                            !it.isIncome && it.category == b.category &&
                                                DateUtils.monthKeyFromMillis(it.dateMillis) == b.monthKey
                                        }.map { it.amountString }
                                    )
                                }
                                val limit = MoneyUtils.parseZero(b.limitAmountString)
                                val ratio = MoneyUtils.percentage(spent, limit)
                                val isWarning = ratio >= 0.85f
                                AureliaCard {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (b.category == "TOTAL") "Monthly Total Budget" else "${b.category} Budget", style = MaterialTheme.typography.titleSmall)
                                        IconButton(onClick = { vm.deleteBudget(b.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text("${MoneyUtils.format(spent, prefs.currencyCode)} / ${MoneyUtils.format(limit, prefs.currencyCode)}", style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio.coerceIn(0f, 1f) },
                                        color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                    if (isWarning) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(s.budgetWarning, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item { SectionHeader(title = "${s.goalsTab} (${goals.size})") }
                        if (goals.isEmpty()) {
                            item {
                                AureliaEmptyState(
                                    title = s.noDataTitle,
                                    description = "Save toward dreams, education, travel, or an emergency cushion.",
                                    icon = Icons.Default.Savings,
                                    actionLabel = s.add,
                                    onAction = { showGoalDialog = true },
                                    sticker = AureliaSticker.BOW
                                )
                            }
                        } else {
                            items(goals, key = { it.id }) { goal ->
                                val saved = MoneyUtils.parseZero(goal.savedAmountString)
                                val target = MoneyUtils.parseZero(goal.targetAmountString)
                                val pct = MoneyUtils.percentage(saved, target).coerceIn(0f, 1f)
                                AureliaCard {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                        IconButton(onClick = { vm.deleteSavingsGoal(goal.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text("${MoneyUtils.format(saved, prefs.currencyCode)} / ${MoneyUtils.format(target, prefs.currencyCode)}", style = MaterialTheme.typography.bodyMedium)
                                    goal.deadlineMillis?.let {
                                        Text("Target: ${DateUtils.formatDate(it, prefs.dateFormatPattern, isBangla)}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                                    Spacer(Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(onClick = {
                                            val updated = saved.add(BigDecimal("500.00")).toPlainString()
                                            vm.saveSavingsGoal(goal.copy(savedAmountString = updated))
                                        }) { Text("+500", maxLines = 1, softWrap = false) }
                                        OutlinedButton(onClick = {
                                            val updated = saved.add(BigDecimal("1000.00")).toPlainString()
                                            vm.saveSavingsGoal(goal.copy(savedAmountString = updated))
                                        }) { Text("+1000", maxLines = 1, softWrap = false) }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        item {
                            SectionHeader(title = "Recurring Bills, Subscriptions & Income")
                            Text(
                                "Projected recurring schedules are clearly separated from actual balance totals until logged.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (recurringTx.isEmpty()) {
                            item {
                                AureliaEmptyState(
                                    title = s.noDataTitle,
                                    description = "Mark an income or expense as Recurring to track bills and subscriptions.",
                                    icon = Icons.Default.Repeat,
                                    sticker = AureliaSticker.BOW
                                )
                            }
                        } else {
                            items(recurringTx, key = { it.id }) { tx ->
                                AureliaCard {
                                    Text("${tx.title} (${tx.recurringInterval})", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${if (tx.isIncome) "Income" else "Bill"} • ${MoneyUtils.format(tx.amountString, prefs.currencyCode)} • ${if (tx.isProjected) "Projected" else "Actual"}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(onClick = {
                                        vm.saveTransaction(
                                            tx.copy(id = 0L, isProjected = false, dateMillis = System.currentTimeMillis(), createdAt = System.currentTimeMillis()),
                                            null
                                        )
                                    }) { Text("Log Occurrence Now") }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showTxDialog) {
        val editing = editingTx
        val linkedReminder = editing?.reminderId?.let { rId -> reminders.find { it.id == rId } }
        var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
        var amount by remember(editing) { mutableStateOf(editing?.amountString ?: "") }
        var isIncome by remember(editing, newTxIsIncome) { mutableStateOf(editing?.isIncome ?: newTxIsIncome) }
        var category by remember(editing, newTxIsIncome) { mutableStateOf(editing?.category ?: if (newTxIsIncome) "Salary" else "Food") }
        var customCat by remember { mutableStateOf("") }
        var payment by remember(editing) { mutableStateOf(editing?.paymentMethod ?: "Cash") }
        var notes by remember(editing) { mutableStateOf(editing?.notes ?: "") }
        var receiptUri by remember(editing) { mutableStateOf(editing?.receiptUri ?: "") }
        var isRecurring by remember(editing) { mutableStateOf(editing?.isRecurring ?: false) }
        var interval by remember(editing) { mutableStateOf(editing?.recurringInterval ?: "MONTHLY") }
        var isProjected by remember(editing) { mutableStateOf(editing?.isProjected ?: false) }
        var reminderState by remember(editing, linkedReminder) {
            mutableStateOf(
                ReminderConfigState.fromEntity(
                    entity = linkedReminder,
                    fallbackTriggerMillis = LinkedReminderRequest.defaultNextHourMillis(),
                    defaultRepeat = if (editing?.isRecurring == true && (editing.recurringInterval == "WEEKLY" || editing.recurringInterval == "MONTHLY")) editing.recurringInterval else "NONE"
                )
            )
        }
        var err by remember { mutableStateOf<String?>(null) }

        val receiptPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) vm.importClothingPhoto(uri) { receiptUri = it }
        }

        AlertDialog(
            onDismissRequest = { showTxDialog = false },
            title = { Text(if (editing == null) (if (isIncome) s.addIncome else s.addExpense) else s.edit) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !isIncome, onClick = { isIncome = false; category = "Food" }, label = { Text("Expense") })
                        FilterChip(selected = isIncome, onClick = { isIncome = true; category = "Salary" }, label = { Text("Income") })
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it; err = null }, label = { Text("Title*") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("tx_title_input"))
                    OutlinedTextField(value = amount, onValueChange = { amount = it; err = null }, label = { Text("Amount*") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val cats = if (isIncome) incomeCategories else expenseCategories
                        items(cats) { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                    }
                    OutlinedTextField(value = customCat, onValueChange = { customCat = it }, label = { Text("Or Custom Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(paymentMethods) { p -> FilterChip(selected = payment == p, onClick = { payment = p }, label = { Text(p) }) }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Text(if (receiptUri.isBlank()) "Attach Receipt" else "Receipt Attached")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isRecurring, onCheckedChange = { isRecurring = it })
                        Text("Recurring", style = MaterialTheme.typography.bodySmall)
                        if (isRecurring) {
                            Spacer(Modifier.width(8.dp))
                            Checkbox(checked = isProjected, onCheckedChange = { isProjected = it })
                            Text("Projected Only", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (isRecurring) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("WEEKLY", "MONTHLY").forEach { iv ->
                                FilterChip(selected = interval == iv, onClick = { interval = iv }, label = { Text(iv) })
                            }
                        }
                    }
                    UnifiedReminderSection(
                        state = reminderState,
                        onStateChange = { reminderState = it; err = null },
                        use24Hour = prefs.use24HourTime,
                        dateFormatPattern = prefs.dateFormatPattern,
                        isBangla = isBangla,
                        testTagPrefix = "wallet_reminder"
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = MoneyUtils.parseOrNull(amount)
                    if (title.isBlank()) { err = s.validationRequired; return@Button }
                    if (parsed == null || parsed <= BigDecimal.ZERO) { err = s.validationInvalidNumber; return@Button }
                    if (reminderState.isPastTrigger()) {
                        err = "Please select a future reminder date and time or disable the reminder."
                        return@Button
                    }
                    val finalCat = customCat.trim().ifBlank { category }
                    val tx = (editing ?: WalletTransactionEntity(
                        title = title.trim(),
                        amountString = parsed.toPlainString(),
                        isIncome = isIncome,
                        category = finalCat,
                        dateMillis = System.currentTimeMillis()
                    )).copy(
                        title = title.trim(),
                        amountString = parsed.toPlainString(),
                        isIncome = isIncome,
                        category = finalCat,
                        paymentMethod = payment,
                        notes = notes.trim(),
                        receiptUri = receiptUri,
                        isRecurring = isRecurring,
                        recurringInterval = if (isRecurring) interval else "NONE",
                        isProjected = if (isRecurring) isProjected else false
                    )
                    vm.saveTransaction(tx, reminderState.toRequest())
                    showTxDialog = false
                }, modifier = Modifier.testTag("save_tx_btn")) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showTxDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showBudgetDialog) {
        var category by remember { mutableStateOf("TOTAL") }
        var limit by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Set Monthly Budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { FilterChip(selected = category == "TOTAL", onClick = { category = "TOTAL" }, label = { Text("Monthly Total") }) }
                        items(expenseCategories) { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                    }
                    OutlinedTextField(value = limit, onValueChange = { limit = it; err = null }, label = { Text("Limit Amount*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = MoneyUtils.parseOrNull(limit)
                    if (parsed == null || parsed <= BigDecimal.ZERO) { err = s.validationInvalidNumber; return@Button }
                    vm.saveBudget(BudgetEntity(category = category, limitAmountString = parsed.toPlainString(), monthKey = currentMonthKey))
                    showBudgetDialog = false
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showBudgetDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showGoalDialog) {
        var title by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("") }
        var saved by remember { mutableStateOf("0") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("New Savings Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it; err = null }, label = { Text("Goal Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = target, onValueChange = { target = it; err = null }, label = { Text("Target Amount*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = saved, onValueChange = { saved = it }, label = { Text("Initial Saved") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val t = MoneyUtils.parseOrNull(target)
                    if (title.isBlank()) { err = s.validationRequired; return@Button }
                    if (t == null || t <= BigDecimal.ZERO) { err = s.validationInvalidNumber; return@Button }
                    val sv = MoneyUtils.parseZero(saved)
                    vm.saveSavingsGoal(SavingsGoalEntity(title = title.trim(), targetAmountString = t.toPlainString(), savedAmountString = sv.toPlainString(), deadlineMillis = DateUtils.addDays(System.currentTimeMillis(), 90)))
                    showGoalDialog = false
                }) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showGoalDialog = false }) { Text(s.cancel) } }
        )
    }

    previewReceiptPath?.let { ImagePreviewDialog(it, "Receipt") { previewReceiptPath = null } }
}

@Composable
private fun AureliaViewModel.goalsFlowCompat(): State<List<SavingsGoalEntity>> = savingsGoals.collectAsState()
