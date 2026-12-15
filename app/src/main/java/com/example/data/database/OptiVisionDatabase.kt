package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.database.entities.AppSettingsEntity
import com.example.data.database.entities.ExchangeRateHistoryEntity
import com.example.data.database.entities.InventoryMovementEntity
import com.example.data.database.entities.JobEntity

@Database(
    entities = [
        AppSettingsEntity::class,
        ExchangeRateHistoryEntity::class,
        InventoryMovementEntity::class,
        JobEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class OptiVisionDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao
    abstract fun exchangeRateHistoryDao(): ExchangeRateHistoryDao
    abstract fun inventoryMovementDao(): InventoryMovementDao
    abstract fun jobDao(): JobDao

    companion object {
        private const val DATABASE_NAME = "opti_vision.db"

        // Explicit migrations list; never use fallbackToDestructiveMigration so user data is preserved.
        private val ALL_MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var INSTANCE: OptiVisionDatabase? = null

        fun getInstance(context: Context): OptiVisionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): OptiVisionDatabase {
            return Room.databaseBuilder(
                context,
                OptiVisionDatabase::class.java,
                DATABASE_NAME,
            )
                .addMigrations(*ALL_MIGRATIONS)
                .addCallback(
                    object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            db.execSQL(
                                """
                                INSERT OR IGNORE INTO app_settings
                                (id, metalBasePriceUsd, plasticBasePriceUsd, exchangeRate, lowStockThreshold)
                                VALUES (1, '18.00', '17.00', NULL, 50)
                                """.trimIndent()
                            )
                        }
                    }
                )
                .build()
        }
    }
}
