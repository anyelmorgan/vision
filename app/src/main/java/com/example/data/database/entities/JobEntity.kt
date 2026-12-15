package com.example.data.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.models.FrameCategory
import com.example.models.JobStatus
import com.example.models.LensIndication
import java.math.BigDecimal

@Entity(
    tableName = "jobs",
    indices = [
        Index(value = ["status"]),
        Index(value = ["entryDateMillis"]),
        Index(value = ["trashedAtMillis"]),
    ],
)
data class JobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryDateMillis: Long,
    val workshopDateMillis: Long,
    val clientName: String,
    val clientPhone: String,
    val frameCategory: FrameCategory,
    val indication: LensIndication,
    val otherIndicationText: String = "",
    val appliedExchangeRate: BigDecimal,
    val salePrice: BigDecimal,
    val amountPaid: BigDecimal,
    val pendingDebt: BigDecimal,
    val frameCost: BigDecimal,
    val lensCost: BigDecimal,
    val cuttingAndMountingCost: BigDecimal,
    val investment: BigDecimal,
    val profit: BigDecimal,
    val status: JobStatus = JobStatus.PENDIENTE,
    val deliveryDateMillis: Long? = null,
    val trashedAtMillis: Long? = null,
)
