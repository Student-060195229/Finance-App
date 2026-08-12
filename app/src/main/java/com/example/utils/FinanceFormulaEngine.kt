package com.example.utils

import kotlin.math.pow
import kotlin.random.Random

object FinanceFormulaEngine {

    // --- Formatters ---
    fun formatCurrency(amount: Double, currency: String = "IDR"): String {
        return when (currency) {
            "USD" -> String.format("$%,.2f", amount)
            "SGD" -> String.format("S$%,.2f", amount)
            "EUR" -> String.format("€%,.2f", amount)
            else -> { // IDR
                if (amount >= 1_000_000_000_000) {
                    val t = amount / 1_000_000_000_000.0
                    String.format("Rp %,.2f T", t)
                } else if (amount >= 1_000_000_000) {
                    val m = amount / 1_000_000_000.0
                    String.format("Rp %,.2f M", m)
                } else if (amount >= 1_000_000) {
                    val jt = amount / 1_000_000.0
                    String.format("Rp %,.2f Jt", jt)
                } else {
                    String.format("Rp %,.0f", amount)
                }
            }
        }
    }

    fun formatPercentage(value: Double): String {
        return String.format("%.2f%%", value)
    }

    // --- Currency Conversion ---
    private val CONVERSION_RATES = mapOf(
        "USD" to 1.0,
        "IDR" to 15800.0,
        "SGD" to 1.34,
        "EUR" to 0.92
    )

    fun convertCurrency(amount: Double, from: String, to: String): Double {
        val baseAmountInUSD = amount / (CONVERSION_RATES[from] ?: 1.0)
        return baseAmountInUSD * (CONVERSION_RATES[to] ?: 1.0)
    }

    // --- 1. PERSONAL FINANCE ---
    data class BudgetResult(
        val needs: Double,
        val wants: Double,
        val savings: Double,
        val investments: Double,
        val savingsRate: Double,
        val recommendation: String
    )

    fun calculateBudget(income: Double, fixedExp: Double, varExp: Double, savings: Double, investments: Double): BudgetResult {
        val totalExpenses = fixedExp + varExp
        val available = income - totalExpenses
        val savingsRate = ((savings + investments) / if (income > 0) income else 1.0) * 100.0
        
        val recommendation = when {
            savingsRate >= 30.0 -> "Luar biasa! Tingkat tabungan Anda sangat sehat."
            savingsRate >= 15.0 -> "Bagus! Anda berada di jalur aman. Coba optimalkan pengeluaran variabel."
            else -> "Peringatan: Tingkat tabungan Anda di bawah 15%. Kurangi Wants (Biaya Variabel) untuk dialokasikan ke dana darurat atau investasi."
        }

        return BudgetResult(fixedExp, varExp, savings, investments, savingsRate, recommendation)
    }

    data class EmergencyFundResult(
        val idealFund: Double,
        val recommendation: String,
        val timeToGoalMonths: Int
    )

    fun calculateEmergencyFund(monthlyExpense: Double, familyStatus: String, currentSavings: Double, monthlySavings: Double): EmergencyFundResult {
        val monthsRequired = when (familyStatus) {
            "Single" -> 6
            "Married" -> 9
            "Married with Kids" -> 12
            else -> 6
        }
        val ideal = monthlyExpense * monthsRequired
        val remaining = ideal - currentSavings
        val timeToGoal = if (remaining <= 0) 0 else if (monthlySavings > 0) kotlin.math.ceil(remaining / monthlySavings).toInt() else -1

        val rec = "Status Anda: $familyStatus. Disarankan memiliki cadangan $monthsRequired bulan pengeluaran (${formatCurrency(ideal)}). " +
                if (remaining <= 0) "Dana darurat Anda sudah terpenuhi!" else "Anda masih butuh Rp ${formatCurrency(remaining)} lagi."

        return EmergencyFundResult(ideal, rec, timeToGoal)
    }

