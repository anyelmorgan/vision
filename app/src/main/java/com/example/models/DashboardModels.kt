package com.example.models

import java.math.BigDecimal

data class CategoryStock(
    val category: FrameCategory,
    val stock: Int,
    val isLowStock: Boolean,
)

data class DashboardMetrics(
    val monthlyProfit: BigDecimal = BigDecimal.ZERO,
    val pendingJobsCount: Int = 0,
    val totalPendingDebt: BigDecimal = BigDecimal.ZERO,
    val lowStockCategoriesCount: Int = 0,
    val categoryStocks: List<CategoryStock> = emptyList(),
)

data class DailyCountInput(
    val category: FrameCategory,
    val systemStock: Int,
    val countedStock: Int,
) {
    val difference: Int get() = countedStock - systemStock
}
