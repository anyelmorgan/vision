package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.entities.JobEntity
import com.example.data.repository.OptiVisionRepository
import com.example.models.JobStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.math.BigDecimal

data class JobsUiState(
    val jobs: List<JobEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: JobStatus = JobStatus.PENDIENTE,
    val isExchangeRateConfigured: Boolean = false,
)

class JobsViewModel(
    repository: OptiVisionRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(JobStatus.PENDIENTE)

    val uiState: StateFlow<JobsUiState> = combine(
        repository.allJobsFlow,
        repository.settingsFlow,
        _searchQuery,
        _selectedFilter,
    ) { allJobs, settings, query, filter ->
        val normalizedQuery = query.trim().lowercase()
        val filtered = allJobs
            .filter { job -> job.status == filter }
            .filter { job ->
                if (normalizedQuery.isEmpty()) {
                    true
                } else {
                    job.clientName.lowercase().contains(normalizedQuery) ||
                        job.clientPhone.lowercase().contains(normalizedQuery)
                }
            }
        JobsUiState(
            jobs = filtered,
            searchQuery = query,
            selectedFilter = filter,
            isExchangeRateConfigured = settings.exchangeRate != null && settings.exchangeRate > BigDecimal.ZERO,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = JobsUiState(),
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onFilterChanged(status: JobStatus) {
        _selectedFilter.value = status
    }
}