    data class RetirementResult(
        val projection: List<YearlyProjection>,
        val corpusAtRetirement: Double,
        val yearsToRetirement: Int,
        val expectedMonthlyInflationAdjustedIncome: Double,
        val yearsActiveRetirementFundWillLast: Int
    )

    data class YearlyProjection(
        val year: Int,
        val age: Int,
        val totalContribution: Double,
        val totalInterest: Double,
        val balance: Double
    )

    fun calculateRetirement(
        currentAge: Int,
        retirementAge: Int,
        currentWealth: Double,
        monthlyInvestment: Double,
        expectedReturnRate: Double,
        inflationRate: Double = 5.0,
        postRetirementMonthlyExp: Double = 10_000_000.0
    ): RetirementResult {
        val yearsToRetirement = (retirementAge - currentAge).coerceAtLeast(0)
        val rate = expectedReturnRate / 100.0
        var currentCorpus = currentWealth
        val projection = mutableListOf<YearlyProjection>()
        var accumulatedContribution = currentWealth
        var accumulatedInterest = 0.0

        for (yr in 1..yearsToRetirement) {
            val annualContribution = monthlyInvestment * 12
            val interestOnPrincipalExclContribution = currentCorpus * rate
            val interestOnContribution = annualContribution * (rate / 2.0) // Average flow interest
            val totalAnnualInterest = interestOnPrincipalExclContribution + interestOnContribution
            
            accumulatedContribution += annualContribution
            accumulatedInterest += totalAnnualInterest
            currentCorpus += annualContribution + totalAnnualInterest

            projection.add(
                YearlyProjection(
                    year = yr,
                    age = currentAge + yr,
                    totalContribution = accumulatedContribution,
                    totalInterest = accumulatedInterest,
                    balance = currentCorpus
                )
            )
        }

        // Post retirement survival (adjusted for inflation)
        val inflatedExpense = postRetirementMonthlyExp * (1 + (inflationRate / 100.0)).pow(yearsToRetirement)
        val postRetirementReturnMultiplier = 0.06 // Conservative 6% post-retirement
        var retirementFundRemaining = currentCorpus
        var yearsFundWillLast = 0
        var tempExpense = inflatedExpense * 12 // Annualized

        while (retirementFundRemaining > 0 && yearsFundWillLast < 40) {
            retirementFundRemaining = (retirementFundRemaining - tempExpense) * (1 + postRetirementReturnMultiplier)
            tempExpense *= (1 + (inflationRate / 100.0))
            if (retirementFundRemaining >= 0) {
                yearsFundWillLast++
            }
        }

        return RetirementResult(
            projection = projection,
            corpusAtRetirement = currentCorpus,
            yearsToRetirement = yearsToRetirement,
            expectedMonthlyInflationAdjustedIncome = inflatedExpense,
            yearsActiveRetirementFundWillLast = yearsFundWillLast
        )
    }

    data class FIREResult(
        val fireNumber: Double,
        val leanFIRENumber: Double,
        val fatFIRENumber: Double,
        val yearsToFIRE: Double
    )

    fun calculateFIRE(annualExpense: Double, currentNetWorth: Double, annualSavings: Double, expectedReturn: Double): FIREResult {
        val safeWithdrawalRate = 0.04 // 4% Rule
        val fireNumber = annualExpense / safeWithdrawalRate
        val leanFIRENumber = (annualExpense * 0.75) / safeWithdrawalRate
        val fatFIRENumber = (annualExpense * 1.5) / safeWithdrawalRate

        // Solve for compounding: FV = PV*(1+r)^t + PMT * (((1+r)^t - 1) / r)
        // For simplicity when saving is zero, linear.
        var years = 0.0
        if (currentNetWorth >= fireNumber) {
            years = 0.0
        } else if (annualSavings > 0) {
            val r = expectedReturn / 100.0
            // Numeric search for quick timeline
            var current = currentNetWorth
            var yr = 0
            while (current < fireNumber && yr < 60) {
                current = current * (1 + r) + annualSavings
                yr++
            }
            years = yr.toDouble()
        } else {
            years = -1.0 // Unattainable without savings
        }

        return FIREResult(fireNumber, leanFIRENumber, fatFIRENumber, years)
    }


