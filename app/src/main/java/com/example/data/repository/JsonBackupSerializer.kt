package com.example.data.repository

import com.example.data.database.entities.AppSettingsEntity
import com.example.data.database.entities.ExchangeRateHistoryEntity
import com.example.data.database.entities.InventoryMovementEntity
import com.example.data.database.entities.JobEntity
import com.example.models.FrameCategory
import com.example.models.JobStatus
import com.example.models.LensIndication
import com.example.models.MovementType
import com.example.utils.MoneyUtils
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

data class BackupPayload(
    val settings: AppSettingsEntity,
    val exchangeRateHistory: List<ExchangeRateHistoryEntity>,
    val inventoryMovements: List<InventoryMovementEntity>,
    val jobs: List<JobEntity>,
)

object JsonBackupSerializer {
    private const val BACKUP_VERSION = 1

    fun serialize(payload: BackupPayload, exportedAtMillis: Long = System.currentTimeMillis()): String {
        val root = JSONObject()
        root.put("backupVersion", BACKUP_VERSION)
        root.put("app", "Opti Visión")
        root.put("exportedAtMillis", exportedAtMillis)

        val settingsJson = JSONObject().apply {
            put("id", payload.settings.id)
            put("metalBasePriceUsd", MoneyUtils.scaleMoney(payload.settings.metalBasePriceUsd).toPlainString())
            put("plasticBasePriceUsd", MoneyUtils.scaleMoney(payload.settings.plasticBasePriceUsd).toPlainString())
            if (payload.settings.exchangeRate != null) {
                put("exchangeRate", MoneyUtils.scaleMoney(payload.settings.exchangeRate).toPlainString())
            } else {
                put("exchangeRate", JSONObject.NULL)
            }
            put("lowStockThreshold", payload.settings.lowStockThreshold)
        }
        root.put("settings", settingsJson)

        val historyArray = JSONArray()
        payload.exchangeRateHistory.forEach { item ->
            historyArray.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("dateMillis", item.dateMillis)
                    put("rate", MoneyUtils.scaleMoney(item.rate).toPlainString())
                }
            )
        }
        root.put("exchangeRateHistory", historyArray)

        val movementsArray = JSONArray()
        payload.inventoryMovements.forEach { mov ->
            movementsArray.put(
                JSONObject().apply {
                    put("id", mov.id)
                    put("dateMillis", mov.dateMillis)
                    put("category", mov.category.name)
                    put("type", mov.type.name)
                    put("quantity", mov.quantity)
                    if (mov.description != null) {
                        put("description", mov.description)
                    } else {
                        put("description", JSONObject.NULL)
                    }
                    if (mov.jobId != null) {
                        put("jobId", mov.jobId)
                    } else {
                        put("jobId", JSONObject.NULL)
                    }
                }
            )
        }
        root.put("inventoryMovements", movementsArray)

        val jobsArray = JSONArray()
        payload.jobs.forEach { job ->
            jobsArray.put(
                JSONObject().apply {
                    put("id", job.id)
                    put("entryDateMillis", job.entryDateMillis)
                    put("workshopDateMillis", job.workshopDateMillis)
                    put("clientName", job.clientName)
                    put("clientPhone", job.clientPhone)
                    put("frameCategory", job.frameCategory.name)
                    put("indication", job.indication.name)
                    put("otherIndicationText", job.otherIndicationText)
                    put("appliedExchangeRate", MoneyUtils.scaleMoney(job.appliedExchangeRate).toPlainString())
                    put("salePrice", MoneyUtils.scaleMoney(job.salePrice).toPlainString())
                    put("amountPaid", MoneyUtils.scaleMoney(job.amountPaid).toPlainString())
                    put("pendingDebt", MoneyUtils.scaleMoney(job.pendingDebt).toPlainString())
                    put("frameCost", MoneyUtils.scaleMoney(job.frameCost).toPlainString())
                    put("lensCost", MoneyUtils.scaleMoney(job.lensCost).toPlainString())
                    put("cuttingAndMountingCost", MoneyUtils.scaleMoney(job.cuttingAndMountingCost).toPlainString())
                    put("investment", MoneyUtils.scaleMoney(job.investment).toPlainString())
                    put("profit", MoneyUtils.scaleMoney(job.profit).toPlainString())
                    put("status", job.status.name)
                    if (job.deliveryDateMillis != null) {
                        put("deliveryDateMillis", job.deliveryDateMillis)
                    } else {
                        put("deliveryDateMillis", JSONObject.NULL)
                    }
                    if (job.trashedAtMillis != null) {
                        put("trashedAtMillis", job.trashedAtMillis)
                    } else {
                        put("trashedAtMillis", JSONObject.NULL)
                    }
                }
            )
        }
        root.put("jobs", jobsArray)

        return root.toString(2)
    }

    fun parseAndValidate(rawJson: String): BackupPayload {
        if (rawJson.isBlank()) {
            throw IllegalArgumentException("El archivo de copia de seguridad está vacío.")
        }

        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            throw IllegalArgumentException("El archivo no tiene un formato JSON válido.")
        }

        if (!root.has("backupVersion") || root.optInt("backupVersion", -1) != BACKUP_VERSION) {
            throw IllegalArgumentException("Versión de copia de seguridad no compatible.")
        }

        val settingsObj = root.optJSONObject("settings")
            ?: throw IllegalArgumentException("Falta la sección de ajustes en el respaldo.")
        val historyArr = root.optJSONArray("exchangeRateHistory")
            ?: throw IllegalArgumentException("Falta el historial de cambio en el respaldo.")
        val movementsArr = root.optJSONArray("inventoryMovements")
            ?: throw IllegalArgumentException("Faltan los movimientos de inventario en el respaldo.")
        val jobsArr = root.optJSONArray("jobs")
            ?: throw IllegalArgumentException("Faltan los trabajos en el respaldo.")

        val metalUsd = parsePositiveDecimal(settingsObj, "metalBasePriceUsd")
        val plasticUsd = parsePositiveDecimal(settingsObj, "plasticBasePriceUsd")
        val exchangeRate = if (settingsObj.isNull("exchangeRate")) {
            null
        } else {
            parsePositiveDecimal(settingsObj, "exchangeRate")
        }
        val threshold = settingsObj.optInt("lowStockThreshold", -1)
        if (threshold <= 0) {
            throw IllegalArgumentException("El umbral de inventario en el respaldo es inválido.")
        }
        val settings = AppSettingsEntity(
            id = 1,
            metalBasePriceUsd = metalUsd,
            plasticBasePriceUsd = plasticUsd,
            exchangeRate = exchangeRate,
            lowStockThreshold = threshold,
        )

        val history = buildList {
            for (i in 0 until historyArr.length()) {
                val obj = historyArr.optJSONObject(i)
                    ?: throw IllegalArgumentException("Entrada inválida en historial de cambio (#$i).")
                val id = obj.optLong("id", 0L)
                val dateMillis = requirePositiveLong(obj, "dateMillis", "historial #$i")
                val rate = parsePositiveDecimal(obj, "rate")
                add(ExchangeRateHistoryEntity(id = id, dateMillis = dateMillis, rate = rate))
            }
        }

        val movements = buildList {
            for (i in 0 until movementsArr.length()) {
                val obj = movementsArr.optJSONObject(i)
                    ?: throw IllegalArgumentException("Movimiento de inventario inválido (#$i).")
                val id = obj.optLong("id", 0L)
                val dateMillis = requirePositiveLong(obj, "dateMillis", "movimiento #$i")
                val category = parseEnum<FrameCategory>(obj, "category", "movimiento #$i")
                val type = parseEnum<MovementType>(obj, "type", "movimiento #$i")
                val quantity = obj.optInt("quantity", -1)
                if (quantity <= 0) {
                    throw IllegalArgumentException("La cantidad del movimiento #$i debe ser mayor que cero.")
                }
                val description = if (obj.isNull("description")) null else obj.optString("description")
                val jobId = if (obj.isNull("jobId")) null else obj.optLong("jobId")
                add(
                    InventoryMovementEntity(
                        id = id,
                        dateMillis = dateMillis,
                        category = category,
                        type = type,
                        quantity = quantity,
                        description = description,
                        jobId = jobId,
                    )
                )
            }
        }

        // Verify net stock per category is never negative in imported backup
        val stockTotals = mutableMapOf<FrameCategory, Int>()
        movements.forEach { mov ->
            val delta = if (mov.type == MovementType.ENTRADA) mov.quantity else -mov.quantity
            stockTotals[mov.category] = (stockTotals[mov.category] ?: 0) + delta
        }
        stockTotals.forEach { (cat, total) ->
            if (total < 0) {
                throw IllegalArgumentException(
                    "El respaldo genera inventario negativo para ${cat.displayName} ($total)."
                )
            }
        }

        val jobs = buildList {
            for (i in 0 until jobsArr.length()) {
                val obj = jobsArr.optJSONObject(i)
                    ?: throw IllegalArgumentException("Registro de trabajo inválido (#$i).")
                val id = obj.optLong("id", 0L)
                val entryDateMillis = requirePositiveLong(obj, "entryDateMillis", "trabajo #$i")
                val workshopDateMillis = requirePositiveLong(obj, "workshopDateMillis", "trabajo #$i")
                val clientName = obj.optString("clientName", "").trim()
                val clientPhone = obj.optString("clientPhone", "").trim()
                if (clientName.isEmpty() || clientPhone.isEmpty()) {
                    throw IllegalArgumentException("El trabajo #$i no contiene nombre o teléfono válido.")
                }
                val frameCategory = parseEnum<FrameCategory>(obj, "frameCategory", "trabajo #$i")
                val indication = parseEnum<LensIndication>(obj, "indication", "trabajo #$i")
                val otherIndicationText = obj.optString("otherIndicationText", "")
                val appliedRate = parsePositiveDecimal(obj, "appliedExchangeRate")
                val salePrice = parseNonNegativeDecimal(obj, "salePrice")
                val amountPaid = parseNonNegativeDecimal(obj, "amountPaid")
                val pendingDebt = parseNonNegativeDecimal(obj, "pendingDebt")
                val frameCost = parseNonNegativeDecimal(obj, "frameCost")
                val lensCost = parseNonNegativeDecimal(obj, "lensCost")
                val cuttingCost = parseNonNegativeDecimal(obj, "cuttingAndMountingCost")
                val investment = parseNonNegativeDecimal(obj, "investment")
                val profit = parseSignedDecimal(obj, "profit")
                val status = parseEnum<JobStatus>(obj, "status", "trabajo #$i")
                val deliveryDateMillis = if (obj.isNull("deliveryDateMillis")) null else obj.optLong("deliveryDateMillis")
                val trashedAtMillis = if (obj.isNull("trashedAtMillis")) null else obj.optLong("trashedAtMillis")

                add(
                    JobEntity(
                        id = id,
                        entryDateMillis = entryDateMillis,
                        workshopDateMillis = workshopDateMillis,
                        clientName = clientName,
                        clientPhone = clientPhone,
                        frameCategory = frameCategory,
                        indication = indication,
                        otherIndicationText = otherIndicationText,
                        appliedExchangeRate = appliedRate,
                        salePrice = salePrice,
                        amountPaid = amountPaid,
                        pendingDebt = pendingDebt,
                        frameCost = frameCost,
                        lensCost = lensCost,
                        cuttingAndMountingCost = cuttingCost,
                        investment = investment,
                        profit = profit,
                        status = status,
                        deliveryDateMillis = deliveryDateMillis,
                        trashedAtMillis = trashedAtMillis,
                    )
                )
            }
        }

        return BackupPayload(
            settings = settings,
            exchangeRateHistory = history,
            inventoryMovements = movements,
            jobs = jobs,
        )
    }

    private fun requirePositiveLong(obj: JSONObject, key: String, context: String): Long {
        if (!obj.has(key) || obj.isNull(key)) {
            throw IllegalArgumentException("Falta el campo '$key' en $context.")
        }
        val value = obj.optLong(key, -1L)
        if (value <= 0L) {
            throw IllegalArgumentException("El campo '$key' en $context es inválido.")
        }
        return value
    }

    private fun parsePositiveDecimal(obj: JSONObject, key: String): BigDecimal {
        val decimal = parseSignedDecimal(obj, key)
        if (decimal <= BigDecimal.ZERO) {
            throw IllegalArgumentException("El campo '$key' debe ser mayor que cero.")
        }
        return decimal
    }

    private fun parseNonNegativeDecimal(obj: JSONObject, key: String): BigDecimal {
        val decimal = parseSignedDecimal(obj, key)
        if (decimal < BigDecimal.ZERO) {
            throw IllegalArgumentException("El campo '$key' no puede ser negativo.")
        }
        return decimal
    }

    private fun parseSignedDecimal(obj: JSONObject, key: String): BigDecimal {
        if (!obj.has(key) || obj.isNull(key)) {
            throw IllegalArgumentException("Falta el campo numérico '$key'.")
        }
        val raw = obj.optString(key, "").trim()
        val parsed = raw.toBigDecimalOrNull()
            ?: throw IllegalArgumentException("El campo '$key' tiene un valor numérico inválido.")
        return MoneyUtils.scaleMoney(parsed)
    }

    private inline fun <reified T : Enum<T>> parseEnum(
        obj: JSONObject,
        key: String,
        context: String,
    ): T {
        val raw = obj.optString(key, "")
        return try {
            enumValueOf<T>(raw)
        } catch (_: Exception) {
            throw IllegalArgumentException("Valor inválido '$raw' en '$key' para $context.")
        }
    }
}
