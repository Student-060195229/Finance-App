package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.FinanceFormulaEngine
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceSuiteUI(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    var activeCurrency by remember { mutableStateOf("IDR") }

    // Collect Dashboard live states
    val monthlyIncome by viewModel.monthlyIncome.collectAsStateWithLifecycle()
    val monthlyExpense by viewModel.monthlyExpense.collectAsStateWithLifecycle()
    val totalAssets by viewModel.totalAssets.collectAsStateWithLifecycle()
    val totalLiabilities by viewModel.totalLiabilities.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "FinanceOS Pro",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        )
                    }
                },
                actions = {
                    // Currency Picker Switcher
                    IconButton(onClick = {
                        activeCurrency = when (activeCurrency) {
                            "IDR" -> "USD"
                            "USD" -> "EUR"
                            "EUR" -> "SGD"
                            else -> "IDR"
                        }
                    }) {
                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                            Text(
                                text = activeCurrency,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                ),
                                modifier = Modifier.padding(2.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(imageVector = Icons.Default.Home, contentDescription = "Dashboard") },
                    label = { Text("Dashboard", fontSize = 10.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(imageVector = Icons.Default.Edit, contentDescription = "Calculators") },
                    label = { Text("Kalkulator", fontSize = 10.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(imageVector = Icons.Default.Face, contentDescription = "AI CFO Chat") },
                    label = { Text("AI CFO", fontSize = 10.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(imageVector = Icons.Default.List, contentDescription = "Journal & Pro") },
                    label = { Text("Journal", fontSize = 10.sp) }
                )
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
            },
            label = "tab_fade"
        ) { targetTab ->
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                when (targetTab) {
                    0 -> DashboardScreen(
                        viewModel = viewModel,
                        income = monthlyIncome,
                        expense = monthlyExpense,
                        assets = totalAssets,
                        liabilities = totalLiabilities,
                        currency = activeCurrency
                    )
                    1 -> CalculatorsScreen(viewModel = viewModel, currency = activeCurrency)
                    2 -> AiAdvisorScreen(viewModel = viewModel)
                    3 -> JournalScreen(viewModel = viewModel, currency = activeCurrency)
                }
            }
        }
    }
}

// ======================== TAB 1: CFO DASHBOARD SCREEN ========================
@Composable
fun DashboardScreen(
    viewModel: FinanceViewModel,
    income: Double,
    expense: Double,
    assets: Double,
    liabilities: Double,
    currency: String
) {
    var showEditDialog by remember { mutableStateOf(false) }

    // Live Math values
    val netWorth = assets - liabilities
    val conversionIncome = FinanceFormulaEngine.convertCurrency(income, "IDR", currency)
    val conversionExpense = FinanceFormulaEngine.convertCurrency(expense, "IDR", currency)
    val conversionAssets = FinanceFormulaEngine.convertCurrency(assets, "IDR", currency)
    val conversionLiabilities = FinanceFormulaEngine.convertCurrency(liabilities, "IDR", currency)
    val conversionNetWorth = conversionAssets - conversionLiabilities

    val cashFlow = conversionIncome - conversionExpense
    val savingsRate = if (conversionIncome > 0) ((conversionIncome - conversionExpense) / conversionIncome * 100.0).coerceAtLeast(0.0) else 0.0
    val debtRatio = if (conversionAssets > 0) (conversionLiabilities / conversionAssets * 100.0) else 0.0

    // CFO indicators calculation
    val cfoResult = FinanceFormulaEngine.calculateCFOIntel(
        currentAssets = conversionAssets,
        currentLiabilities = conversionLiabilities,
        inventories = conversionAssets * 0.20, // assumption 20% inventory
        totalDebt = conversionLiabilities,
        totalEquity = conversionNetWorth.coerceAtLeast(1.0),
        totalAssets = conversionAssets,
        ebit = conversionIncome - (conversionExpense * 0.8), // EBIT estimation
        interestExpense = conversionLiabilities * 0.07 / 12.0, // monthly estimation
        dio = 35.0, dso = 40.0, dpo = 30.0,
        operatingCashFlow = cashFlow * 0.9,
        capitalExpenditures = conversionAssets * 0.02,
        marketCap = conversionNetWorth
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Selamat Datang di Terminal Anda",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Statistik BI Keuangan",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)
                    )
                }

                Button(
                    onClick = { showEditDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit metrics", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Atur Kas", fontSize = 12.sp)
                }
            }
        }

        // Row containing Financial Health Score arc
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Indeks Kesehatan Finansial Pro (CFO Score)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    ScoreMeter(
                        score = cfoResult.financialHealthScore,
                        modifier = Modifier
                            .size(180.dp)
                            .padding(8.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Likuiditas: ${cfoResult.liquidityRating} | Resiko Hutang: ${cfoResult.leverageRating}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Live KPI Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    title = "Dana Bersih (Net Worth)",
                    value = FinanceFormulaEngine.formatCurrency(conversionNetWorth, currency),
                    color = MaterialTheme.colorScheme.primary,
                    icon = Icons.Default.Home,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Laju Tabungan (Savings)",
                    value = FinanceFormulaEngine.formatPercentage(savingsRate),
                    color = if (savingsRate >= 30.0) EmeraldGreen else MaterialTheme.colorScheme.tertiary,
                    icon = Icons.Default.Favorite,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiCard(
                    title = "Arus Kas Bulanan",
                    value = FinanceFormulaEngine.formatCurrency(cashFlow, currency),
                    color = if (cashFlow >= 0) EmeraldGreen else CoralRed,
                    icon = Icons.Default.ArrowForward,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "Rasio Hutang (Leverage)",
                    value = FinanceFormulaEngine.formatPercentage(debtRatio),
                    color = if (debtRatio <= 40.0) EmeraldGreen else CoralRed,
                    icon = Icons.Default.Lock,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Core assets vs Liabilities pie chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Neraca Alokasi Asset",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SimplePieChart(
                        data = mapOf(
                            "Aset Likuid" to conversionAssets * 0.8,
                            "Liabilitas" to conversionLiabilities,
                            "Kekayaan Riil" to conversionNetWorth.coerceAtLeast(1.0)
                        ),
                        colors = listOf(EmeraldGreen, CoralRed, IndigoAccent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Diagnostic quick action to AI
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Butuh Opini CFO Senior?",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Kirim data kas Anda langsung ke AI Assistant untuk mendiagnosa potensi kebocoran budget, audit pajak, dan strategi growth.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.triggerQuickDiagnostic(cfoResult) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Face, contentDescription = "AI")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Diagnosa", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog to edit dashboard properties live
    if (showEditDialog) {
        Dialog(onDismissRequest = { showEditDialog = false }) {
            var tempInc by remember { mutableStateOf(income.toString()) }
            var tempExp by remember { mutableStateOf(expense.toString()) }
            var tempAsset by remember { mutableStateOf(assets.toString()) }
            var tempLiab by remember { mutableStateOf(liabilities.toString()) }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Konfigurasi Alur Kas Perusahaan",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Masukkan nilai aktual keuangan Anda selaku UMKM, Freelancer atau individu. Nilai di dashboard dan visualisasi grafik akan langsung menyesuaikan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Divider()

                    OutlinedTextField(
                        value = tempInc,
                        onValueChange = { tempInc = it },
                        label = { Text("Pemasukan Bulanan") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = tempExp,
                        onValueChange = { tempExp = it },
                        label = { Text("Pengeluaran Bulanan") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = tempAsset,
                        onValueChange = { tempAsset = it },
                        label = { Text("Total Aset") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = tempLiab,
                        onValueChange = { tempLiab = it },
                        label = { Text("Total Hutang / Liabilitas") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showEditDialog = false }) {
                            Text("Batal")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = {
                            val inc = tempInc.toDoubleOrNull() ?: income
                            val exp = tempExp.toDoubleOrNull() ?: expense
                            val ast = tempAsset.toDoubleOrNull() ?: assets
                            val lia = tempLiab.toDoubleOrNull() ?: liabilities
                            viewModel.updateDashboardMetrics(inc, exp, ast, lia)
                            showEditDialog = false
                        }) {
                            Text("Terapkan")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = color
                )
            )
        }
    }
}


// ======================== TAB 2: DETAILED CALCULATORS GROUP ========================
@Composable
fun CalculatorsScreen(viewModel: FinanceViewModel, currency: String) {
    var expandedGroupIndex by remember { mutableStateOf(-1) }

    val categories = listOf(
        "Personal Finance & Saving Strategy",
        "Investment Analyzer & Compound Returns",
        "Loans, Mortgages & Debt Paydown Snowball",
        "Business Economics, Profitability & Startup runway",
        "CFO Metrics & Valuation Suite",
        "Indonesian Tax Module (PPN & PPh)",
        "Goals Planner, Education & Wealth Projection"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Perhitungan Komprehensif",
                    style = MaterialTheme.typography.titleSmall.copy(color = MaterialTheme.colorScheme.secondary)
                )
                Text(
                    text = "Direktori Kalkulator Finansial",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)
                )
            }
        }

        items(categories.size) { idx ->
            val isExpanded = expandedGroupIndex == idx
            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = { expandedGroupIndex = if (isExpanded) -1 else idx },
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (idx) {
                                    0 -> Icons.Default.Person
                                    1 -> Icons.Default.ArrowForward
                                    2 -> Icons.Default.Lock
                                    3 -> Icons.Default.Settings
                                    4 -> Icons.Default.Home
                                    5 -> Icons.Default.Home
                                    else -> Icons.Default.Star
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = categories[idx],
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.widthIn(max = 240.dp)
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.Close else Icons.Default.Add,
                            contentDescription = "Expand",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }

                    if (isExpanded) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(14.dp))
                        
                        // Render group calculations inside
                        when (idx) {
                            0 -> PersonalFinanceCalculators(viewModel, currency)
                            1 -> InvestmentCalculators(viewModel, currency)
                            2 -> DebtCalculators(viewModel, currency)
                            3 -> BusinessCalculators(viewModel, currency)
                            4 -> CfoCalculators(viewModel, currency)
                            5 -> TaxCalculators(viewModel, currency)
                            6 -> GoalsAndWealthCalculators(viewModel, currency)
                        }
                    }
                }
            }
        }
    }
}