    // --- 2. INVESTMENT MODULE ---
    data class CompoundInterestResult(
        val futureValue: Double,
        val totalContribution: Double,
        val totalGain: Double,
        val table: List<YearlyProjection>
    )

    fun calculateCompoundInterest(
        principal: Double,
        annualReturnRate: Double,
        tenorYears: Int,
        compoundFreq: Int = 12, // 12 for monthly, 1 for annually
        monthlyContribution: Double = 0.0
    ): CompoundInterestResult {
        val r = annualReturnRate / 100.0
        val t = tenorYears.toDouble()
        val n = compoundFreq.toDouble()
        
        var current = principal
        val table = mutableListOf<YearlyProjection>()
        var accumulatedContribution = principal
        var accumulatedInterest = 0.0

        for (yr in 1..tenorYears) {
            val annualContribution = monthlyContribution * 12
            // Formula including periodic payments
            val factor = (1 + r / n).pow(n)
            val compoundedPrincipal = current * factor
            // Simplification of compounded annuity for compoundFreq
            val compoundedAnnuity = if (r > 0) {
                annualContribution * (((1 + r / n).pow(n) - 1) / (r / n)) / n
            } else {
                annualContribution
            }
            
            val initialBalance = current
            current = compoundedPrincipal + compoundedAnnuity
            val totalAnnualGain = current - initialBalance - annualContribution
            
            accumulatedContribution += annualContribution
            accumulatedInterest += totalAnnualGain

            table.add(YearlyProjection(yr, yr, accumulatedContribution, accumulatedInterest, current))
        }

        return CompoundInterestResult(current, accumulatedContribution, accumulatedInterest, table)
    }

    data class DCAResult(
        val totalInvested: Double,
        val averageCost: Double,
        val currentUnits: Double,
        val currentValue: Double,
        val roi: Double
    )

    fun calculateDCA(monthlyContribution: Double, assetStartPrice: Double, monthlyVol: Double, expectedAnnualReturn: Double, tenorYears: Int): DCAResult {
        val months = tenorYears * 12
        var currentPrice = assetStartPrice
        var totalAmountInvested = 0.0
        var totalUnitsOwned = 0.0
        val monthlyRate = expectedAnnualReturn / 1200.0
        
        for (m in 1..months) {
            // Price fluctuation model: standard appreciation with random daily walk
            val trend = PriceAppreciationTrend(expectedAnnualReturn)
            currentPrice = currentPrice * (1 + monthlyRate) * (1 + (Random.nextDouble(-monthlyVol, monthlyVol) / 100.0))
            val unitsPurchased = monthlyContribution / currentPrice
            totalUnitsOwned += unitsPurchased
            totalAmountInvested += monthlyContribution
        }

        val currentValue = totalUnitsOwned * currentPrice
        val avgCost = if (totalUnitsOwned > 0) totalAmountInvested / totalUnitsOwned else 0.0
        val roi = ((currentValue - totalAmountInvested) / if (totalAmountInvested > 0) totalAmountInvested else 1.0) * 100.0

        return DCAResult(totalAmountInvested, avgCost, totalUnitsOwned, currentValue, roi)
    }

    private fun PriceAppreciationTrend(expectedReturn: Double): Double {
        return expectedReturn / 1200.0
    }

    data class MutualFundResult(
        val cagr: Double,
        val totalReturn: Double,
        val futureValue: Double
    )

    fun calculateMutualFund(principal: Double, finalValue: Double, tenorYears: Int): MutualFundResult {
        val cagr = if (principal > 0 && tenorYears > 0) {
            ((finalValue / principal).pow(1.0 / tenorYears) - 1.0) * 100.0
        } else 0.0
        val totalReturn = ((finalValue - principal) / if (principal > 0) principal else 1.0) * 100.0
        return MutualFundResult(cagr, totalReturn, finalValue)
    }


