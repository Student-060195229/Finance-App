package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalculationHistory
import com.example.data.FinanceDatabase
import com.example.data.FinanceRepository
import com.example.service.GeminiClient
import com.example.utils.FinanceFormulaEngine
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class FinanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FinanceRepository

    init {
        val database = FinanceDatabase.getDatabase(application)
        repository = FinanceRepository(database.historyDao())
    }

    // --- State Streams ---
    val calculationHistory = repository.allHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val bookmarks = repository.bookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // --- Active CFO Dashboard Figures (User editable live parameters) ---
    private val _monthlyIncome = MutableStateFlow(25_000_000.0)
    val monthlyIncome = _monthlyIncome.asStateFlow()

    private val _monthlyExpense = MutableStateFlow(15_000_000.0)
    val monthlyExpense = _monthlyExpense.asStateFlow()

    private val _totalAssets = MutableStateFlow(450_000_000.0)
    val totalAssets = _totalAssets.asStateFlow()

    private val _totalLiabilities = MutableStateFlow(80_000_000.0)
    val totalLiabilities = _totalLiabilities.asStateFlow()

    fun updateDashboardMetrics(income: Double, expense: Double, assets: Double, liabilities: Double) {
        _monthlyIncome.value = income
        _monthlyExpense.value = expense
        _totalAssets.value = assets
        _totalLiabilities.value = liabilities
    }

    // --- AI Assistant State ---
    private val _aiReponse = MutableStateFlow<String?>(null)
    val aiResponse = _aiReponse.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading = _aiLoading.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "Halo! Saya adalah CFO AI Senior & Advisor Keuangan Anda. Hubungkan parameter finansial Anda atau tanyakan rekomendasi investasi, manajemen hutang, dan optimasi pph final pajak.",
                isUser = false
            )
        )
    )
    val chatMessages = _chatMessages.asStateFlow()

    data class ChatMessage(val text: String, val isUser: Boolean, val timestamp: Long = System.currentTimeMillis())

    // --- Operations ---
    fun saveCalculation(category: String, calculatorName: String, inputsJson: String, outputsJson: String) {
        viewModelScope.launch {
            repository.insert(
                CalculationHistory(
                    category = category,
                    calculatorName = calculatorName,
                    inputs = inputsJson,
                    outputs = outputsJson
                )
            )
        }
    }

    fun toggleBookmark(id: Long, isBookmarked: Boolean) {
        viewModelScope.launch {
            repository.toggleBookmark(id, isBookmarked)
        }
    }

    fun deleteHistory(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    // --- AI Query Solver ---
    fun askAi(question: String) {
        if (question.isBlank()) return
        
        // Add user chat item
        _chatMessages.update { it + ChatMessage(text = question, isUser = true) }
        _aiLoading.value = true

        viewModelScope.launch {
            val response = GeminiClient.analyzeFinance(question)
            _chatMessages.update { it + ChatMessage(text = response, isUser = false) }
            _aiReponse.value = response
            _aiLoading.value = false
        }
    }

    fun triggerQuickDiagnostic(cfoResult: FinanceFormulaEngine.CFOIntelResult) {
        _aiLoading.value = true
        val metricSummary = """
            BUAT CFO DIAGNOSTIK PREVENTIF UNTUK PERUSAHAAN SAYA BERDASARKAN PARAMETER BERIKUT:
            - Current Ratio (Likuiditas): ${String.format("%.2f", cfoResult.currentRatio)} (Saran sehat: 1.5 - 3.0)
            - Quick Ratio: ${String.format("%.2f", cfoResult.quickRatio)} 
            - Debt to Equity Ratio (Leverage): ${String.format("%.2f", cfoResult.debtToEquity * 100)}%
            - Interest Coverage Ratio: ${if (cfoResult.interestCoverage == Double.POSITIVE_INFINITY) "Tak Terhingga" else String.format("%.2f", cfoResult.interestCoverage)}
            - Cash Conversion Cycle: ${cfoResult.cashConversionCycle} hari
            - Free Cash Flow (FCF): ${FinanceFormulaEngine.formatCurrency(cfoResult.freeCashFlow)}
            - Financial Health Score: ${cfoResult.financialHealthScore} / 100
            
            Tolong berikan CFO executive diagnosis taktis dalam 3 bagian singkat:
            1. Klasifikasi Risiko (Likuiditas & DER)
            2. Rekomendasi Efisiensi & Akselerasi Siklus Kas (CCC)
            3. Rencana Pertumbuhan Strategis.
        """.trimIndent()

        _chatMessages.update { it + ChatMessage(text = "Menganalisis matriks CFO Dashboard...", isUser = true) }

        viewModelScope.launch {
            val analysis = GeminiClient.analyzeFinance(metricSummary)
            _chatMessages.update { it + ChatMessage(text = analysis, isUser = false) }
            _aiLoading.value = false
        }
    }
}