// Sub-View: Personal Finance Widgets
@Composable
fun PersonalFinanceCalculators(viewModel: FinanceViewModel, currency: String) {
    val keyboardFocus = LocalFocusManager.current
    var personalSubTab by remember { mutableStateOf(0) }

    ScrollableTabRow(
        selectedTabIndex = personalSubTab,
        edgePadding = 0.dp,
        containerColor = Color.Transparent
    ) {
        Tab(selected = personalSubTab == 0, onClick = { personalSubTab = 0 }) { Text("Budgets", modifier = Modifier.padding(12.dp), fontSize = 12.sp) }
        Tab(selected = personalSubTab == 1, onClick = { personalSubTab = 1 }) { Text("Darurat", modifier = Modifier.padding(12.dp), fontSize = 12.sp) }
        Tab(selected = personalSubTab == 2, onClick = { personalSubTab = 2 }) { Text("Retirement", modifier = Modifier.padding(12.dp), fontSize = 12.sp) }
        Tab(selected = personalSubTab == 3, onClick = { personalSubTab = 3 }) { Text("FIRE", modifier = Modifier.padding(12.dp), fontSize = 12.sp) }
    }

    Spacer(modifier = Modifier.height(12.dp))

    when (personalSubTab) {
        0 -> { // Budget planner
            var inc by remember { mutableStateOf("15000000") }
            var fix by remember { mutableStateOf("6000000") }
            var vr by remember { mutableStateOf("4000000") }
            var sav by remember { mutableStateOf("3000000") }
            var inv by remember { mutableStateOf("2000000") }
            var result by remember { mutableStateOf<FinanceFormulaEngine.BudgetResult?>(null) }

            OutlinedTextField(value = inc, onValueChange = { inc = it }, label = { Text("Income") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = fix, onValueChange = { fix = it }, label = { Text("Fixed Expenses Needs") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = vr, onValueChange = { vr = it }, label = { Text("Variable Expenses Wants") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = sav, onValueChange = { sav = it }, label = { Text("Savings") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = inv, onValueChange = { inv = it }, label = { Text("Investments") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateBudget(
                    inc.toDoubleOrNull() ?: 0.0,
                    fix.toDoubleOrNull() ?: 0.0,
                    vr.toDoubleOrNull() ?: 0.0,
                    sav.toDoubleOrNull() ?: 0.0,
                    inv.toDoubleOrNull() ?: 0.0
                )
                result = r
                // Save trace to history database
                viewModel.saveCalculation(
                    "Personal Finance",
                    "Budget Planner",
                    "{\"income\":$inc, \"needs\":$fix, \"wants\":$vr}",
                    "{\"savingsRate\":${String.format("%.2f", r.savingsRate)}}"
                )
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Ambil Keputusan")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("REKOMENDASI ALOKASI:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text("Metrik Tabungan: ${FinanceFormulaEngine.formatPercentage(r.savingsRate)}")
                        Text("Kebutuhan Tetap (Needs): ${FinanceFormulaEngine.formatCurrency(r.needs, currency)}")
                        Text("Gaya Hidup (Wants): ${FinanceFormulaEngine.formatCurrency(r.wants, currency)}")
                        Text(r.recommendation, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
        1 -> { // Emergency Fund
            var monthlyExp by remember { mutableStateOf("8000000") }
            var curSavings by remember { mutableStateOf("15000000") }
            var monthlySavings by remember { mutableStateOf("1500000") }
            val statusOptions = listOf("Single", "Married", "Married with Kids")
            var expandedDropdown by remember { mutableStateOf(false) }
            var selectedStatus by remember { mutableStateOf("Single") }
            var result by remember { mutableStateOf<FinanceFormulaEngine.EmergencyFundResult?>(null) }

            OutlinedTextField(value = monthlyExp, onValueChange = { monthlyExp = it }, label = { Text("Pengeluaran Bulanan") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = curSavings, onValueChange = { curSavings = it }, label = { Text("Simpanan/Dana Tersedia Saat Ini") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = monthlySavings, onValueChange = { monthlySavings = it }, label = { Text("Kemampuan Menabung /bulan") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { expandedDropdown = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Pilih Status Keluarga: $selectedStatus")
                }
                DropdownMenu(expanded = expandedDropdown, onDismissRequest = { expandedDropdown = false }) {
                    statusOptions.forEach { opt ->
                        DropdownMenuItem(text = { Text(opt) }, onClick = {
                            selectedStatus = opt
                            expandedDropdown = false
                        })
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateEmergencyFund(
                    monthlyExp.toDoubleOrNull() ?: 0.0,
                    selectedStatus,
                    curSavings.toDoubleOrNull() ?: 0.0,
                    monthlySavings.toDoubleOrNull() ?: 0.0
                )
                result = r
                viewModel.saveCalculation("Personal Finance", "Emergency Fund", "{\"expense\":$monthlyExp,\"status\":\"$selectedStatus\"}", "{\"idealFund\":${r.idealFund}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Analisis Kesiapan Kritis")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("DANA DARURAT IDEAL: ${FinanceFormulaEngine.formatCurrency(r.idealFund, currency)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text(r.recommendation)
                        if (r.timeToGoalMonths > 0) {
                            Text("Waktu untuk mencapai dana darurat ideal: ${r.timeToGoalMonths} bulan", fontWeight = FontWeight.Bold)
                        } else if (r.timeToGoalMonths == 0) {
                            Text("Dana darurat Anda sudah aman sepenuhnya!", color = EmeraldGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        2 -> { // Retirement Calculator
            var age by remember { mutableStateOf("28") }
            var retAge by remember { mutableStateOf("58") }
            var curAssets by remember { mutableStateOf("30000000") }
            var moContribution by remember { mutableStateOf("2500000") }
            var rate by remember { mutableStateOf("8.5") }
            var result by remember { mutableStateOf<FinanceFormulaEngine.RetirementResult?>(null) }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = age, onValueChange = { age = it }, label = { Text("Usia Saat Ini") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = retAge, onValueChange = { retAge = it }, label = { Text("Usia Pensiun") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = curAssets, onValueChange = { curAssets = it }, label = { Text("Kekayaan Pokok Saat Ini") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = moContribution, onValueChange = { moContribution = it }, label = { Text("Investasi Bulanan") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Ekspektasi Return Investasi % per tahun") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            
            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateRetirement(
                    age.toIntOrNull() ?: 0,
                    retAge.toIntOrNull() ?: 40,
                    curAssets.toDoubleOrNull() ?: 0.0,
                    moContribution.toDoubleOrNull() ?: 0.0,
                    rate.toDoubleOrNull() ?: 0.0
                )
                result = r
                viewModel.saveCalculation("Personal Finance", "Retirement Planner", "{\"curAge\":$age, \"retAge\":$retAge}", "{\"corpusAtRetirement\":${r.corpusAtRetirement}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Proyeksikan Kekayaan Hari Tua")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("TOTAL DANA PENSIUN (TERKUMPUL):", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text(FinanceFormulaEngine.formatCurrency(r.corpusAtRetirement, currency), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black, color = EmeraldGreen))
                        Text("Lama akumulasi: ${r.yearsToRetirement} tahun")
                        Text("Estimasi pengeluaran bulanan (terinflasi): ${FinanceFormulaEngine.formatCurrency(r.expectedMonthlyInflationAdjustedIncome, currency)}")
                        Text("Kemampuan dana menyokong hidup: ${r.yearsActiveRetirementFundWillLast} tahun masa pensiun", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        3 -> { // FIRE
            var exp by remember { mutableStateOf("120000000") } // Annual
            var netWorth by remember { mutableStateOf("450000000") }
            var savings by remember { mutableStateOf("30000000") } // Annual savings
            var returns by remember { mutableStateOf("9.0") }
            var result by remember { mutableStateOf<FinanceFormulaEngine.FIREResult?>(null) }

            OutlinedTextField(value = exp, onValueChange = { exp = it }, label = { Text("Pengeluaran Tahunan Saat Ini") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = netWorth, onValueChange = { netWorth = it }, label = { Text("Kekayaan Bersih Saat Ini") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = savings, onValueChange = { savings = it }, label = { Text("Tabungan/Investasi Tahunan") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = returns, onValueChange = { returns = it }, label = { Text("Ekspektasi Return Portofolio %") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            
            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateFIRE(
                    exp.toDoubleOrNull() ?: 1.0,
                    netWorth.toDoubleOrNull() ?: 0.0,
                    savings.toDoubleOrNull() ?: 0.0,
                    returns.toDoubleOrNull() ?: 0.0
                )
                result = r
                viewModel.saveCalculation("Personal Finance", "FIRE Target", "{\"annualExp\":$exp}", "{\"fireNumber\":${r.fireNumber}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Kalkulasi Titik Kebebasan Finansial")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("TARGET ANGKA FIRE ANDA (4% Rule):", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text(FinanceFormulaEngine.formatCurrency(r.fireNumber, currency), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black))
                        Text("Lean FIRE (Hemat 75%): ${FinanceFormulaEngine.formatCurrency(r.leanFIRENumber, currency)}")
                        Text("Fat FIRE (Makmur 150%): ${FinanceFormulaEngine.formatCurrency(r.fatFIRENumber, currency)}")
                        Divider()
                        if (r.yearsToFIRE >= 0) {
                            Text("Estimasi waktu menuju FIRE: ${r.yearsToFIRE.toInt()} tahun lagi.", color = EmeraldGreen, fontWeight = FontWeight.Bold)
                        } else {
                            Text("Peringatan: Alokasi tabungan tahunan Anda 0. Masukkan nilai tabungan tahunan untuk menghitung timeline kebebasan finansial.", color = CoralRed)
                        }
                    }
                }
            }
        }
    }
}

// Sub-View: Investment Widgets
@Composable
fun InvestmentCalculators(viewModel: FinanceViewModel, currency: String) {
    val keyboardFocus = LocalFocusManager.current
    var subTab by remember { mutableStateOf(0) }

    ScrollableTabRow(selectedTabIndex = subTab, edgePadding = 0.dp, containerColor = Color.Transparent) {
        Tab(selected = subTab == 0, onClick = { subTab = 0 }) { Text("Compound", modifier = Modifier.padding(12.dp), fontSize = 12.sp) }
        Tab(selected = subTab == 1, onClick = { subTab = 1 }) { Text("DCA", modifier = Modifier.padding(12.dp), fontSize = 12.sp) }
        Tab(selected = subTab == 2, onClick = { subTab = 2 }) { Text("Saham/Dividen", modifier = Modifier.padding(12.dp), fontSize = 12.sp) }
    }

    Spacer(modifier = Modifier.height(12.dp))

    when (subTab) {
        0 -> { // Compound Interest Table
            var principal by remember { mutableStateOf("10000000") }
            var moContribution by remember { mutableStateOf("1000000") }
            var rate by remember { mutableStateOf("10") }
            var tenor by remember { mutableStateOf("10") }
            var result by remember { mutableStateOf<FinanceFormulaEngine.CompoundInterestResult?>(null) }

            OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("Modal Utama Pokok") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = moContribution, onValueChange = { moContribution = it }, label = { Text("Investasi Rutin per Bulan") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Return Bunga %/th") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = tenor, onValueChange = { tenor = it }, label = { Text("Tenor (Tahun)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateCompoundInterest(
                    principal.toDoubleOrNull() ?: 0.0,
                    rate.toDoubleOrNull() ?: 0.0,
                    tenor.toIntOrNull() ?: 5,
                    12,
                    moContribution.toDoubleOrNull() ?: 0.0
                )
                result = r
                viewModel.saveCalculation("Investment", "Compound Interest", "{\"principal\":$principal,\"interest\":$rate}", "{\"futureValue\":${r.futureValue}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Hitung Nilai Masa Depan")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PROYEKSI AKHIR:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text(FinanceFormulaEngine.formatCurrency(r.futureValue, currency), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black, color = EmeraldGreen))
                        Text("Total Akumulasi Modal Mandiri: ${FinanceFormulaEngine.formatCurrency(r.totalContribution, currency)}")
                        Text("Total Hasil Bunga (Gain): ${FinanceFormulaEngine.formatCurrency(r.totalGain, currency)}")
                        
                        // Line chart visual
                        Spacer(modifier = Modifier.height(8.dp))
                        SimpleLineChart(
                            points = r.table.map { it.balance },
                            labels = r.table.map { "${it.year}th" },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                        )
                    }
                }
            }
        }
        1 -> { // Dollar Cost Averaging
            var moBuy by remember { mutableStateOf("1000000") }
            var startPrice by remember { mutableStateOf("50000") }
            var vol by remember { mutableStateOf("10") } // monthly volatility %
            var rate by remember { mutableStateOf("12") } // Return rate %
            var tenor by remember { mutableStateOf("5") }
            var result by remember { mutableStateOf<FinanceFormulaEngine.DCAResult?>(null) }

            OutlinedTextField(value = moBuy, onValueChange = { moBuy = it }, label = { Text("Pembelian Bulanan Tetap") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = startPrice, onValueChange = { startPrice = it }, label = { Text("Harga Aset Awal") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = vol, onValueChange = { vol = it }, label = { Text("Fluktuasi Koin %") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("CAGR Target %") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = tenor, onValueChange = { tenor = it }, label = { Text("Jangka Waktu (Tahun)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateDCA(
                    moBuy.toDoubleOrNull() ?: 0.0,
                    startPrice.toDoubleOrNull() ?: 1.0,
                    vol.toDoubleOrNull() ?: 0.0,
                    rate.toDoubleOrNull() ?: 0.0,
                    tenor.toIntOrNull() ?: 1
                )
                result = r
                viewModel.saveCalculation("Investment", "DCA Model", "{\"buy\":$moBuy}", "{\"value\":${r.currentValue}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Jalankan Simulasi DCA")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PORTFOLIO VALUATION:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text(FinanceFormulaEngine.formatCurrency(r.currentValue, currency), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black))
                        Text("Uang Diinvestasikan: ${FinanceFormulaEngine.formatCurrency(r.totalInvested, currency)}")
                        Text("Hasil Unit Terbeli: ${String.format("%.3f", r.currentUnits)} unit")
                        Text("Rata-rata Harga Pokok Anda (Avg Cost): ${FinanceFormulaEngine.formatCurrency(r.averageCost, currency)}")
                        Text("ROI Bersih Portofolio: ${FinanceFormulaEngine.formatPercentage(r.roi)}", color = EmeraldGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        2 -> { // Stocks and Dividends
            var buyPrice by remember { mutableStateOf("12000") }
            var lots by remember { mutableStateOf("100") } // IDR lot = 100 shares
            var dps by remember { mutableStateOf("450") } // Dividend per share
            var resultDividend by remember { mutableStateOf<Double?>(null) }
            var resultYield by remember { mutableStateOf<Double?>(null) }

            OutlinedTextField(value = buyPrice, onValueChange = { buyPrice = it }, label = { Text("Harga Beli Saham (per Lembar)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = lots, onValueChange = { lots = it }, label = { Text("Jumlah Lot Saham (1 lot = 100 lembar)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = dps, onValueChange = { dps = it }, label = { Text("Dividen per Lembar Saham (DPS)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val buyPriceD = buyPrice.toDoubleOrNull() ?: 1.0
                val dpsD = dps.toDoubleOrNull() ?: 0.0
                val totalShares = (lots.toIntOrNull() ?: 0) * 100
                
                val annualDiv = totalShares * dpsD
                val dividendYield = (dpsD / buyPriceD) * 100.0

                resultDividend = annualDiv
                resultYield = dividendYield

                viewModel.saveCalculation("Investment", "Dividend Stock", "{\"shares\":$totalShares}", "{\"yield\":${String.format("%.2f", dividendYield)}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Kalkulasi Distribusi Dividen")
            }

            resultDividend?.let { div ->
                val yld = resultYield ?: 0.0
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("INTELLIGENCE DIVIDEN:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text("Dividen Tahunan Kas: ${FinanceFormulaEngine.formatCurrency(div, currency)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = EmeraldGreen))
                        Text("Rasio Hasil Dividen (Dividend Yield): ${FinanceFormulaEngine.formatPercentage(yld)}")
                    }
                }
            }
        }
    }
}

// Sub-View: Debt Widgets
@Composable
fun DebtCalculators(viewModel: FinanceViewModel, currency: String) {
    val keyboardFocus = LocalFocusManager.current
    var subTab by remember { mutableStateOf(0) }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { subTab = 0 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (subTab == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)) { Text("KPR / Loan") }
        OutlinedButton(onClick = { subTab = 1 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (subTab == 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)) { Text("Snowball") }
    }

    Spacer(modifier = Modifier.height(12.dp))

    when (subTab) {
        0 -> { // Standard Loan / KPR Calc
            var principal by remember { mutableStateOf("300000000") }
            var rate by remember { mutableStateOf("7.5") }
            var tenor by remember { mutableStateOf("15") }
            var result by remember { mutableStateOf<FinanceFormulaEngine.StandardLoanResult?>(null) }

            OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("Pokok Hutang (Plat KPR/KTA)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Suku Bunga Efektif %/th") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = tenor, onValueChange = { tenor = it }, label = { Text("Tenor (Tahun)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateStandardLoan(
                    principal.toDoubleOrNull() ?: 1.0,
                    rate.toDoubleOrNull() ?: 0.0,
                    tenor.toIntOrNull() ?: 1
                )
                result = r
                viewModel.saveCalculation("Loans", "Mortgage Loan KPR", "{\"principal\":$principal,\"rate\":$rate}", "{\"monthlyPayment\":${r.monthlyPayment}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Simulasikan Amortisasi")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("CICILAN BULANAN (KPR/KTA):", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text(FinanceFormulaEngine.formatCurrency(r.monthlyPayment, currency), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black, color = CoralRed))
                        Text("Total Bunga Dibayarkan ke Bank: ${FinanceFormulaEngine.formatCurrency(r.totalInterest, currency)}")
                        Text("Kebijakan Pelunasan Total: ${FinanceFormulaEngine.formatCurrency(r.totalPayout, currency)}")
                    }
                }
            }
        }
        1 -> { // Debt Snowball vs Avalanche
            var debtsCount by remember { mutableStateOf("2") }
            var extraPayment by remember { mutableStateOf("1500000") }
            var isSnowballStyle by remember { mutableStateOf(true) }
            var result by remember { mutableStateOf<FinanceFormulaEngine.DebtPayoffStrategyResult?>(null) }

            OutlinedTextField(value = extraPayment, onValueChange = { extraPayment = it }, label = { Text("Dana Ekstra Bulanan untuk Bayar Hutang") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Metode: ", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                RadioButton(selected = isSnowballStyle, onClick = { isSnowballStyle = true })
                Text("Snowball (Saldo)", fontSize = 12.sp)
                Spacer(modifier = Modifier.width(12.dp))
                RadioButton(selected = !isSnowballStyle, onClick = { isSnowballStyle = false })
                Text("Avalanche (Bunga)", fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                // Let's mock a fixed standard portfolio of 2 user debts for direct computation
                val sampleDebts = listOf(
                    FinanceFormulaEngine.DebtItem("Kartu Kredit A", 12000000.0, 24.0, 500000.0),
                    FinanceFormulaEngine.DebtItem("Cicilan Motor B", 28000000.0, 14.0, 1100000.0)
                )
                
                val r = FinanceFormulaEngine.calculateDebtPayoff(
                    sampleDebts,
                    extraPayment.toDoubleOrNull() ?: 0.0,
                    isSnowballStyle
                )
                result = r
                viewModel.saveCalculation("Loans", "Debt Paydown", "{\"extra\":$extraPayment}", "{\"timelineMonths\":${r.monthsToDebtFree}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Simulasikan Prioritas Pelunasan Bebas Hutang")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PLANNING PENGURANGAN HUTANG:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text(r.strategyExplanation)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Urutan Pelunasan Aman (Mulai pertama):", fontWeight = FontWeight.Bold)
                        r.payoffOrder.forEachIndexed { i, name ->
                            Text("${i + 1}. $name")
                        }
                    }
                }
            }
        }
    }
}

// Sub-View: Business Economics Widgets
@Composable
fun BusinessCalculators(viewModel: FinanceViewModel, currency: String) {
    val keyboardFocus = LocalFocusManager.current
    var subTab by remember { mutableStateOf(0) }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { subTab = 0 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (subTab == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)) { Text("Break Even (BEP)") }
        OutlinedButton(onClick = { subTab = 1 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (subTab == 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)) { Text("Startup Runway") }
    }

    Spacer(modifier = Modifier.height(12.dp))

    when (subTab) {
        0 -> { // Break Even
            var fixedCost by remember { mutableStateOf("15000000") }
            var varCost by remember { mutableStateOf("45000") }
            var sellingPrice by remember { mutableStateOf("95000") }
            var result by remember { mutableStateOf<FinanceFormulaEngine.BreakEvenResult?>(null) }

            OutlinedTextField(value = fixedCost, onValueChange = { fixedCost = it }, label = { Text("Biaya Tetap Bulanan (Fixed Costs)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = varCost, onValueChange = { varCost = it }, label = { Text("Biaya Variabel per Unit") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = sellingPrice, onValueChange = { sellingPrice = it }, label = { Text("Harga Jual per Unit") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateBreakEven(
                    fixedCost.toDoubleOrNull() ?: 0.0,
                    varCost.toDoubleOrNull() ?: 0.0,
                    sellingPrice.toDoubleOrNull() ?: 1.0
                )
                result = r
                viewModel.saveCalculation("Business", "Break Even Point", "{\"fixed\":$fixedCost}", "{\"unitsNeeded\":${r.unitsNeeded}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Hitung Titik Impas (BEP)")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("STRUKTUR OUTCOME BEP:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text("Kebutuhan Hasil Unit Terjual: ${String.format("%,.0f", r.unitsNeeded)} unit", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Pendapatan Minimum BEP: ${FinanceFormulaEngine.formatCurrency(r.revenueNeeded, currency)}")
                        Text("Catatan Strategik: ${r.message}", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
        1 -> { // Startup Runway
            var cash by remember { mutableStateOf("120000000") }
            var rev by remember { mutableStateOf("15000000") }
            var exp by remember { mutableStateOf("35000000") }
            var result by remember { mutableStateOf<FinanceFormulaEngine.StartupRunwayResult?>(null) }

            OutlinedTextField(value = cash, onValueChange = { cash = it }, label = { Text("Ketersediaan Kas (Cash in Hand)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = rev, onValueChange = { rev = it }, label = { Text("Pemasukan Operasional Bulanan") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = exp, onValueChange = { exp = it }, label = { Text("Pengeluaran Operasional Bulanan") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateStartupRunway(
                    cash.toDoubleOrNull() ?: 0.0,
                    rev.toDoubleOrNull() ?: 0.0,
                    exp.toDoubleOrNull() ?: 0.0
                )
                result = r
                viewModel.saveCalculation("Business", "Startup Runway", "{\"cash\":$cash}", "{\"runwayMonths\":${r.runwayMonths}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Analisis Runway Kas")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("RUNWAY OPERASIONAL KAS:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text(
                            text = if (r.runwayMonths.isInfinite()) "Defisit nihil / Profitable" else "${String.format("%.1f", r.runwayMonths)} Bulan",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black, color = if (r.runwayMonths >= 12) EmeraldGreen else CoralRed)
                        )
                        Text("Laju Pembakaran Bersih (Monthly Burn Rate): ${FinanceFormulaEngine.formatCurrency(r.burnRate, currency)}")
                        Text("Rekomendasi CFO: ${r.statusMessage}")
                    }
                }
            }
        }
    }
}

// Sub-View: CFO & Valuations
@Composable
fun CfoCalculators(viewModel: FinanceViewModel, currency: String) {
    val keyboardFocus = LocalFocusManager.current
    var subTab by remember { mutableStateOf(0) }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { subTab = 0 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (subTab == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)) { Text("Rasio Keuangan") }
        OutlinedButton(onClick = { subTab = 1 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (subTab == 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)) { Text("Valuasi Bisnis") }
    }

    Spacer(modifier = Modifier.height(12.dp))

    when (subTab) {
        0 -> { // Financial Ratios
            var curAssets by remember { mutableStateOf("150000000") }
            var curLiab by remember { mutableStateOf("80000000") }
            var inventories by remember { mutableStateOf("25000000") }
            var totalDebt by remember { mutableStateOf("120000000") }
            var totalEquity by remember { mutableStateOf("230000000") }
            var results by remember { mutableStateOf<FinanceFormulaEngine.CFOIntelResult?>(null) }

            OutlinedTextField(value = curAssets, onValueChange = { curAssets = it }, label = { Text("Aset Lancar") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = curLiab, onValueChange = { curLiab = it }, label = { Text("Liabilitas Lancar") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = inventories, onValueChange = { inventories = it }, label = { Text("Persediaan Barang / Inventaris") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = totalDebt, onValueChange = { totalDebt = it }, label = { Text("Total Hutang") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = totalEquity, onValueChange = { totalEquity = it }, label = { Text("Total Ekuitas") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateCFOIntel(
                    currentAssets = curAssets.toDoubleOrNull() ?: 1.0,
                    currentLiabilities = curLiab.toDoubleOrNull() ?: 1.0,
                    inventories = inventories.toDoubleOrNull() ?: 0.0,
                    totalDebt = totalDebt.toDoubleOrNull() ?: 0.0,
                    totalEquity = totalEquity.toDoubleOrNull() ?: 1.0,
                    totalAssets = (curAssets.toDoubleOrNull() ?: 0.0) + 150000000.0, // assumption total assets
                    ebit = 35000000.0, interestExpense = 2000000.0, dio = 30.0, dso = 45.0, dpo = 35.0,
                    operatingCashFlow = 25000000.0, capitalExpenditures = 5000000.0, marketCap = totalEquity.toDoubleOrNull() ?: 1.0
                )
                results = r
                viewModel.saveCalculation("CFO Panel", "Financial Ratios", "{\"curAssets\":$curAssets}", "{\"currentRatio\":${r.currentRatio}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Diagnosis Rasio Keuangan")
            }

            results?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ANALISIS RASIO CFO:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text("Current Ratio (Likuiditas lancar): ${String.format("%.2f", r.currentRatio)} (Saran sehat: 1.5 - 3.0)")
                        Text("Quick Ratio (Rasio sangat likuid): ${String.format("%.2f", r.quickRatio)}")
                        Text("Debt to Equity Ratio (DER): ${FinanceFormulaEngine.formatPercentage(r.debtToEquity * 100.0)}")
                        Text("Kategori Likuiditas: ${r.liquidityRating}")
                    }
                }
            }
        }
        1 -> { // Valuation multiples
            var rev by remember { mutableStateOf("1000000000") }
            var ebitda by remember { mutableStateOf("180000000") }
            var fcf by remember { mutableStateOf("120000000") }
            var growth by remember { mutableStateOf("12") }
            var results by remember { mutableStateOf<FinanceFormulaEngine.BusinessValuationResult?>(null) }

            OutlinedTextField(value = rev, onValueChange = { rev = it }, label = { Text("Pendapatan Tahunan (Annual Revenue)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = ebitda, onValueChange = { ebitda = it }, label = { Text("EBITDA Tahunan") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = fcf, onValueChange = { fcf = it }, label = { Text("Free Cash Flow (FCF) Tahun Pertama") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = growth, onValueChange = { growth = it }, label = { Text("Proyeksi Pertumbuhan Riil %") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateBusinessValuation(
                    annualRevenue = rev.toDoubleOrNull() ?: 1.0,
                    annualEbitda = ebitda.toDoubleOrNull() ?: 1.0,
                    freeCashFlowYear1 = fcf.toDoubleOrNull() ?: 1.0,
                    growthRatePercent = growth.toDoubleOrNull() ?: 1.0,
                    discountRatePercent = 10.0 // WACC 10% assumption
                )
                results = r
                viewModel.saveCalculation("CFO Panel", "Business Valuation", "{\"revenue\":$rev}", "{\"avgValuation\":${r.averageValuation}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Estimasi Penilaian Korporasi")
            }

            results?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ESTIMASI VALUASI BISNIS (INTEG):", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text(FinanceFormulaEngine.formatCurrency(r.averageValuation, currency), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black, color = EmeraldGreen))
                        Text("Metode Revenue Multiple: ${FinanceFormulaEngine.formatCurrency(r.revenueMultipleValuation, currency)}")
                        Text("Metode EBITDA Multiple: ${FinanceFormulaEngine.formatCurrency(r.ebitdaMultipleValuation, currency)}")
                        Text("Metode Aliran Arus Kas (DCF): ${FinanceFormulaEngine.formatCurrency(r.dcfValuation, currency)}")
                    }
                }
            }
        }
    }
}

// Sub-View: Indonesia Taxes (PPN & PPh)
@Composable
fun TaxCalculators(viewModel: FinanceViewModel, currency: String) {
    val keyboardFocus = LocalFocusManager.current
    var subTab by remember { mutableStateOf(0) }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { subTab = 0 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (subTab == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)) { Text("PPN & PPh 21") }
        OutlinedButton(onClick = { subTab = 1 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (subTab == 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)) { Text("UMKM & Badan") }
    }

    Spacer(modifier = Modifier.height(12.dp))

    when (subTab) {
        0 -> { // PPN & PPh 21
            var itemCost by remember { mutableStateOf("1500000") }
            var annualsalary by remember { mutableStateOf("120000000") }
            var ptkpSelection by remember { mutableStateOf("TK/0") }
            var dropdownExp by remember { mutableStateOf(false) }
            val ptkps = listOf("TK/0 (Lajang)", "K/0 (Menikah)", "K/1 (Anak 1)", "K/2 (Anak 2)", "K/3 (Anak 3)")
            var result by remember { mutableStateOf<FinanceFormulaEngine.TaxResult?>(null) }

            OutlinedTextField(value = itemCost, onValueChange = { itemCost = it }, label = { Text("Harga Produk (Kalkulasi PPN 11%)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = annualsalary, onValueChange = { annualsalary = it }, label = { Text("Gaji Tahunan Bruto Karyawan") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { dropdownExp = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Pilih PTKP: $ptkpSelection")
                }
                DropdownMenu(expanded = dropdownExp, onDismissRequest = { dropdownExp = false }) {
                    ptkps.forEach { ptkp ->
                        DropdownMenuItem(text = { Text(ptkp) }, onClick = {
                            ptkpSelection = ptkp.substringBefore(" ")
                            dropdownExp = false
                        })
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateIndonesianTax(
                    itemPrice = itemCost.toDoubleOrNull() ?: 0.0,
                    ppnPercent = 11.0,
                    individualBaseAnnualIncome = annualsalary.toDoubleOrNull() ?: 0.0,
                    ptkpCode = ptkpSelection
                )
                result = r
                viewModel.saveCalculation("Taxes", "PPh 21 & PPN", "{\"salary\":$annualsalary}", "{\"ppn\":${r.ppnAmount}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Kalkulasi Kewajiban Pajak Pribadi")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("HASIL AUDIT PAJAK:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text("PPN 11% Terhutang: ${FinanceFormulaEngine.formatCurrency(r.ppnAmount, currency)}")
                        Text("PPh 21 Tahunan: ${FinanceFormulaEngine.formatCurrency(r.pph21Annual, currency)}")
                        Text("Potongan PPh 21 Bulanan: ${FinanceFormulaEngine.formatCurrency(r.pph21Monthly, currency)} /bulan")
                        Text("Zakat/Tax Planning Tip: ${r.taxPlanningTip}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                    }
                }
            }
        }
        1 -> { // PPh Final UMKM & PPh Badan
            var omzet by remember { mutableStateOf("650000000") } // UMKM
            var corpProfit by remember { mutableStateOf("180000000") } // Corp Profit
            var corpGrossRev by remember { mutableStateOf("3000000000") } // Corp Gross Revenue
            var result by remember { mutableStateOf<FinanceFormulaEngine.TaxResult?>(null) }

            OutlinedTextField(value = omzet, onValueChange = { omzet = it }, label = { Text("Peredaran Bruto (Omzet) Tahunan UMKM") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = corpProfit, onValueChange = { corpProfit = it }, label = { Text("Laba Bersih Badan Usaha") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = corpGrossRev, onValueChange = { corpGrossRev = it }, label = { Text("Pendapatan Bruto (Fasilitas 31E)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.calculateIndonesianTax(
                    itemPrice = 0.0,
                    umkmAnnualTurnover = omzet.toDoubleOrNull() ?: 0.0,
                    corporateNetProfit = corpProfit.toDoubleOrNull() ?: 0.0,
                    corporateGrossRevenue = corpGrossRev.toDoubleOrNull() ?: 0.0
                )
                result = r
                viewModel.saveCalculation("Taxes", "PPh Final & Badan", "{\"omzet\":$omzet}", "{\"pphFinal\":${r.pphFinalUmkm}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Kalkulasi Pajak Badan & UMKM")
            }

            result?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("HASIL AUDIT BADAN & PP 55:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text("PPh Final UMKM PP 55 (0.5%): ${FinanceFormulaEngine.formatCurrency(r.pphFinalUmkm, currency)}")
                        Text("PPh Badan Terhutang (Pasal 31E): ${FinanceFormulaEngine.formatCurrency(r.pphBadan, currency)}", fontWeight = FontWeight.Bold, color = if (r.pphBadan > 20000000.0) CoralRed else WarningAmber)
                        Text("Keterangan UMKM: Individu dibebaskan pajak omzet s.d Rp 500juta setahun. Di atas itu membayar PPh Final 0.5% dari sisa omset.", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

// Sub-View: Goals & Wealth planning
@Composable
fun GoalsAndWealthCalculators(viewModel: FinanceViewModel, currency: String) {
    val keyboardFocus = LocalFocusManager.current
    var subTab by remember { mutableStateOf(0) }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { subTab = 0 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (subTab == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)) { Text("Rencana Goal") }
        OutlinedButton(onClick = { subTab = 1 }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(containerColor = if (subTab == 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent)) { Text("Proyeksi 30 Thn") }
    }

    Spacer(modifier = Modifier.height(12.dp))

    when (subTab) {
        0 -> { // Goal planner
            var targetCost by remember { mutableStateOf("120000000") } // e.g. Hajj/Car
            var years by remember { mutableStateOf("5") }
            var rate by remember { mutableStateOf("8") }
            var resultRequiredSavings by remember { mutableStateOf<Double?>(null) }

            OutlinedTextField(value = targetCost, onValueChange = { targetCost = it }, label = { Text("Biaya Pembelian Target (Rumah/Haji/Mobil)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = years, onValueChange = { years = it }, label = { Text("Jangka (Thn)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(value = rate, onValueChange = { rate = it }, label = { Text("Suku Bunga Portofolio %") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val target = targetCost.toDoubleOrNull() ?: 1.0
                val tYears = years.toIntOrNull() ?: 1
                val r = rate.toDoubleOrNull() ?: 0.0
                val monthlyRate = r / 1200.0
                val totalMonths = tYears * 12

                // Future payment cash sizing: PMT = FV * (r / (((1 + r)^n) - 1))
                val required = if (monthlyRate > 0) {
                    target * (monthlyRate / (java.lang.Math.pow(1 + monthlyRate, totalMonths.toDouble()) - 1))
                } else {
                    target / totalMonths
                }
                resultRequiredSavings = required
                viewModel.saveCalculation("Planning", "Goal Planner", "{\"target\":$targetCost}", "{\"requiredMonthly\":$required}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Kalkulasi Investasi Bulanan")
            }

            resultRequiredSavings?.let { req ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ALOKASI STRATEGI GOAL KALKULATOR:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text("Tabungan/Investasi yang Dibutuhkan per Bulan:", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                        Text(FinanceFormulaEngine.formatCurrency(req, currency), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black, color = EmeraldGreen))
                        Text("Disarankan mengalokasikan pembayaran otomatis (Auto-debet) langsung di awal bulan pada produk reksadana atau emas.")
                    }
                }
            }
        }
        1 -> { // Wealth Projection 30 years
            var pVal by remember { mutableStateOf("15000000") }
            var monthlyContrib by remember { mutableStateOf("2000000") }
            var targetRate by remember { mutableStateOf("10") }
            var resultProj by remember { mutableStateOf<FinanceFormulaEngine.MonteCarloResult?>(null) }

            OutlinedTextField(value = pVal, onValueChange = { pVal = it }, label = { Text("Umat/Modal Awal") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = monthlyContrib, onValueChange = { monthlyContrib = it }, label = { Text("Tabungan Konstan Bulanan") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = targetRate, onValueChange = { targetRate = it }, label = { Text("Ekspektasi Return %/tahun") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))

            Spacer(modifier = Modifier.height(12.dp))

            Button(onClick = {
                keyboardFocus.clearFocus()
                val r = FinanceFormulaEngine.runMonteCarlo(
                    initialWealth = pVal.toDoubleOrNull() ?: 0.0,
                    monthlyContribution = monthlyContrib.toDoubleOrNull() ?: 0.0,
                    targetYears = 30,
                    expectedReturn = targetRate.toDoubleOrNull() ?: 5.0
                )
                resultProj = r
                viewModel.saveCalculation("Planning", "Wealth Projection", "{\"initial\":$pVal}", "{\"average5yr\":${r.averageBalance_5yr}}")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Jalankan Proyeksi Masa Depan (Monte Carlo)")
            }

            resultProj?.let { r ->
                Spacer(modifier = Modifier.height(14.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PROYEKSI AKUMULASI KEKAYAAN:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                        Text("5 Tahun: ${FinanceFormulaEngine.formatCurrency(r.averageBalance_5yr, currency)}")
                        Text("10 Tahun: ${FinanceFormulaEngine.formatCurrency(r.averageBalance_10yr, currency)}")
                        Text("20 Tahun: ${FinanceFormulaEngine.formatCurrency(r.averageBalance_20yr, currency)}")
                        Text("30 Tahun (Mean): ${FinanceFormulaEngine.formatCurrency(r.averageBalance_30yr, currency)}", fontWeight = FontWeight.Bold, color = EmeraldGreen)
                        
                        Divider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("Rasio Kebangkrutan Nihil (Probabilitas Sukses): ${FinanceFormulaEngine.formatPercentage(r.successProbability)}")

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Rentang Hasil Simfoni Monte Carlo (Worst vs Median vs Best Case):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        SimpleBarChart(
                            data = r.chartData,
                            labels = listOf("Worst 10%", "Median 50%", "Best 90%"),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}


// ======================== TAB 3: AI ADVISOR SCREEN ========================
@Composable
fun AiAdvisorScreen(viewModel: FinanceViewModel) {
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val loading by viewModel.aiLoading.collectAsStateWithLifecycle()
    var inputQuery by remember { mutableStateOf("") }
    val keyboardFocus = LocalFocusManager.current

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("CFO AI Intelligence Service", fontWeight = FontWeight.Bold)
                    Text("Powered by gemini-1.5-flash", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        // Messages Box
        Box(modifier = Modifier
            .weight(1f)
            .padding(horizontal = 16.dp)) {
            val scrollState = rememberScrollState()
            
            // Auto scroll to bottom
            LaunchedEffect(messages.size) {
                scrollState.animateScrollTo(scrollState.maxValue)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                messages.forEach { msg ->
                    ChatBubble(message = msg)
                }
                if (loading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(strokeWidth = 3.dp, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }

        // Input Field Builder
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputQuery,
                    onValueChange = { inputQuery = it },
                    placeholder = { Text("Tanyakan ide cost reduction, pajak PPN & risk...", fontSize = 13.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (inputQuery.isNotBlank()) {
                            keyboardFocus.clearFocus()
                            viewModel.askAi(inputQuery)
                            inputQuery = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: FinanceViewModel.ChatMessage) {
    val bubbleColor = if (message.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val contentColor = if (message.isUser) Color.White else MaterialTheme.colorScheme.onSurface
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    val shape = if (message.isUser) {
        RoundedCornerShape(bottomStart = 12.dp, topStart = 12.dp, topEnd = 12.dp)
    } else {
        RoundedCornerShape(bottomEnd = 12.dp, topStart = 12.dp, topEnd = 12.dp)
    }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = alignment) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(bubbleColor, shape)
                .padding(12.dp)
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium.copy(color = contentColor)
            )
        }
    }
}


// ======================== TAB 4: OFFLINE JOURNAL & HISTORY ========================
@Composable
fun JournalScreen(viewModel: FinanceViewModel, currency: String) {
    val histories by viewModel.calculationHistory.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    var showBookmarksOnly by remember { mutableStateOf(false) }

    val activeList = if (showBookmarksOnly) bookmarks else histories

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Riwayat Simulasi Transaksi",
                    style = MaterialTheme.typography.titleSmall.copy(color = MaterialTheme.colorScheme.secondary)
                )
                Text(
                    text = "Log Jurnal Finansial",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black)
                )
            }
        }

        // Toggles Filters & Clears
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = showBookmarksOnly, onCheckedChange = { showBookmarksOnly = it })
                    Text("Tampilkan Berbintang Saja", fontSize = 12.sp)
                }

                if (histories.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearAllHistory() }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Format all", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Log", color = CoralRed, fontSize = 12.sp)
                    }
                }
            }
        }

        if (activeList.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = "Kosong", tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (showBookmarksOnly) "Tidak ada kalkulasi berbintang." else "Jurnal kosong. Jalankan kalkulasi di tab Kalkulator untuk merekam riwayat.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        } else {
            items(activeList) { record ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(record.category, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(2.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = SimpleDateString(record.timestamp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = record.calculatorName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(text = "Output: ${record.outputs.replace("{", "").replace("}", "").replace("\"", "")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                        }
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.toggleBookmark(record.id, !record.isBookmarked) }) {
                                Icon(
                                    imageVector = if (record.isBookmarked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Bookmark",
                                    tint = if (record.isBookmarked) WarningAmber else MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(onClick = { viewModel.deleteHistory(record.id) }) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = CoralRed.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// Reusable Date Formatter
private fun SimpleDateString(timestamp: Long): String {
    val formatter = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
    return formatter.format(java.util.Date(timestamp))
}