    // --- 3. LOAN MODULES ---
    data class AmortizationItem(
        val period: Int,
        val payment: Double,
        val principalPaid: Double,
        val interestPaid: Double,
        val remainingBalance: Double
    )

    data class StandardLoanResult(
        val monthlyPayment: Double,
        val totalInterest: Double,
        val totalPayout: Double,
        val schedule: List<AmortizationItem>
    )

    fun calculateStandardLoan(principal: Double, annualRatePercent: Double, tenorYears: Int): StandardLoanResult {
        val rate = annualRatePercent / 1200.0
        val months = tenorYears * 12
        var schedule = mutableListOf<AmortizationItem>()
        
        if (rate == 0.0) {
            val payment = principal / months
            for (i in 1..months) {
                schedule.add(AmortizationItem(i, payment, payment, 0.0, principal - (payment * i)))
            }
            return StandardLoanResult(payment, 0.0, principal, schedule)
        }

        val monthlyPayment = (principal * rate) / (1 - (1 + rate).pow(-months.toDouble()))
        var remaining = principal
        var totalInterestPaid = 0.0

        for (i in 1..months) {
            val interestPart = remaining * rate
            val principalPart = monthlyPayment - interestPart
            remaining = (remaining - principalPart).coerceAtLeast(0.0)
            totalInterestPaid += interestPart

            if (i <= 60 || i == months) { // limit detailed schedule size to save memory / speed
                schedule.add(AmortizationItem(i, monthlyPayment, principalPart, interestPart, remaining))
            }
        }

        return StandardLoanResult(monthlyPayment, totalInterestPaid, principal + totalInterestPaid, schedule)
    }

    data class DebtItem(
        val name: String,
        var balance: Double,
        val interestRate: Double,
        val minimumPayment: Double
    )

    data class DebtPayoffStrategyResult(
        val totalInterestPaid: Double,
        val monthsToDebtFree: Int,
        val payoffOrder: List<String>,
        val strategyExplanation: String
    )

    fun calculateDebtPayoff(debts: List<DebtItem>, extraMonthlyPayment: Double, useSnowball: Boolean): DebtPayoffStrategyResult {
        if (debts.isEmpty()) return DebtPayoffStrategyResult(0.0, 0, emptyList(), "Tidak ada hutang yang didaftarkan.")
        
        // Snowball: Smallest balance first
        // Avalanche: Highest interest rate first
        val sortedDebts = if (useSnowball) {
            debts.sortedBy { it.balance }
        } else {
            debts.sortedByDescending { it.interestRate }
        }

        val payoffOrder = sortedDebts.map { it.name }
        var currentDebtsMutable = sortedDebts.map { it.copy() }.toMutableList()
        var totalInterestPaid = 0.0
        var months = 0
        
        // Simple payoff loop
        while (currentDebtsMutable.any { it.balance > 0 } && months < 360) {
            months++
            var snowballRoll = extraMonthlyPayment
            
            // first make sure minimum payments are satisfied
            for (debt in currentDebtsMutable) {
                if (debt.balance <= 0) continue
                val interest = debt.balance * (debt.interestRate / 1200.0)
                totalInterestPaid += interest
                val balanceBeforePayment = debt.balance + interest
                val activePayment = debt.minimumPayment.coerceAtMost(balanceBeforePayment)
                debt.balance = (balanceBeforePayment - activePayment).coerceAtLeast(0.0)
            }

            // then apply the premium snowball rollover payment to target debt
            for (debt in currentDebtsMutable) {
                if (debt.balance <= 0) continue
                val balance = debt.balance
                val payoffApplied = snowballRoll.coerceAtMost(balance)
                debt.balance -= payoffApplied
                snowballRoll -= payoffApplied
                if (snowballRoll <= 0) break
            }
        }

        val strategyName = if (useSnowball) "Debt Snowball (Saldo Terkecil Dahulu)" else "Debt Avalanche (Bunga Tertinggi Dahulu)"
        val explanation = "Menggunakan strategi $strategyName. Dengan tambahan cicilan Rp ${formatCurrency(extraMonthlyPayment)} /bulan, " +
                "Anda akan bebas dari semua hutang dalam $months bulan. Total bunga yang dibayarkan ke bank adalah Rp ${formatCurrency(totalInterestPaid)}."

        return DebtPayoffStrategyResult(totalInterestPaid, months, payoffOrder, explanation)
    }


