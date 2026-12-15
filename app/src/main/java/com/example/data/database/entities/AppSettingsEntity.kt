package com.example.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val metalBasePriceUsd: BigDecimal = BigDecimal("18.00"),
    val plasticBasePriceUsd: BigDecimal = BigDecimal("17.00"),
    val exchangeRate: BigDecimal? = null,
    val lowStockThreshold: Int = 50,
)
