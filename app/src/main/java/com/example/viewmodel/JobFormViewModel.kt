package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.entities.AppSettingsEntity
import com.example.data.database.entities.JobEntity
import com.example.data.repository.JobDraft
import com.example.data.repository.OptiVisionRepository
import com.example.models.CategoryStock
import com.example.models.FrameCategory
import com.example.models.FrameMaterial
import com.example.models.JobStatus
import com.example.models.LensIndication
import com.example.utils.MoneyUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class JobFormUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = true,
    val isReadOnly: Boolean = false,
    val jobId: Long? = null,
    val jobStatus: JobStatus = JobStatus.PENDIENTE,
    val deliveryDateMillis: Long? = null,
    val clientName: String = "",
    val clientPhone: String = "",
    val entryDateMillis: Long = System.currentTimeMillis(),
    val workshopDateMillis: Long = System.currentTimeMillis(),
    val selectedCategory: FrameCategory = FrameCategory.HOMBRE_PASTA,
    val selectedIndication: LensIndication = LensIndication.LEJOS,
    val otherIndicationText: String = "",
    val frameCostInput: String = "0.00",
    val lensCostInput: String = "0.00",
    val cuttingCostInput: String = "0.00",
    val amountPaidInput: String = "0.00",
    val appliedExchangeRate: BigDecimal? = null,
    val basePriceUsd: BigDecimal = BigDecimal("17.00"),
    val calculatedSalePrice: BigDecimal = BigDecimal.ZERO,
    val calculatedInvestment: BigDecimal = BigDecimal.ZERO,
    val calculatedPendingDebt: BigDecimal = BigDecimal.ZERO,
    val calculatedProfit: BigDecimal = BigDecimal.ZERO,
    val categoryStocks: List<CategoryStock> = emptyList(),
    val selectedCategoryStock: Int = 0,
    val originalCategory: FrameCategory? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val navigateBack: Boolean = false,
)