    // --- 4. BUSINESS & STARTUP MODULES ---
    data class BreakEvenResult(
        val unitsNeeded: Double,
        val revenueNeeded: Double,
        val message: String
    )

    fun calculateBreakEven(fixedCosts: Double, variableCostPerUnit: Double, sellingPricePerUnit: Double): BreakEvenResult {
        val marginPerUnit = sellingPricePerUnit - variableCostPerUnit
        if (marginPerUnit <= 0) {
            return BreakEvenResult(0.0, 0.0, "Peringatan: Harga jual unit lebih kecil atau sama dengan biaya variabel. Anda tidak akan pernah impas!")
        }
        val units = fixedCosts / marginPerUnit
        val revenue = units * sellingPricePerUnit
        return BreakEvenResult(units, revenue, "Berhasil dihitung. Anda butuh menjual %,.0f unit produk untuk mencapai BEP.".format(units))
    }

    data class StartupRunwayResult(
        val runwayMonths: Double,
        val burnRate: Double,
        val statusMessage: String
    )

    fun calculateStartupRunway(currentCash: Double, monthlyRevenue: Double, monthlyExpense: Double): StartupRunwayResult {
        val burnRate = (monthlyExpense - monthlyRevenue).coerceAtLeast(0.0)
        if (burnRate == 0.0) {
            return StartupRunwayResult(Double.POSITIVE_INFINITY, 0.0, "Startup Anda menguntungkan (Profitable/Default)! Runway tidak terbatas.")
        }
        val runway = currentCash / burnRate
        val status = when {
            runway >= 18.0 -> "Sangat Aman (Runway > 18 bulan). Fokus ke ekspansi strategis."
            runway >= 6.0 -> "Cukup Aman (6-18 bulan). Rencanakan pendanaan putaran berikutnya atau tingkatkan revenue."
            else -> "Bahaya! Runway kurang dari 6 bulan (${String.format("%.1f", runway)} bulan). Kurangi burn rate segera!"
        }
        return StartupRunwayResult(runway, burnRate, status)
    }


    // --- 5. CFO INTEL & FINANCIAL HEALTH SCORE ---
    data class CFOIntelResult(
        val currentRatio: Double,
        val quickRatio: Double,
        val debtToEquity: Double,
        val debtRatio: Double,
        val interestCoverage: Double,
        val cashConversionCycle: Double,
        val freeCashFlow: Double,
        val enterpriseValue: Double,
        val financialHealthScore: Int,
        val liquidityRating: String,
        val profitabilityRating: String,
        val leverageRating: String
    )

