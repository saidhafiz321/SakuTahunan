package com.example

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ExpenseRecord
import com.example.data.ExpenseRepository
import com.example.data.IncomeRecord
import com.example.data.local.LocalExpenseRepository
import com.example.data.local.LocalToCloudMigrator
import com.example.ui.AppTab
import com.example.ui.EntryKindFilter
import com.example.ui.ExpenseViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AddEditExpenseSheet
import com.example.ui.components.EntrySheetMode
import com.example.ui.screens.BudgetSettingsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EvaluationScreen
import com.example.ui.screens.SavingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.SakuTahunTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePrefs
import com.example.util.ExportHelper
import com.example.util.Formatters
import com.example.util.PdfReportGenerator
import com.example.util.ReminderHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SakuTahunRoot()
        }
    }
}

@Composable
private fun SakuTahunRoot() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("sakutahun_mode", android.content.Context.MODE_PRIVATE)
    }
    var themeMode by remember(context) { mutableStateOf(ThemePrefs.load(context)) }
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val onSetThemeMode: (ThemeMode) -> Unit = { newMode ->
        themeMode = newMode
        ThemePrefs.save(context, newMode)
    }
    val onCycleTheme: () -> Unit = {
        val next = when (themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        onSetThemeMode(next)
    }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var useLocalMode by remember { mutableStateOf(prefs.getBoolean("use_local_mode", false)) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null && useLocalMode) {
                useLocalMode = false
                prefs.edit().putBoolean("use_local_mode", false).apply()
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    SakuTahunTheme(darkTheme = darkTheme) {
        val user = currentUser
        when {
            user != null -> {
                val uid = user.uid
                key(uid) {
                    SakuTahunMainContent(
                        sessionKey = uid,
                        isLocalMode = false,
                        userEmail = user.email ?: "",
                        userName = user.displayName ?: "",
                        themeMode = themeMode,
                        onCycleTheme = onCycleTheme,
                        onSetThemeMode = onSetThemeMode,
                        onExitLocalMode = {}
                    )
                }
            }
            useLocalMode -> {
                key("local_device_mode") {
                    SakuTahunMainContent(
                        sessionKey = "local_device_mode",
                        isLocalMode = true,
                        userEmail = "",
                        userName = "Sahabat",
                        themeMode = themeMode,
                        onCycleTheme = onCycleTheme,
                        onSetThemeMode = onSetThemeMode,
                        onExitLocalMode = {
                            useLocalMode = false
                            prefs.edit().putBoolean("use_local_mode", false).apply()
                        }
                    )
                }
            }
            else -> {
                AuthScreen(
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        useLocalMode = false
                        prefs.edit().putBoolean("use_local_mode", false).apply()
                    },
                    onContinueLocal = {
                        useLocalMode = true
                        prefs.edit().putBoolean("use_local_mode", true).apply()
                    }
                )
            }
        }
    }
}