class JobFormViewModel(
    private val repository: OptiVisionRepository,
    private val editingJobId: Long?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(JobFormUiState(isEditMode = editingJobId != null && editingJobId > 0))
    val uiState: StateFlow<JobFormUiState> = _uiState.asStateFlow()

    private var loadedJob: JobEntity? = null
    private var latestSettings: AppSettingsEntity = AppSettingsEntity()
    private var latestStocks: List<CategoryStock> = emptyList()

    init {
        viewModelScope.launch {
            if (editingJobId != null && editingJobId > 0) {
                val job = repository.getJobById(editingJobId)
                loadedJob = job
                if (job != null) {
                    _uiState.update { state ->
                        state.copy(
                            isEditMode = true,
                            isLoading = false,
                            isReadOnly = job.status == JobStatus.ENTREGADO || job.trashedAtMillis != null,
                            jobId = job.id,
                            jobStatus = job.status,
                            deliveryDateMillis = job.deliveryDateMillis,
                            clientName = job.clientName,
                            clientPhone = job.clientPhone,
                            entryDateMillis = job.entryDateMillis,
                            workshopDateMillis = job.workshopDateMillis,
                            selectedCategory = job.frameCategory,
                            originalCategory = job.frameCategory,
                            selectedIndication = job.indication,
                            otherIndicationText = job.otherIndicationText,
                            frameCostInput = MoneyUtils.scaleMoney(job.frameCost).toPlainString(),
                            lensCostInput = MoneyUtils.scaleMoney(job.lensCost).toPlainString(),
                            cuttingCostInput = MoneyUtils.scaleMoney(job.cuttingAndMountingCost).toPlainString(),
                            amountPaidInput = MoneyUtils.scaleMoney(job.amountPaid).toPlainString(),
                            appliedExchangeRate = job.appliedExchangeRate,
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "No se encontró el trabajo solicitado.",
                        )
                    }
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }

            combine(repository.settingsFlow, repository.categoryStocksFlow) { settings, stocks ->
                settings to stocks
            }.collect { (settings, stocks) ->
                latestSettings = settings
                latestStocks = stocks
                recalculateState()
            }
        }
    }

    fun onClientNameChanged(value: String) {
        _uiState.update { it.copy(clientName = value, errorMessage = null) }
    }

    fun onClientPhoneChanged(value: String) {
        _uiState.update { it.copy(clientPhone = value, errorMessage = null) }
    }

    fun onEntryDateChanged(millis: Long) {
        _uiState.update { it.copy(entryDateMillis = millis, errorMessage = null) }
    }

    fun onWorkshopDateChanged(millis: Long) {
        _uiState.update { it.copy(workshopDateMillis = millis, errorMessage = null) }
    }

    fun onCategorySelected(category: FrameCategory) {
        _uiState.update { it.copy(selectedCategory = category, errorMessage = null) }
        recalculateState()
    }

    fun onIndicationSelected(indication: LensIndication) {
        _uiState.update { it.copy(selectedIndication = indication, errorMessage = null) }
    }

    fun onOtherIndicationChanged(value: String) {
        _uiState.update { it.copy(otherIndicationText = value, errorMessage = null) }
    }

    fun onFrameCostChanged(value: String) {
        _uiState.update { it.copy(frameCostInput = value, errorMessage = null) }
        recalculateState()
    }

    fun onLensCostChanged(value: String) {
        _uiState.update { it.copy(lensCostInput = value, errorMessage = null) }
        recalculateState()
    }

    fun onCuttingCostChanged(value: String) {
        _uiState.update { it.copy(cuttingCostInput = value, errorMessage = null) }
        recalculateState()
    }

    fun onAmountPaidChanged(value: String) {
        _uiState.update { it.copy(amountPaidInput = value, errorMessage = null) }
        recalculateState()
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun recalculateState() {
        _uiState.update { state ->
            val baseUsd = when (state.selectedCategory.material) {
                FrameMaterial.METAL -> latestSettings.metalBasePriceUsd
                FrameMaterial.PASTA -> latestSettings.plasticBasePriceUsd
            }

            val existing = loadedJob
            val effectiveRate = existing?.appliedExchangeRate ?: latestSettings.exchangeRate

            val salePrice = when {
                existing != null && state.selectedCategory.material == existing.frameCategory.material ->
                    existing.salePrice
                effectiveRate != null && effectiveRate > BigDecimal.ZERO ->
                    MoneyUtils.calculateSalePrice(baseUsd, effectiveRate)
                else -> BigDecimal.ZERO.setScale(2)
            }

            val frameCost = MoneyUtils.parseMoneyOrZero(state.frameCostInput) ?: BigDecimal.ZERO
            val lensCost = MoneyUtils.parseMoneyOrZero(state.lensCostInput) ?: BigDecimal.ZERO
            val cuttingCost = MoneyUtils.parseMoneyOrZero(state.cuttingCostInput) ?: BigDecimal.ZERO
            val amountPaid = MoneyUtils.parseMoneyOrZero(state.amountPaidInput) ?: BigDecimal.ZERO

            val investment = MoneyUtils.calculateInvestment(frameCost, lensCost, cuttingCost)
            val pendingDebt = MoneyUtils.calculatePendingDebt(salePrice, amountPaid)
            val profit = MoneyUtils.calculateProfit(salePrice, investment)

            val stockForSelected = latestStocks
                .firstOrNull { it.category == state.selectedCategory }
                ?.stock ?: 0

            state.copy(
                appliedExchangeRate = effectiveRate,
                basePriceUsd = baseUsd,
                calculatedSalePrice = salePrice,
                calculatedInvestment = investment,
                calculatedPendingDebt = pendingDebt,
                calculatedProfit = profit,
                categoryStocks = latestStocks,
                selectedCategoryStock = stockForSelected,
            )
        }
    }

    fun saveJob() {
        val state = _uiState.value
        if (state.isSaving || state.isReadOnly) return

        val clientName = state.clientName.trim()
        val clientPhone = state.clientPhone.trim()
        if (clientName.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Ingrese el nombre completo del cliente.") }
            return
        }
        if (clientPhone.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Ingrese el teléfono del cliente.") }
            return
        }
        if (state.selectedIndication == LensIndication.OTROS && state.otherIndicationText.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Especifique la indicación en el campo Otros.") }
            return
        }

        val frameCost = MoneyUtils.parseMoneyOrZero(state.frameCostInput)
        val lensCost = MoneyUtils.parseMoneyOrZero(state.lensCostInput)
        val cuttingCost = MoneyUtils.parseMoneyOrZero(state.cuttingCostInput)
        val amountPaid = MoneyUtils.parseMoneyOrZero(state.amountPaidInput)

        if (frameCost == null || lensCost == null || cuttingCost == null || amountPaid == null) {
            _uiState.update { it.copy(errorMessage = "Verifique que todos los importes tengan un formato numérico válido.") }
            return
        }
        if (frameCost < BigDecimal.ZERO || lensCost < BigDecimal.ZERO || cuttingCost < BigDecimal.ZERO || amountPaid < BigDecimal.ZERO) {
            _uiState.update { it.copy(errorMessage = "Los importes no pueden ser negativos.") }
            return
        }

        val draft = JobDraft(
            clientName = clientName,
            clientPhone = clientPhone,
            entryDateMillis = state.entryDateMillis,
            workshopDateMillis = state.workshopDateMillis,
            frameCategory = state.selectedCategory,
            indication = state.selectedIndication,
            otherIndicationText = state.otherIndicationText,
            frameCost = frameCost,
            lensCost = lensCost,
            cuttingAndMountingCost = cuttingCost,
            amountPaid = amountPaid,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val id = state.jobId
                if (state.isEditMode && id != null) {
                    repository.updatePendingJob(id, draft)
                } else {
                    repository.createJob(draft)
                }
                _uiState.update { it.copy(isSaving = false, navigateBack = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.message ?: "No se pudo guardar el trabajo.",
                    )
                }
            }
        }
    }

    fun markAsDelivered() {
        val jobId = _uiState.value.jobId ?: return
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                repository.markJobAsDelivered(jobId)
                _uiState.update { it.copy(isSaving = false, navigateBack = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.message ?: "No se pudo marcar como entregado.",
                    )
                }
            }
        }
    }

    fun deletePendingJob() {
        val jobId = _uiState.value.jobId ?: return
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                repository.deletePendingJob(jobId)
                _uiState.update { it.copy(isSaving = false, navigateBack = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = e.message ?: "No se pudo eliminar el trabajo.",
                    )
                }
            }
        }
    }
}