    fun calculateCFOIntel(
        currentAssets: Double,
        currentLiabilities: Double,
        inventories: Double,
        totalDebt: Double,
        totalEquity: Double,
        totalAssets: Double,
        ebit: Double,
        interestExpense: Double,
        dio: Double, // Days Inventory Outstanding
        dso: Double, // Days Sales Outstanding
        dpo: Double, // Days Payable Outstanding
        operatingCashFlow: Double,
        capitalExpenditures: Double,
        marketCap: Double // Equity Value
    ): CFOIntelResult {
        val currentRatio = if (currentLiabilities > 0) currentAssets / currentLiabilities else 0.0
        val quickRatio = if (currentLiabilities > 0) (currentAssets - inventories) / currentLiabilities else 0.0
        val der = if (totalEquity > 0) totalDebt / totalEquity else 0.0
        val debtRatio = if (totalAssets > 0) totalDebt / totalAssets else 0.0
        val coverage = if (interestExpense > 0) ebit / interestExpense else Double.POSITIVE_INFINITY
        val ccc = dio + dso - dpo
        val fcf = operatingCashFlow - capitalExpenditures
        
        // EV = Market Cap + Total Debt - Cash (assuming cash is represented by active liquid assets in simplified terms)
        val estimatedCash = (currentAssets - inventories).coerceAtLeast(0.0)
        val enterpriseValue = marketCap + totalDebt - estimatedCash

        // Calculate custom 0-100 financial health score
        // Liquidity points: Current Ratio between 1.5 and 3.0 is optimal (25 pts)
        val liquidityPoints = when {
            currentRatio >= 2.0 -> 25
            currentRatio >= 1.5 -> 20
            currentRatio >= 1.0 -> 12
            else -> 5
        }

        // Leverage points: DER < 1.0 is optimal (25 pts)
        val leveragePoints = when {
            der <= 0.5 -> 25
            der <= 1.0 -> 20
            der <= 2.0 -> 12
            else -> 3
        }

        // Coverage points: EBIT / Interest > 3.0 is optimal (25 pts)
        val coveragePoints = when {
            coverage >= 5.0 -> 25
            coverage >= 3.0 -> 20
            coverage >= 1.5 -> 10
            else -> 0
        }

        // OCF / FCF check: FCF > 0 yields 25 pts
        val cashFlowPoints = if (fcf > 0) 25 else 5

        val score = (liquidityPoints + leveragePoints + coveragePoints + cashFlowPoints).coerceIn(0, 100)

        return CFOIntelResult(
            currentRatio = currentRatio,
            quickRatio = quickRatio,
            debtToEquity = der,
            debtRatio = debtRatio,
            interestCoverage = coverage,
            cashConversionCycle = ccc,
            freeCashFlow = fcf,
            enterpriseValue = enterpriseValue,
            financialHealthScore = score,
            liquidityRating = if (currentRatio >= 1.5) "SEHAT / KUAT" else "LEMAH",
            profitabilityRating = if (fcf > 0) "TREAT / POSITIF" else "DEFISIT / NEGATIF",
            leverageRating = if (der <= 1.0) "KLASIFIKASI AMAN" else "TINGKAT RESIKO TINGGI (OVERLEVERAGED)"
        )
    }

    data class BusinessValuationResult(
        val revenueMultipleValuation: Double,
        val ebitdaMultipleValuation: Double,
        val dcfValuation: Double,
        val averageValuation: Double
    )

    fun calculateBusinessValuation(
        annualRevenue: Double,
        annualEbitda: Double,
        revenueMultiple: Double = 3.0,
        ebitdaMultiple: Double = 8.0,
        freeCashFlowYear1: Double,
        growthRatePercent: Double,
        discountRatePercent: Double, // WACC
        terminalGrowthRatePercent: Double = 2.0
    ): BusinessValuationResult {
        val revVal = annualRevenue * revenueMultiple
        val ebitdaVal = annualEbitda * ebitdaMultiple

        // DCF (5 year projection model)
        val wacc = discountRatePercent / 100.0
        val g = growthRatePercent / 100.0
        val dg = terminalGrowthRatePercent / 100.0
        
        var discountedPV = 0.0
        var currentFCF = freeCashFlowYear1

        for (yr in 1..5) {
            discountedPV += currentFCF / (1 + wacc).pow(yr)
            currentFCF *= (1 + g)
        }

        // Terminal value calculation
        val terminalValue = (currentFCF * (1 + dg)) / (wacc - dg).coerceAtLeast(0.01)
        val terminalValuePV = terminalValue / (1 + wacc).pow(5)
        val dcfVal = discountedPV + terminalValuePV

        val avgVal = (revVal + ebitdaVal + dcfVal) / 3.0

        return BusinessValuationResult(revVal, ebitdaVal, dcfVal, avgVal)
    }


