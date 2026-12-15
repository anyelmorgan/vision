package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.entities.InventoryMovementEntity
import com.example.data.repository.OptiVisionRepository
import com.example.models.CategoryStock
import com.example.models.DailyCountInput
import com.example.models.FrameCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InventoryUiState(
    val categoryStocks: List<CategoryStock> = emptyList(),
    val movements: List<InventoryMovementEntity> = emptyList(),
    val selectedHistoryFilter: FrameCategory? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class InventoryViewModel(
    private val repository: OptiVisionRepository,
) : ViewModel() {

    private val _selectedHistoryFilter = MutableStateFlow<FrameCategory?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<InventoryUiState> = combine(
        repository.categoryStocksFlow,
        repository.inventoryMovementsFlow,
        _selectedHistoryFilter,
        _statusMessage,
        _errorMessage,
    ) { stocks, movements, filter, statusMsg, errorMsg ->
        val filteredMovements = if (filter == null) {
            movements
        } else {
            movements.filter { it.category == filter }
        }
        InventoryUiState(
            categoryStocks = stocks,
            movements = filteredMovements,
            selectedHistoryFilter = filter,
            statusMessage = statusMsg,
            errorMessage = errorMsg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InventoryUiState(),
    )

    fun setHistoryFilter(category: FrameCategory?) {
        _selectedHistoryFilter.value = category
    }

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun addStock(category: FrameCategory, quantityRaw: String, description: String) {
        val quantity = quantityRaw.trim().toIntOrNull()
        if (quantity == null || quantity <= 0) {
            _errorMessage.value = "Ingrese una cantidad entera mayor que cero."
            return
        }
        viewModelScope.launch {
            try {
                repository.addStock(category, quantity, description)
                _statusMessage.value = "Se añadieron $quantity unidades a ${category.displayName}."
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error al registrar la entrada."
            }
        }
    }

    fun submitDailyCount(inputs: Map<FrameCategory, String>) {
        val currentStocks = uiState.value.categoryStocks.associateBy { it.category }
        val parsedList = mutableListOf<DailyCountInput>()

        for (category in FrameCategory.entries) {
            val raw = inputs[category]?.trim().orEmpty()
            val systemStock = currentStocks[category]?.stock ?: 0
            val counted = if (raw.isEmpty()) systemStock else raw.toIntOrNull()
            if (counted == null || counted < 0) {
                _errorMessage.value = "Cantidad inválida para ${category.displayName}."
                return
            }
            parsedList.add(
                DailyCountInput(
                    category = category,
                    systemStock = systemStock,
                    countedStock = counted,
                )
            )
        }

        viewModelScope.launch {
            try {
                val adjustments = repository.applyDailyCount(parsedList)
                _statusMessage.value = if (adjustments == 0) {
                    "Conteo diario confirmado sin diferencias."
                } else {
                    "Conteo diario aplicado: $adjustments categoría(s) ajustada(s)."
                }
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error al aplicar el conteo diario."
            }
        }
    }
}
