package com.example.viewmodel

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.entities.AppSettingsEntity
import com.example.data.database.entities.ExchangeRateHistoryEntity
import com.example.data.repository.JsonBackupSerializer
import com.example.data.repository.OptiVisionRepository
import com.example.utils.MoneyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal

data class SettingsUiState(
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val exchangeHistory: List<ExchangeRateHistoryEntity> = emptyList(),
    val trashCount: Int = 0,
    val exchangeRateInput: String = "",
    val metalPriceInput: String = "18.00",
    val plasticPriceInput: String = "17.00",
    val pendingImportJson: String? = null,
    val pendingImportSummary: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false,
)

class SettingsViewModel(
    private val repository: OptiVisionRepository,
) : ViewModel() {

    private data class LocalFormState(
        val exchangeRateInput: String = "",
        val metalPriceInput: String = "18.00",
        val plasticPriceInput: String = "17.00",
        val initializedFromDb: Boolean = false,
        val pendingImportJson: String? = null,
        val pendingImportSummary: String? = null,
        val statusMessage: String? = null,
        val errorMessage: String? = null,
        val isBusy: Boolean = false,
    )

    private val _local = MutableStateFlow(LocalFormState())

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                _local.update { state ->
                    if (!state.initializedFromDb) {
                        state.copy(
                            exchangeRateInput = settings.exchangeRate?.let { MoneyUtils.scaleMoney(it).toPlainString() } ?: "",
                            metalPriceInput = MoneyUtils.scaleMoney(settings.metalBasePriceUsd).toPlainString(),
                            plasticPriceInput = MoneyUtils.scaleMoney(settings.plasticBasePriceUsd).toPlainString(),
                            initializedFromDb = true,
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.settingsFlow,
        repository.exchangeRateHistoryFlow,
        repository.trashedJobsFlow,
        _local,
    ) { settings, history, trash, local ->
        SettingsUiState(
            settings = settings,
            exchangeHistory = history,
            trashCount = trash.size,
            exchangeRateInput = local.exchangeRateInput,
            metalPriceInput = local.metalPriceInput,
            plasticPriceInput = local.plasticPriceInput,
            pendingImportJson = local.pendingImportJson,
            pendingImportSummary = local.pendingImportSummary,
            statusMessage = local.statusMessage,
            errorMessage = local.errorMessage,
            isBusy = local.isBusy,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState(),
    )

    fun onExchangeRateChanged(value: String) {
        _local.update { it.copy(exchangeRateInput = value, errorMessage = null, statusMessage = null) }
    }

    fun onMetalPriceChanged(value: String) {
        _local.update { it.copy(metalPriceInput = value, errorMessage = null, statusMessage = null) }
    }

    fun onPlasticPriceChanged(value: String) {
        _local.update { it.copy(plasticPriceInput = value, errorMessage = null, statusMessage = null) }
    }

    fun clearMessages() {
        _local.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun saveExchangeRate() {
        val parsed = MoneyUtils.parseMoneyOrNull(_local.value.exchangeRateInput)
        if (parsed == null || parsed <= BigDecimal.ZERO) {
            _local.update { it.copy(errorMessage = "Ingrese una tasa de cambio válida mayor que cero.") }
            return
        }
        viewModelScope.launch {
            _local.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            try {
                repository.updateExchangeRate(parsed)
                _local.update {
                    it.copy(
                        isBusy = false,
                        exchangeRateInput = parsed.toPlainString(),
                        statusMessage = "Tasa de cambio guardada: ${MoneyUtils.formatCup(parsed)}.",
                    )
                }
            } catch (e: Exception) {
                _local.update { it.copy(isBusy = false, errorMessage = e.message ?: "Error al guardar la tasa.") }
            }
        }
    }

    fun saveBasePrices() {
        val metal = MoneyUtils.parseMoneyOrNull(_local.value.metalPriceInput)
        val plastic = MoneyUtils.parseMoneyOrNull(_local.value.plasticPriceInput)
        if (metal == null || metal <= BigDecimal.ZERO || plastic == null || plastic <= BigDecimal.ZERO) {
            _local.update { it.copy(errorMessage = "Los precios base en USD deben ser mayores que cero.") }
            return
        }
        viewModelScope.launch {
            _local.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            try {
                repository.updateBasePrices(metal, plastic)
                _local.update {
                    it.copy(
                        isBusy = false,
                        metalPriceInput = metal.toPlainString(),
                        plasticPriceInput = plastic.toPlainString(),
                        statusMessage = "Precios base actualizados.",
                    )
                }
            } catch (e: Exception) {
                _local.update { it.copy(isBusy = false, errorMessage = e.message ?: "Error al guardar precios base.") }
            }
        }
    }

    fun exportBackupToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _local.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            try {
                val json = repository.exportBackupJson()
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                            writer.write(json)
                        }
                    } ?: throw IllegalStateException("No se pudo abrir el archivo de destino.")
                }
                _local.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Copia de seguridad exportada correctamente.",
                    )
                }
            } catch (e: Exception) {
                _local.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = "Error al exportar: ${e.message ?: "desconocido"}",
                    )
                }
            }
        }
    }

    fun prepareBackupImport(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _local.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
                }
                val parsed = JsonBackupSerializer.parseAndValidate(rawJson)
                val summary = "Trabajos: ${parsed.jobs.size} • Movimientos: ${parsed.inventoryMovements.size} • Historial de cambio: ${parsed.exchangeRateHistory.size}"
                _local.update {
                    it.copy(
                        isBusy = false,
                        pendingImportJson = rawJson,
                        pendingImportSummary = summary,
                    )
                }
            } catch (e: Exception) {
                _local.update {
                    it.copy(
                        isBusy = false,
                        pendingImportJson = null,
                        pendingImportSummary = null,
                        errorMessage = "Archivo inválido: ${e.message ?: "estructura incorrecta."}",
                    )
                }
            }
        }
    }

    fun cancelPendingImport() {
        _local.update { it.copy(pendingImportJson = null, pendingImportSummary = null) }
    }

    fun confirmPendingImport() {
        val rawJson = _local.value.pendingImportJson ?: return
        viewModelScope.launch {
            _local.update {
                it.copy(
                    isBusy = true,
                    pendingImportJson = null,
                    pendingImportSummary = null,
                    errorMessage = null,
                    statusMessage = null,
                )
            }
            try {
                repository.importBackupJson(rawJson)
                val freshSettings = repository.exportBackupJson().let { JsonBackupSerializer.parseAndValidate(it).settings }
                _local.update {
                    it.copy(
                        isBusy = false,
                        exchangeRateInput = freshSettings.exchangeRate?.toPlainString() ?: "",
                        metalPriceInput = freshSettings.metalBasePriceUsd.toPlainString(),
                        plasticPriceInput = freshSettings.plasticBasePriceUsd.toPlainString(),
                        statusMessage = "Copia de seguridad restaurada correctamente.",
                    )
                }
            } catch (e: Exception) {
                _local.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = "Error al importar: ${e.message ?: "no se modificaron los datos actuales."}",
                    )
                }
            }
        }
    }
}
