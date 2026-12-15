package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.database.entities.JobEntity
import com.example.models.JobStatus
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OnNavyContainer
import com.example.ui.theme.OnProfitGreenContainer
import com.example.ui.theme.OnWarningAmberContainer
import com.example.ui.theme.ProfitGreenContainer
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmberContainer
import com.example.utils.DateUtils
import com.example.utils.MoneyUtils
import com.example.viewmodel.JobsUiState
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobsScreen(
    uiState: JobsUiState,
    onSearchQueryChanged: (String) -> Unit,
    onFilterChanged: (JobStatus) -> Unit,
    onNewJobClick: () -> Unit,
    onJobClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Trabajos",
                        fontWeight = FontWeight.Bold,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyPrimary,
                    titleContentColor = Color.White,
                ),
                windowInsets = WindowInsets(0),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewJobClick,
                containerColor = NavyPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("jobs_fab_new_job"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Nuevo trabajo",
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    placeholder = { Text("Buscar por nombre o teléfono") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Buscar",
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChanged("") }) {
                                Icon(
                                    imageVector = Icons.Outlined.Clear,
                                    contentDescription = "Limpiar búsqueda",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jobs_search_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilterChip(
                        selected = uiState.selectedFilter == JobStatus.PENDIENTE,
                        onClick = { onFilterChanged(JobStatus.PENDIENTE) },
                        label = { Text("Pendientes") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimary,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.testTag("filter_pending_chip"),
                    )
                    FilterChip(
                        selected = uiState.selectedFilter == JobStatus.ENTREGADO,
                        onClick = { onFilterChanged(JobStatus.ENTREGADO) },
                        label = { Text("Entregados") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimary,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.testTag("filter_delivered_chip"),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (uiState.jobs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Outlined.Assignment,
                                contentDescription = null,
                                tint = TextSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (uiState.selectedFilter == JobStatus.PENDIENTE) {
                                    "No hay trabajos pendientes"
                                } else {
                                    "No hay trabajos entregados"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 88.dp, top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(uiState.jobs, key = { it.id }) { job ->
                            JobListCard(
                                job = job,
                                onClick = { onJobClick(job.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JobListCard(
    job: JobEntity,
    onClick: () -> Unit,
) {
    val isPending = job.status == JobStatus.PENDIENTE
    val hasDebt = job.pendingDebt > BigDecimal.ZERO

    SectionCard(
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("job_card_${job.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = job.clientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${job.clientPhone} • Entrada: ${DateUtils.formatDate(job.entryDateMillis)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusBadge(
                text = job.status.displayName,
                containerColor = if (isPending) NavyContainer else ProfitGreenContainer,
                contentColor = if (isPending) OnNavyContainer else OnProfitGreenContainer,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = job.frameCategory.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "Venta: ${MoneyUtils.formatCup(job.salePrice)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = NavyPrimary,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (job.indication.name == "OTROS" && job.otherIndicationText.isNotBlank()) {
                    "Indicación: ${job.otherIndicationText}"
                } else {
                    "Indicación: ${job.indication.displayName}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            StatusBadge(
                text = if (hasDebt) "Deuda: ${MoneyUtils.formatCup(job.pendingDebt)}" else "Pagado",
                containerColor = if (hasDebt) WarningAmberContainer else ProfitGreenContainer,
                contentColor = if (hasDebt) OnWarningAmberContainer else OnProfitGreenContainer,
            )
        }
    }
}
