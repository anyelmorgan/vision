package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.entities.JobEntity
import com.example.data.repository.OptiVisionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrashUiState(
    val trashedJobs: List<JobEntity> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

class TrashViewModel(
    private val repository: OptiVisionRepository,
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TrashUiState> = combine(
        repository.trashedJobsFlow,
        _statusMessage,
        _errorMessage,
    ) { jobs, statusMsg, errorMsg ->
        TrashUiState(
            trashedJobs = jobs,
            statusMessage = statusMsg,
            errorMessage = errorMsg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TrashUiState(),
    )

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun restoreJob(jobId: Long) {
        viewModelScope.launch {
            try {
                repository.restoreJobFromTrash(jobId)
                _statusMessage.value = "Trabajo restaurado al listado de pendientes."
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "No se pudo restaurar el trabajo."
            }
        }
    }

    fun permanentlyDeleteJob(jobId: Long) {
        viewModelScope.launch {
            try {
                repository.permanentlyDeleteTrashedJob(jobId)
                _statusMessage.value = "Registro eliminado definitivamente."
                _errorMessage.value = null
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "No se pudo eliminar el registro."
            }
        }
    }
}