    // --- 6. INDONESIA TAX MODULE ---
    data class TaxResult(
        val ppnAmount: Double,
        val pph21Annual: Double,
        val pph21Monthly: Double,
        val pphFinalUmkm: Double,
        val pphBadan: Double,
        val taxPlanningTip: String
    )

    fun calculateIndonesianTax(
        itemPrice: Double,
        ppnPercent: Double = 11.0,
        individualBaseAnnualIncome: Double = 0.0,
        ptkpCode: String = "TK/0", // TK/0 to K/3
        umkmAnnualTurnover: Double = 0.0,
        corporateNetProfit: Double = 0.0,
        corporateGrossRevenue: Double = 0.0
    ): TaxResult {
        // 1. PPN
        val ppn = itemPrice * (ppnPercent / 100.0)

        // 2. PPh 21 (Customized based on PTKP & Indonesian progressive brackets)
        val ptkp = when (ptkpCode) {
            "TK/0" -> 54_000_000.0
            "K/0" -> 58_500_000.0
            "K/1" -> 63_000_000.0
            "K/2" -> 67_500_000.0
            "K/3" -> 72_000_000.0
            else -> 54_000_000.0
        }

        val pkp = (individualBaseAnnualIncome - ptkp).coerceAtLeast(0.0)
        var pph21 = 0.0
        var tempPkp = pkp

        // Indonesia progressive brackets:
        // 0-60 Jt: 5%
        // 60-250 Jt: 15%
        // 250-500 Jt: 25%
        // 500-5M: 30%
        // > 5M: 35%
        if (tempPkp > 0) {
            val slice1 = tempPkp.coerceAtMost(60_000_000.0)
            pph21 += slice1 * 0.05
            tempPkp -= slice1
        }
        if (tempPkp > 0) {
            val slice2 = tempPkp.coerceAtMost(190_000_000.0) // 250 - 60
            pph21 += slice2 * 0.15
            tempPkp -= slice2
        }
        if (tempPkp > 0) {
            val slice3 = tempPkp.coerceAtMost(250_000_000.0) // 500 - 250
            pph21 += slice3 * 0.25
            tempPkp -= slice3
        }
        if (tempPkp > 0) {
            val slice4 = tempPkp.coerceAtMost(4_500_000_000.0) // 5000 - 500
            pph21 += slice4 * 0.30
            tempPkp -= slice4
        }
        if (tempPkp > 0) {
            pph21 += tempPkp * 0.35
        }

        // 3. PPh Final UMKM PP 55/2022
        // Individu: free up to 500 Jt omzet per year. Corporate UMKM pays 0.5% from gross 1st rupiah.
        // Assuming individual UMKM context for general safety:
        val taxableUmkmOmzet = (umkmAnnualTurnover - 500_000_000.0).coerceAtLeast(0.0)
        val pphFinalUmkm = taxableUmkmOmzet * 0.005

        // 4. PPh Badan (Corporate Tax - Article 31E discount)
        // Net profit corporate tax: general 22%.
        // If gross rev < 4.8 Billion, 50% discount on PPh (meaning 11% tax rate).
        val pphBadan = if (corporateGrossRevenue <= 4_800_000_000.0) {
            corporateNetProfit * 0.11
        } else if (corporateGrossRevenue <= 50_000_000_000.0) {
            // Pro-rated calculation: discount applies proportional to (4.8B / Total Rev)
            val proportionWithDiscount = 4_800_000_000.0 / corporateGrossRevenue
            val portionWithDiscount = proportionWithDiscount * corporateNetProfit
            val portionStandard = corporateNetProfit - portionWithDiscount
            (portionWithDiscount * 0.11) + (portionStandard * 0.22)
        } else {
            corporateNetProfit * 0.22
        }

        val tips = when {
            individualBaseAnnualIncome > 100_000_000.0 ->
                "Gunakan instrumen asuransi kesehatan, BPJS, atau zakat yang dibayarkan lewat lembaga resmi untuk mengurangi PKP SPT Pajak Pribadi."
            umkmAnnualTurnover > 4_800_000_000.0 ->
                "Omzet Anda di atas 4.8M. Anda wajib dikukuhkan sebagai PKP (Pengusaha Kena Pajak) dan memungut PPN 11%. Serta beralih ke pembukuan standar perpajakan badan."
            else -> "Simpan rapi semua pencatatan invoices dan pembukuan sederhana secara berkala untuk mempermudah pelaporan SPT Pajak."
        }

        return TaxResult(ppn, pph21, pph21 / 12.0, pphFinalUmkm, pphBadan, tips)
    }


