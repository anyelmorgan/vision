package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.entities.AppSettingsEntity
import com.example.data.repository.OptiVisionRepository
import com.example.models.DashboardMetrics
import com.example.utils.MoneyUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class HomeUiState(
    val metrics: DashboardMetrics = DashboardMetrics(),
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val isRateConfigured: Boolean = false,
    val initialRateInput: String = "",
    val initialRateError: String? = null,
    val isSavingRate: Boolean = false,
)

class HomeViewModel(
    private val repository: OptiVisionRepository,
) : ViewModel() {

    private val _initialRateInput = MutableStateFlow("")
    private val _initialRateError = MutableStateFlow<String?>(null)
    private val _isSavingRate = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeDashboardMetrics(),
        repository.settingsFlow,
        _initialRateInput,
        _initialRateError,
        _isSavingRate,
    ) { metrics, settings, rateInput, rateError, saving ->
        val configured = settings.exchangeRate != null && settings.exchangeRate > BigDecimal.ZERO
        HomeUiState(
            metrics = metrics,
            settings = settings,
            isRateConfigured = configured,
            initialRateInput = rateInput,
            initialRateError = rateError,
            isSavingRate = saving,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(),
    )

    fun onInitialRateInputChanged(value: String) {
        _initialRateInput.value = value
        _initialRateError.value = null
    }

    fun saveInitialExchangeRate() {
        val parsed = MoneyUtils.parseMoneyOrNull(_initialRateInput.value)
        if (parsed == null || parsed <= BigDecimal.ZERO) {
            _initialRateError.value = "Ingrese una tasa válida mayor que cero."
            return
        }
        viewModelScope.launch {
            _isSavingRate.value = true
            try {
                repository.updateExchangeRate(parsed)
                _initialRateInput.value = ""
                _initialRateError.value = null
            } catch (e: Exception) {
                _initialRateError.value = e.message ?: "Error al guardar la tasa."
            } finally {
                _isSavingRate.value = false
            }
        }
    }
}