private data class NavTabItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavTabItem(AppTab.DASHBOARD, R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    NavTabItem(AppTab.TRANSACTIONS, R.string.nav_transactions, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_transactions"),
    NavTabItem(AppTab.SAVINGS, R.string.nav_savings, Icons.Rounded.Savings, Icons.Outlined.Savings, "nav_savings"),
    NavTabItem(AppTab.EVALUATION, R.string.nav_evaluation, Icons.Rounded.Analytics, Icons.Outlined.Analytics, "nav_evaluation"),
    NavTabItem(AppTab.PLAN, R.string.nav_plan, Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_plan")
)

@Composable
private fun SakuTahunMainContent(
    sessionKey: String,
    isLocalMode: Boolean,
    userEmail: String,
    userName: String,
    themeMode: ThemeMode,
    onCycleTheme: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onExitLocalMode: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ExpenseViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val dataSource = if (isLocalMode) {
                    LocalExpenseRepository(appContext)
                } else {
                    ExpenseRepository(appContext)
                }
                ExpenseViewModel(dataSource)
            }
        }
    )

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val settings by viewModel.effectiveSettings.collectAsStateWithLifecycle()
    val periodMonths by viewModel.periodMonths.collectAsStateWithLifecycle()
    val monthlyPlans by viewModel.monthlyPlansState.collectAsStateWithLifecycle()
    val recurringList by viewModel.recurringState.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.savingsGoalsState.collectAsStateWithLifecycle()
    val monthlyEval by viewModel.monthlyEvaluation.collectAsStateWithLifecycle()
    val annualEval by viewModel.annualEvaluation.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val filteredTransactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val filteredIncomes by viewModel.filteredIncomes.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isMigrating by viewModel.isMigrating.collectAsStateWithLifecycle()

    val localRecordCountFlow = remember(isLocalMode, appContext) {
        if (isLocalMode) flowOf(0) else LocalToCloudMigrator.observeLocalRecordCount(appContext)
    }
    val localRecordCount by localRecordCountFlow.collectAsState(initial = 0)

    val snackbarHostState = remember { SnackbarHostState() }
    var showExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseRecord?>(null) }
    var editingIncome by remember { mutableStateOf<IncomeRecord?>(null) }
    var initialSheetMode by remember { mutableStateOf(EntrySheetMode.EXPENSE) }
    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    var pendingPdfAllYear by remember { mutableStateOf<Boolean?>(null) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && content != null) {
            ExportHelper.writeTextToUri(appContext, uri, content)
                .onSuccess { viewModel.showMessage("Laporan CSV berhasil disimpan.") }
                .onFailure { err -> viewModel.showMessage(err.localizedMessage ?: "Gagal menyimpan CSV.") }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val allYear = pendingPdfAllYear
        pendingPdfAllYear = null
        if (uri != null && allYear != null) {
            val expensesSnapshot = viewModel.getExpensesForExport(allYear)
            val incomesSnapshot = viewModel.getIncomesForExport(allYear)
            val monthlyEvalSnapshot = monthlyEval
            val monthlyPlanSnapshot = monthlyPlans[selectedMonth.key]
            val annualEvalSnapshot = annualEval
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    if (allYear) {
                        PdfReportGenerator.writeAnnualPdfToUri(
                            context = appContext,
                            uri = uri,
                            annual = annualEvalSnapshot,
                            expenses = expensesSnapshot,
                            incomes = incomesSnapshot
                        )
                    } else {
                        PdfReportGenerator.writeMonthlyPdfToUri(
                            context = appContext,
                            uri = uri,
                            eval = monthlyEvalSnapshot,
                            plan = monthlyPlanSnapshot,
                            expenses = expensesSnapshot,
                            incomes = incomesSnapshot
                        )
                    }
                }
                result.onSuccess {
                    val action = snackbarHostState.showSnackbar(
                        message = if (allYear) "PDF Rekap 1 Tahun berhasil disimpan." else "PDF Laporan Bulanan berhasil disimpan.",
                        actionLabel = "Buka",
                        duration = SnackbarDuration.Long
                    )
                    if (action == SnackbarResult.ActionPerformed) {
                        val openIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/pdf")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        try {
                            context.startActivity(openIntent)
                        } catch (_: ActivityNotFoundException) {
                            viewModel.showMessage("Tidak ada aplikasi pembaca PDF di perangkat ini.")
                        }
                    }
                }.onFailure { err ->
                    viewModel.showMessage(err.localizedMessage ?: "Gagal membuat laporan PDF.")
                }
            }
        }
    }

    val startPdfExport: (Boolean) -> Unit = { allYear ->
        pendingPdfAllYear = allYear
        pdfExportLauncher.launch(PdfReportGenerator.suggestedPdfName(selectedMonth, allYear))
    }

    val startCsvExport: (Boolean) -> Unit = { allYear ->
        val expenses = viewModel.getExpensesForExport(allYear)
        val incomes = viewModel.getIncomesForExport(allYear)
        if (expenses.isEmpty() && incomes.isEmpty()) {
            viewModel.showMessage("Belum ada catatan untuk diekspor.")
        } else {
            pendingCsvContent = ExportHelper.buildCsvContent(expenses, incomes)
            csvExportLauncher.launch(ExportHelper.suggestedCsvName(selectedMonth, allYear))
        }
    }

    val startShareSummary: (Boolean) -> Unit = { allYear ->
        if (allYear) {
            ExportHelper.shareText(
                context = context,
                subject = "Rekap 1 Tahun SakuTahun",
                body = ExportHelper.buildAnnualSummaryText(annualEval)
            )
        } else {
            ExportHelper.shareText(
                context = context,
                subject = "Ringkasan SakuTahun ${Formatters.yearMonthLabel(selectedMonth)}",
                body = ExportHelper.buildMonthlySummaryText(monthlyEval)
            )
        }
    }

    LaunchedEffect(recurringList) {
        ReminderHelper.cacheRecurringBills(appContext, recurringList)
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back handler on secondary tabs returns to Dashboard
    BackHandler(enabled = activeTab != AppTab.DASHBOARD) {
        viewModel.selectTab(AppTab.DASHBOARD)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (activeTab == AppTab.DASHBOARD || activeTab == AppTab.TRANSACTIONS || activeTab == AppTab.EVALUATION) {
                    FloatingActionButton(
                        onClick = {
                            editingExpense = null
                            editingIncome = null
                            initialSheetMode = if (activeTab == AppTab.TRANSACTIONS && filter.kind == EntryKindFilter.INCOME) {
                                EntrySheetMode.INCOME
                            } else {
                                EntrySheetMode.EXPENSE
                            }
                            showExpenseSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("add_expense_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_add_expense)
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val selected = activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(targetState = activeTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            AppTab.DASHBOARD -> DashboardScreen(
                                displayName = userName,
                                selectedMonth = selectedMonth,
                                expensesState = expensesState,
                                monthlyEval = monthlyEval,
                                annualEval = annualEval,
                                savingsGoals = savingsGoals,
                                isLocalMode = isLocalMode,
                                localRecordCount = localRecordCount,
                                isMigrating = isMigrating,
                                themeMode = themeMode,
                                onCycleTheme = onCycleTheme,
                                onMigrateLocal = { viewModel.migrateLocalToCloud(appContext) },
                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onAddExpense = {
                                    editingExpense = null
                                    editingIncome = null
                                    initialSheetMode = EntrySheetMode.EXPENSE
                                    showExpenseSheet = true
                                },
                                onEditExpense = { exp ->
                                    editingExpense = exp
                                    editingIncome = null
                                    initialSheetMode = EntrySheetMode.EXPENSE
                                    showExpenseSheet = true
                                },
                                onOpenEvaluation = { viewModel.selectTab(AppTab.EVALUATION) },
                                onOpenHistory = { viewModel.selectTab(AppTab.TRANSACTIONS) },
                                onOpenSavings = { viewModel.selectTab(AppTab.SAVINGS) },
                                onOpenAnnualPlan = { viewModel.selectTab(AppTab.PLAN) }
                            )

                            AppTab.TRANSACTIONS -> TransactionsScreen(
                                periodMonths = periodMonths,
                                selectedMonth = selectedMonth,
                                cycleStartDay = settings.cycleStartDay,
                                filter = filter,
                                transactions = filteredTransactions,
                                incomes = filteredIncomes,
                                onSelectMonth = viewModel::selectMonth,
                                onSetShowAllYear = viewModel::setShowAllYear,
                                onSetEntryKind = viewModel::setEntryKindFilter,
                                onSearchChange = viewModel::updateSearchQuery,
                                onToggleCategory = viewModel::toggleCategoryFilter,
                                onTogglePayment = viewModel::togglePaymentFilter,
                                onResetFilters = viewModel::resetFilters,
                                onEditExpense = { exp ->
                                    editingExpense = exp
                                    editingIncome = null
                                    initialSheetMode = EntrySheetMode.EXPENSE
                                    showExpenseSheet = true
                                },
                                onEditIncome = { inc ->
                                    editingExpense = null
                                    editingIncome = inc
                                    initialSheetMode = EntrySheetMode.INCOME
                                    showExpenseSheet = true
                                },
                                onAddExpense = {
                                    editingExpense = null
                                    editingIncome = null
                                    initialSheetMode = if (filter.kind == EntryKindFilter.INCOME) {
                                        EntrySheetMode.INCOME
                                    } else {
                                        EntrySheetMode.EXPENSE
                                    }
                                    showExpenseSheet = true
                                }
                            )

                            AppTab.SAVINGS -> SavingsScreen(
                                goals = savingsGoals,
                                monthlyNetCashflow = monthlyEval.netCashflow,
                                isSaving = isSaving,
                                onSaveGoal = { id, title, target, current, cat, dateKey, note ->
                                    viewModel.saveSavingsGoal(id, title, target, current, cat, dateKey, note)
                                },
                                onAdjustBalance = { goal, delta ->
                                    viewModel.adjustSavingsBalance(goal, delta)
                                },
                                onDeleteGoal = { id ->
                                    viewModel.deleteSavingsGoal(id)
                                }
                            )

                            AppTab.EVALUATION -> EvaluationScreen(
                                selectedMonth = selectedMonth,
                                monthlyEval = monthlyEval,
                                annualEval = annualEval,
                                currentMonthlyPlan = monthlyPlans[selectedMonth.key],
                                isSaving = isSaving,
                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                onNextMonth = { viewModel.shiftMonth(1) },
                                onSelectMonthFromYear = viewModel::selectMonth,
                                onSaveReflection = { ym, override, note, goal ->
                                    viewModel.saveMonthlyPlan(ym, override, note, goal)
                                },
                                onEditExpense = { exp ->
                                    editingExpense = exp
                                    editingIncome = null
                                    initialSheetMode = EntrySheetMode.EXPENSE
                                    showExpenseSheet = true
                                },
                                onAddExpense = {
                                    editingExpense = null
                                    editingIncome = null
                                    initialSheetMode = EntrySheetMode.EXPENSE
                                    showExpenseSheet = true
                                },
                                onExportPdf = startPdfExport,
                                onExportCsv = startCsvExport,
                                onShareSummary = startShareSummary
                            )

                            AppTab.PLAN -> BudgetSettingsScreen(
                                userEmail = userEmail,
                                userName = userName,
                                isLocalMode = isLocalMode,
                                settings = settings,
                                selectedMonth = selectedMonth,
                                currentMonthlyPlan = monthlyPlans[selectedMonth.key],
                                recurringExpenses = recurringList,
                                isSaving = isSaving,
                                localRecordCount = localRecordCount,
                                isMigrating = isMigrating,
                                themeMode = themeMode,
                                onSetThemeMode = onSetThemeMode,
                                onMigrateLocal = { viewModel.migrateLocalToCloud(appContext) },
                                onExportAnnualPdf = { startPdfExport(true) },
                                onExportAnnualCsv = { startCsvExport(true) },
                                onShareAnnualSummary = { startShareSummary(true) },
                                onShowMessage = viewModel::showMessage,
                                onSaveSettings = { y, m, budget, catMap, cycleDay ->
                                    viewModel.saveSettings(y, m, budget, catMap, cycleDay)
                                },
                                onSaveMonthlyOverride = { ym, override, note, goal ->
                                    viewModel.saveMonthlyPlan(ym, override, note, goal)
                                },
                                onSaveRecurring = { id, title, amt, cat, type, method, due, active ->
                                    viewModel.saveRecurringExpense(id, title, amt, cat, type, method, due, active)
                                },
                                onDeleteRecurring = viewModel::deleteRecurringExpense,
                                onLogRecurring = viewModel::logRecurringForMonth,
                                onSignOut = {
                                    if (isLocalMode) {
                                        onExitLocalMode()
                                    } else {
                                        signOutUser(credentialManager, scope)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showExpenseSheet) {
        AddEditExpenseSheet(
            editingExpense = editingExpense,
            editingIncome = editingIncome,
            initialMode = initialSheetMode,
            defaultMonth = selectedMonth,
            isSaving = isSaving,
            onDismiss = {
                showExpenseSheet = false
                editingExpense = null
                editingIncome = null
            },
            onSave = { id, title, amt, cat, type, method, year, month, day, note ->
                viewModel.saveExpense(
                    expenseId = id,
                    title = title,
                    amount = amt,
                    category = cat,
                    spendingType = type,
                    paymentMethod = method,
                    year = year,
                    month = month,
                    dayOfMonth = day,
                    note = note,
                    onSuccess = {
                        showExpenseSheet = false
                        editingExpense = null
                        editingIncome = null
                    }
                )
            },
            onDelete = { id ->
                viewModel.deleteExpense(
                    expenseId = id,
                    onSuccess = {
                        showExpenseSheet = false
                        editingExpense = null
                        editingIncome = null
                    }
                )
            },
            onSaveIncome = { id, title, amt, cat, method, year, month, day, note ->
                viewModel.saveIncome(
                    incomeId = id,
                    title = title,
                    amount = amt,
                    category = cat,
                    paymentMethod = method,
                    year = year,
                    month = month,
                    dayOfMonth = day,
                    note = note,
                    onSuccess = {
                        showExpenseSheet = false
                        editingExpense = null
                        editingIncome = null
                    }
                )
            },
            onDeleteIncome = { id ->
                viewModel.deleteIncome(
                    incomeId = id,
                    onSuccess = {
                        showExpenseSheet = false
                        editingExpense = null
                        editingIncome = null
                    }
                )
            }
        )
    }
}