    // --- 7. SCENARIOS AND MONTE CARLO ---
    data class MonteCarloResult(
        val successProbability: Double,
        val averageBalance_5yr: Double,
        val averageBalance_10yr: Double,
        val averageBalance_20yr: Double,
        val averageBalance_30yr: Double,
        val chartData: List<Double>
    )

    fun runMonteCarlo(
        initialWealth: Double,
        monthlyContribution: Double,
        targetYears: Int = 30,
        expectedReturn: Double,
        stdDeviation: Double = 12.0 // standard market vol
    ): MonteCarloResult {
        val simulations = 100
        var successCount = 0
        val resultsAtEnd = mutableListOf<Double>()
        
        val annualMean = expectedReturn / 100.0
        val annualVol = stdDeviation / 100.0

        for (sim in 1..simulations) {
            var current = initialWealth
            for (yr in 1..targetYears) {
                // Generate Gaussian random return
                val randomGaussian = java.lang.Math.sqrt(-2.0 * java.lang.Math.log(Random.nextDouble().coerceAtLeast(0.0001))) *
                        java.lang.Math.cos(2.0 * java.lang.Math.PI * Random.nextDouble())
                val annualReturn = annualMean + (randomGaussian * annualVol)
                
                // Add contributions compounded
                val annualContrib = monthlyContribution * 12
                current = current * (1 + annualReturn) + annualContrib
            }
            resultsAtEnd.add(current)
            if (current >= initialWealth) {
                successCount++
            }
        }

        resultsAtEnd.sort()
        val successRatio = (successCount.toDouble() / simulations) * 100.0
        val mean30 = resultsAtEnd.average()

        // Interpolated time intervals averages
        val mean5 = initialWealth * java.lang.Math.pow(1 + annualMean, 5.0) + (monthlyContribution * 12) * (java.lang.Math.pow(1 + annualMean, 5.0) - 1) / annualMean.coerceAtLeast(0.01)
        val mean10 = initialWealth * java.lang.Math.pow(1 + annualMean, 10.0) + (monthlyContribution * 12) * (java.lang.Math.pow(1 + annualMean, 10.0) - 1) / annualMean.coerceAtLeast(0.01)
        val mean20 = initialWealth * java.lang.Math.pow(1 + annualMean, 20.0) + (monthlyContribution * 12) * (java.lang.Math.pow(1 + annualMean, 20.0) - 1) / annualMean.coerceAtLeast(0.01)

        // Generate percentile charts representation [Worst 10%, Median 50%, Best 90%]
        val worstCasePercentile = resultsAtEnd[(simulations * 0.1).toInt()]
        val medianCasePercentile = resultsAtEnd[(simulations * 0.5).toInt()]
        val bestCasePercentile = resultsAtEnd[(simulations * 0.9).toInt()]

        return MonteCarloResult(
            successProbability = successRatio,
            averageBalance_5yr = mean5,
            averageBalance_10yr = mean10,
            averageBalance_20yr = mean20,
            averageBalance_30yr = mean30,
            chartData = listOf(worstCasePercentile, medianCasePercentile, bestCasePercentile)
        )
    }
}
