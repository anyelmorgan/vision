package com.example.data.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.models.FrameCategory
import com.example.models.MovementType

@Entity(
    tableName = "inventory_movements",
    indices = [
        Index(value = ["category"]),
        Index(value = ["dateMillis"]),
        Index(value = ["jobId"]),
    ],
)
data class InventoryMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateMillis: Long,
    val category: FrameCategory,
    val type: MovementType,
    val quantity: Int,
    val description: String? = null,
    val jobId: Long? = null,
)
