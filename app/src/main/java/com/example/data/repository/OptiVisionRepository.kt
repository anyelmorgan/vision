package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.database.OptiVisionDatabase
import com.example.data.database.entities.AppSettingsEntity
import com.example.data.database.entities.ExchangeRateHistoryEntity
import com.example.data.database.entities.InventoryMovementEntity
import com.example.data.database.entities.JobEntity
import com.example.models.CategoryStock
import com.example.models.DailyCountInput
import com.example.models.DashboardMetrics
import com.example.models.FrameCategory
import com.example.models.FrameMaterial
import com.example.models.JobStatus
import com.example.models.LensIndication
import com.example.models.MovementType
import com.example.utils.DateUtils
import com.example.utils.MoneyUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

data class JobDraft(
    val clientName: String,
    val clientPhone: String,
    val entryDateMillis: Long,
    val workshopDateMillis: Long,
    val frameCategory: FrameCategory,
    val indication: LensIndication,
    val otherIndicationText: String,
    val frameCost: BigDecimal,
    val lensCost: BigDecimal,
    val cuttingAndMountingCost: BigDecimal,
    val amountPaid: BigDecimal,
)

class OptiVisionRepository(
    private val database: OptiVisionDatabase,
) {
    private val settingsDao = database.settingsDao()
    private val historyDao = database.exchangeRateHistoryDao()
    private val movementDao = database.inventoryMovementDao()
    private val jobDao = database.jobDao()

    val settingsFlow: Flow<AppSettingsEntity> = settingsDao.observeSettings()
        .map { it ?: AppSettingsEntity() }

    val exchangeRateHistoryFlow: Flow<List<ExchangeRateHistoryEntity>> = historyDao.observeHistory()

    val inventoryMovementsFlow: Flow<List<InventoryMovementEntity>> = movementDao.observeAllMovements()

    val allJobsFlow: Flow<List<JobEntity>> = jobDao.observeAllJobs()

    val trashedJobsFlow: Flow<List<JobEntity>> = jobDao.observeTrashedJobs()

    val categoryStocksFlow: Flow<List<CategoryStock>> = combine(
        movementDao.observeCategoryStocks(),
        settingsFlow,
    ) { rows, settings ->
        val stockMap = rows.associate { it.category to it.stock }
        FrameCategory.entries.map { category ->
            val stock = stockMap[category] ?: 0
            CategoryStock(
                category = category,
                stock = stock,
                isLowStock = stock < settings.lowStockThreshold,
            )
        }
    }

    fun observeDashboardMetrics(nowMillisProvider: () -> Long = { System.currentTimeMillis() }): Flow<DashboardMetrics> =
        combine(allJobsFlow, categoryStocksFlow) { jobs, stocks ->
            val nowMillis = nowMillisProvider()
            val activePending = jobs.filter { it.status == JobStatus.PENDIENTE && it.trashedAtMillis == null }
            val nonTrashedJobs = jobs.filter { it.trashedAtMillis == null }

            val monthlyProfit = nonTrashedJobs
                .filter { DateUtils.isSameMonthAndYear(it.entryDateMillis, nowMillis) }
                .fold(BigDecimal.ZERO) { acc, job -> acc.add(job.profit) }
                .let { MoneyUtils.scaleMoney(it) }

            val totalPendingDebt = activePending
                .fold(BigDecimal.ZERO) { acc, job -> acc.add(job.pendingDebt) }
                .let { MoneyUtils.scaleMoney(it) }

            DashboardMetrics(
                monthlyProfit = monthlyProfit,
                pendingJobsCount = activePending.size,
                totalPendingDebt = totalPendingDebt,
                lowStockCategoriesCount = stocks.count { it.isLowStock },
                categoryStocks = stocks,
            )
        }

    suspend fun initializeAppData(nowMillis: Long = System.currentTimeMillis()): Int {
        settingsDao.insertDefaultIfMissing(AppSettingsEntity())
        return purgeExpiredTrash(nowMillis)
    }

    suspend fun purgeExpiredTrash(nowMillis: Long = System.currentTimeMillis()): Int {
        val cutoffMillis = nowMillis - DateUtils.THIRTY_DAYS_MILLIS
        return jobDao.deleteExpiredTrash(cutoffMillis)
    }

    suspend fun getJobById(jobId: Long): JobEntity? = jobDao.getByIdSync(jobId)

    suspend fun updateExchangeRate(newRate: BigDecimal, nowMillis: Long = System.currentTimeMillis()) {
        val scaledRate = MoneyUtils.scaleMoney(newRate)
        require(scaledRate > BigDecimal.ZERO) { "La tasa de cambio debe ser mayor que cero." }

        database.withTransaction {
            settingsDao.insertDefaultIfMissing(AppSettingsEntity())
            val current = settingsDao.getSettingsSync() ?: AppSettingsEntity()
            settingsDao.upsertSettings(current.copy(exchangeRate = scaledRate))
            historyDao.insert(
                ExchangeRateHistoryEntity(
                    dateMillis = nowMillis,
                    rate = scaledRate,
                )
            )
        }
    }

    suspend fun updateBasePrices(metalPriceUsd: BigDecimal, plasticPriceUsd: BigDecimal) {
        val scaledMetal = MoneyUtils.scaleMoney(metalPriceUsd)
        val scaledPlastic = MoneyUtils.scaleMoney(plasticPriceUsd)
        require(scaledMetal > BigDecimal.ZERO) { "El precio base metálico debe ser mayor que cero." }
        require(scaledPlastic > BigDecimal.ZERO) { "El precio base de pasta debe ser mayor que cero." }

        database.withTransaction {
            settingsDao.insertDefaultIfMissing(AppSettingsEntity())
            val current = settingsDao.getSettingsSync() ?: AppSettingsEntity()
            settingsDao.upsertSettings(
                current.copy(
                    metalBasePriceUsd = scaledMetal,
                    plasticBasePriceUsd = scaledPlastic,
                )
            )
        }
    }

    suspend fun addStock(
        category: FrameCategory,
        quantity: Int,
        description: String?,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        require(quantity > 0) { "La cantidad a añadir debe ser mayor que cero." }
        val cleanDescription = description?.trim()?.takeIf { it.isNotEmpty() } ?: "Entrada de inventario"
        movementDao.insert(
            InventoryMovementEntity(
                dateMillis = nowMillis,
                category = category,
                type = MovementType.ENTRADA,
                quantity = quantity,
                description = cleanDescription,
                jobId = null,
            )
        )
    }

    suspend fun applyDailyCount(
        counts: List<DailyCountInput>,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int {
        require(counts.all { it.countedStock >= 0 }) { "Las cantidades contadas no pueden ser negativas." }

        var adjustmentsMade = 0
        database.withTransaction {
            counts.forEach { entry ->
                val currentStock = movementDao.getCategoryStockSync(entry.category)
                val diff = entry.countedStock - currentStock
                if (diff > 0) {
                    movementDao.insert(
                        InventoryMovementEntity(
                            dateMillis = nowMillis,
                            category = entry.category,
                            type = MovementType.ENTRADA,
                            quantity = diff,
                            description = "Ajuste por conteo diario (Sistema: $currentStock, Conteo: ${entry.countedStock})",
                            jobId = null,
                        )
                    )
                    adjustmentsMade++
                } else if (diff < 0) {
                    movementDao.insert(
                        InventoryMovementEntity(
                            dateMillis = nowMillis,
                            category = entry.category,
                            type = MovementType.SALIDA,
                            quantity = -diff,
                            description = "Ajuste por conteo diario (Sistema: $currentStock, Conteo: ${entry.countedStock})",
                            jobId = null,
                        )
                    )
                    adjustmentsMade++
                }
            }
        }
        return adjustmentsMade
    }

    suspend fun createJob(
        draft: JobDraft,
        nowMillis: Long = System.currentTimeMillis(),
    ): Long {
        validateDraftFields(draft)

        return database.withTransaction {
            settingsDao.insertDefaultIfMissing(AppSettingsEntity())
            val settings = settingsDao.getSettingsSync() ?: AppSettingsEntity()
            val exchangeRate = settings.exchangeRate
                ?: throw IllegalStateException("Debe configurar la tasa de cambio del dólar en Ajustes antes de registrar un trabajo.")
            if (exchangeRate <= BigDecimal.ZERO) {
                throw IllegalStateException("La tasa de cambio del dólar debe ser mayor que cero.")
            }

            val availableStock = movementDao.getCategoryStockSync(draft.frameCategory)
            if (availableStock < 1) {
                throw IllegalStateException("No hay stock disponible para ${draft.frameCategory.displayName}.")
            }

            val baseUsd = when (draft.frameCategory.material) {
                FrameMaterial.METAL -> settings.metalBasePriceUsd
                FrameMaterial.PASTA -> settings.plasticBasePriceUsd
            }
            val salePrice = MoneyUtils.calculateSalePrice(baseUsd, exchangeRate)
            val scaledPaid = MoneyUtils.scaleMoney(draft.amountPaid)
            if (scaledPaid > salePrice) {
                throw IllegalArgumentException("El monto pagado no puede superar el precio de venta (${MoneyUtils.formatCup(salePrice)}).")
            }

            val frameCost = MoneyUtils.scaleMoney(draft.frameCost)
            val lensCost = MoneyUtils.scaleMoney(draft.lensCost)
            val cuttingCost = MoneyUtils.scaleMoney(draft.cuttingAndMountingCost)
            val investment = MoneyUtils.calculateInvestment(frameCost, lensCost, cuttingCost)
            val pendingDebt = MoneyUtils.calculatePendingDebt(salePrice, scaledPaid)
            val profit = MoneyUtils.calculateProfit(salePrice, investment)

            val jobId = jobDao.insert(
                JobEntity(
                    entryDateMillis = draft.entryDateMillis,
                    workshopDateMillis = draft.workshopDateMillis,
                    clientName = draft.clientName.trim(),
                    clientPhone = draft.clientPhone.trim(),
                    frameCategory = draft.frameCategory,
                    indication = draft.indication,
                    otherIndicationText = if (draft.indication == LensIndication.OTROS) draft.otherIndicationText.trim() else "",
                    appliedExchangeRate = exchangeRate,
                    salePrice = salePrice,
                    amountPaid = scaledPaid,
                    pendingDebt = pendingDebt,
                    frameCost = frameCost,
                    lensCost = lensCost,
                    cuttingAndMountingCost = cuttingCost,
                    investment = investment,
                    profit = profit,
                    status = JobStatus.PENDIENTE,
                    deliveryDateMillis = null,
                    trashedAtMillis = null,
                )
            )

            movementDao.insert(
                InventoryMovementEntity(
                    dateMillis = nowMillis,
                    category = draft.frameCategory,
                    type = MovementType.SALIDA,
                    quantity = 1,
                    description = "Salida por trabajo #$jobId (${draft.clientName.trim()})",
                    jobId = jobId,
                )
            )

            jobId
        }
    }

    suspend fun updatePendingJob(
        jobId: Long,
        draft: JobDraft,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        validateDraftFields(draft)

        database.withTransaction {
            val existing = jobDao.getByIdSync(jobId)
                ?: throw IllegalStateException("El trabajo no existe.")
            if (existing.status != JobStatus.PENDIENTE || existing.trashedAtMillis != null) {
                throw IllegalStateException("Solo se pueden editar trabajos pendientes.")
            }

            val settings = settingsDao.getSettingsSync() ?: AppSettingsEntity()

            val newSalePrice = if (draft.frameCategory.material != existing.frameCategory.material) {
                val baseUsd = when (draft.frameCategory.material) {
                    FrameMaterial.METAL -> settings.metalBasePriceUsd
                    FrameMaterial.PASTA -> settings.plasticBasePriceUsd
                }
                MoneyUtils.calculateSalePrice(baseUsd, existing.appliedExchangeRate)
            } else {
                existing.salePrice
            }

            val scaledPaid = MoneyUtils.scaleMoney(draft.amountPaid)
            if (scaledPaid > newSalePrice) {
                throw IllegalArgumentException("El monto pagado no puede superar el precio de venta (${MoneyUtils.formatCup(newSalePrice)}).")
            }

            if (draft.frameCategory != existing.frameCategory) {
                val newCategoryStock = movementDao.getCategoryStockSync(draft.frameCategory)
                if (newCategoryStock < 1) {
                    throw IllegalStateException("No hay stock disponible para ${draft.frameCategory.displayName}.")
                }

                movementDao.insert(
                    InventoryMovementEntity(
                        dateMillis = nowMillis,
                        category = existing.frameCategory,
                        type = MovementType.ENTRADA,
                        quantity = 1,
                        description = "Devolución por cambio de armadura (Trabajo #$jobId)",
                        jobId = jobId,
                    )
                )
                movementDao.insert(
                    InventoryMovementEntity(
                        dateMillis = nowMillis,
                        category = draft.frameCategory,
                        type = MovementType.SALIDA,
                        quantity = 1,
                        description = "Salida por cambio de armadura (Trabajo #$jobId)",
                        jobId = jobId,
                    )
                )
            }

            val frameCost = MoneyUtils.scaleMoney(draft.frameCost)
            val lensCost = MoneyUtils.scaleMoney(draft.lensCost)
            val cuttingCost = MoneyUtils.scaleMoney(draft.cuttingAndMountingCost)
            val investment = MoneyUtils.calculateInvestment(frameCost, lensCost, cuttingCost)
            val pendingDebt = MoneyUtils.calculatePendingDebt(newSalePrice, scaledPaid)
            val profit = MoneyUtils.calculateProfit(newSalePrice, investment)

            jobDao.update(
                existing.copy(
                    entryDateMillis = draft.entryDateMillis,
                    workshopDateMillis = draft.workshopDateMillis,
                    clientName = draft.clientName.trim(),
                    clientPhone = draft.clientPhone.trim(),
                    frameCategory = draft.frameCategory,
                    indication = draft.indication,
                    otherIndicationText = if (draft.indication == LensIndication.OTROS) draft.otherIndicationText.trim() else "",
                    salePrice = newSalePrice,
                    amountPaid = scaledPaid,
                    pendingDebt = pendingDebt,
                    frameCost = frameCost,
                    lensCost = lensCost,
                    cuttingAndMountingCost = cuttingCost,
                    investment = investment,
                    profit = profit,
                )
            )
        }
    }

    suspend fun markJobAsDelivered(
        jobId: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        database.withTransaction {
            val existing = jobDao.getByIdSync(jobId)
                ?: throw IllegalStateException("El trabajo no existe.")
            if (existing.status == JobStatus.ENTREGADO && existing.trashedAtMillis != null) {
                return@withTransaction
            }
            jobDao.update(
                existing.copy(
                    status = JobStatus.ENTREGADO,
                    deliveryDateMillis = nowMillis,
                    trashedAtMillis = nowMillis,
                )
            )
        }
    }

    suspend fun deletePendingJob(
        jobId: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        database.withTransaction {
            val existing = jobDao.getByIdSync(jobId)
                ?: throw IllegalStateException("El trabajo no existe.")
            if (existing.status != JobStatus.PENDIENTE || existing.trashedAtMillis != null) {
                throw IllegalStateException("Use la Papelera para eliminar trabajos ya entregados.")
            }

            jobDao.deleteById(jobId)
            movementDao.insert(
                InventoryMovementEntity(
                    dateMillis = nowMillis,
                    category = existing.frameCategory,
                    type = MovementType.ENTRADA,
                    quantity = 1,
                    description = "Devolución por eliminación de trabajo #$jobId (${existing.clientName})",
                    jobId = jobId,
                )
            )
        }
    }

    suspend fun restoreJobFromTrash(jobId: Long) {
        database.withTransaction {
            val existing = jobDao.getByIdSync(jobId)
                ?: throw IllegalStateException("El registro en papelera no existe.")
            if (existing.trashedAtMillis == null) {
                return@withTransaction
            }
            jobDao.update(
                existing.copy(
                    status = JobStatus.PENDIENTE,
                    deliveryDateMillis = null,
                    trashedAtMillis = null,
                )
            )
        }
    }

    suspend fun permanentlyDeleteTrashedJob(jobId: Long) {
        database.withTransaction {
            val existing = jobDao.getByIdSync(jobId)
                ?: throw IllegalStateException("El registro en papelera no existe.")
            if (existing.trashedAtMillis == null) {
                throw IllegalStateException("Solo se pueden eliminar definitivamente trabajos en Papelera.")
            }
            jobDao.deleteById(jobId)
        }
    }

    suspend fun exportBackupJson(nowMillis: Long = System.currentTimeMillis()): String {
        val payload = database.withTransaction {
            settingsDao.insertDefaultIfMissing(AppSettingsEntity())
            val settings = settingsDao.getSettingsSync() ?: AppSettingsEntity()
            val history = historyDao.getAllSync()
            val movements = movementDao.getAllSync()
            val jobs = jobDao.getAllSync()
            BackupPayload(
                settings = settings,
                exchangeRateHistory = history,
                inventoryMovements = movements,
                jobs = jobs,
            )
        }
        return JsonBackupSerializer.serialize(payload, nowMillis)
    }

    suspend fun importBackupJson(rawJson: String) {
        val payload = JsonBackupSerializer.parseAndValidate(rawJson)
        database.withTransaction {
            jobDao.deleteAll()
            movementDao.deleteAll()
            historyDao.deleteAll()
            settingsDao.deleteAll()

            settingsDao.upsertSettings(payload.settings)
            if (payload.exchangeRateHistory.isNotEmpty()) {
                historyDao.insertAll(payload.exchangeRateHistory)
            }
            if (payload.inventoryMovements.isNotEmpty()) {
                movementDao.insertAll(payload.inventoryMovements)
            }
            if (payload.jobs.isNotEmpty()) {
                jobDao.insertAll(payload.jobs)
            }
        }
    }

    private fun validateDraftFields(draft: JobDraft) {
        require(draft.clientName.trim().isNotEmpty()) { "El nombre del cliente es obligatorio." }
        require(draft.clientPhone.trim().isNotEmpty()) { "El teléfono del cliente es obligatorio." }
        if (draft.indication == LensIndication.OTROS) {
            require(draft.otherIndicationText.trim().isNotEmpty()) {
                "Debe especificar la indicación cuando selecciona Otros."
            }
        }
        require(draft.frameCost >= BigDecimal.ZERO) { "El costo de armadura no puede ser negativo." }
        require(draft.lensCost >= BigDecimal.ZERO) { "El costo de lente no puede ser negativo." }
        require(draft.cuttingAndMountingCost >= BigDecimal.ZERO) { "El costo de corte y monta no puede ser negativo." }
        require(draft.amountPaid >= BigDecimal.ZERO) { "El monto pagado no puede ser negativo." }
    }
}
