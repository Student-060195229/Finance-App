package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculation_history")
data class CalculationHistory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // e.g., "Personal Finance", "Investment", "Loan", "Business", "CFO", "Tax", "Planning"
    val calculatorName: String, // e.g., "Compound Interest", "FIRE", "PPN"
    val inputs: String, // JSON representation of input values
    val outputs: String, // JSON representation of output results
    val timestamp: Long = System.currentTimeMillis(),
    val isBookmarked: Boolean = false
)
