package com.example.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object MoneyUtils {
    private val displaySymbols = DecimalFormatSymbols(Locale.US).apply {
        decimalSeparator = '.'
        groupingSeparator = ','
    }

    private val currencyFormat = DecimalFormat("#,##0.00", displaySymbols)

    fun scaleMoney(value: BigDecimal): BigDecimal =
        value.setScale(2, RoundingMode.HALF_UP)

    fun parseMoneyOrNull(raw: String): BigDecimal? {
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isEmpty()) return null
        return normalized.toBigDecimalOrNull()?.let { scaleMoney(it) }
    }

    fun parseMoneyOrZero(raw: String): BigDecimal? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        return parseMoneyOrNull(trimmed)
    }

    fun formatAmount(value: BigDecimal): String =
        currencyFormat.format(scaleMoney(value))

    fun formatCup(value: BigDecimal): String =
        "${formatAmount(value)} CUP"

    fun formatUsd(value: BigDecimal): String =
        "${formatAmount(value)} USD"

    fun calculateSalePrice(baseUsd: BigDecimal, exchangeRate: BigDecimal): BigDecimal =
        scaleMoney(baseUsd.multiply(exchangeRate))

    fun calculateInvestment(
        frameCost: BigDecimal,
        lensCost: BigDecimal,
        cuttingAndMountingCost: BigDecimal,
    ): BigDecimal = scaleMoney(frameCost.add(lensCost).add(cuttingAndMountingCost))

    fun calculatePendingDebt(salePrice: BigDecimal, amountPaid: BigDecimal): BigDecimal =
        scaleMoney(salePrice.subtract(amountPaid))

    fun calculateProfit(salePrice: BigDecimal, investment: BigDecimal): BigDecimal =
        scaleMoney(salePrice.subtract(investment))
}
