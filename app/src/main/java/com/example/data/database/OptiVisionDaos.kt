package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.database.entities.AppSettingsEntity
import com.example.data.database.entities.ExchangeRateHistoryEntity
import com.example.data.database.entities.InventoryMovementEntity
import com.example.data.database.entities.JobEntity
import com.example.models.FrameCategory
import kotlinx.coroutines.flow.Flow

data class CategoryStockRow(
    val category: FrameCategory,
    val stock: Int,
)

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettingsSync(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaultIfMissing(settings: AppSettingsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    @Query("DELETE FROM app_settings")
    suspend fun deleteAll()
}

@Dao
interface ExchangeRateHistoryDao {
    @Query("SELECT * FROM exchange_rate_history ORDER BY dateMillis DESC, id DESC")
    fun observeHistory(): Flow<List<ExchangeRateHistoryEntity>>

    @Query("SELECT * FROM exchange_rate_history ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllSync(): List<ExchangeRateHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ExchangeRateHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<ExchangeRateHistoryEntity>)

    @Query("DELETE FROM exchange_rate_history")
    suspend fun deleteAll()
}

@Dao
interface InventoryMovementDao {
    @Query(
        """
        SELECT category,
               COALESCE(SUM(CASE WHEN type = 'ENTRADA' THEN quantity ELSE -quantity END), 0) AS stock
        FROM inventory_movements
        GROUP BY category
        """
    )
    fun observeCategoryStocks(): Flow<List<CategoryStockRow>>

    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN type = 'ENTRADA' THEN quantity ELSE -quantity END), 0)
        FROM inventory_movements
        WHERE category = :category
        """
    )
    suspend fun getCategoryStockSync(category: FrameCategory): Int

    @Query("SELECT * FROM inventory_movements ORDER BY dateMillis DESC, id DESC")
    fun observeAllMovements(): Flow<List<InventoryMovementEntity>>

    @Query("SELECT * FROM inventory_movements ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllSync(): List<InventoryMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movement: InventoryMovementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(movements: List<InventoryMovementEntity>)

    @Query("DELETE FROM inventory_movements")
    suspend fun deleteAll()
}

@Dao
interface JobDao {
    @Query("SELECT * FROM jobs ORDER BY entryDateMillis DESC, id DESC")
    fun observeAllJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs WHERE trashedAtMillis IS NOT NULL ORDER BY trashedAtMillis DESC, id DESC")
    fun observeTrashedJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs ORDER BY id ASC")
    suspend fun getAllSync(): List<JobEntity>

    @Query("SELECT * FROM jobs WHERE id = :jobId")
    suspend fun getByIdSync(jobId: Long): JobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(job: JobEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(jobs: List<JobEntity>)

    @Update
    suspend fun update(job: JobEntity)

    @Query("DELETE FROM jobs WHERE id = :jobId")
    suspend fun deleteById(jobId: Long)

    @Query("DELETE FROM jobs WHERE trashedAtMillis IS NOT NULL AND trashedAtMillis < :cutoffMillis")
    suspend fun deleteExpiredTrash(cutoffMillis: Long): Int

    @Query("DELETE FROM jobs")
    suspend fun deleteAll()
}
