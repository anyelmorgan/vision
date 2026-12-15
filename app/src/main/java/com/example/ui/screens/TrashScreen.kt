package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Recycling
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.database.entities.JobEntity
import com.example.ui.components.SectionCard
import com.example.ui.theme.AlertRed
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OpticalBlue
import com.example.ui.theme.OpticalBlueContainer
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.TextSecondary
import com.example.utils.DateUtils
import com.example.utils.MoneyUtils
import com.example.viewmodel.TrashUiState
import com.example.viewmodel.TrashViewModel
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    viewModel: TrashViewModel,
    uiState: TrashUiState,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var jobPendingPermanentDelete by remember { mutableStateOf<JobEntity?>(null) }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Papelera",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("trash_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyPrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                ),
                windowInsets = WindowInsets(0),
            )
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
                SectionCard(containerColor = OpticalBlueContainer.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Recycling,
                            contentDescription = null,
                            tint = OpticalBlue,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Registros de trabajos entregados. Se eliminan definitivamente después de 30 días.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NavyPrimary,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                if (uiState.trashedJobs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = TextSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "La Papelera está vacía",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(uiState.trashedJobs, key = { it.id }) { job ->
                            TrashJobCard(
                                job = job,
                                onRestore = { viewModel.restoreJob(job.id) },
                                onDeleteClick = { jobPendingPermanentDelete = job },
                            )
                        }
                    }
                }
            }
        }
    }

    jobPendingPermanentDelete?.let { job ->
        AlertDialog(
            onDismissRequest = { jobPendingPermanentDelete = null },
            title = { Text("Eliminar definitivamente") },
            text = {
                Text("¿Eliminar permanentemente el registro de ${job.clientName}? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.permanentlyDeleteJob(job.id)
                        jobPendingPermanentDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { jobPendingPermanentDelete = null }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun TrashJobCard(
    job: JobEntity,
    onRestore: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val daysLeft = job.trashedAtMillis?.let { DateUtils.daysRemainingInTrash(it) } ?: 30
    val deliveryText = job.deliveryDateMillis?.let { DateUtils.formatDate(it) } ?: "—"

    SectionCard(modifier = Modifier.testTag("trash_card_${job.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_glasses),
                contentDescription = stringResource(R.string.cd_glasses),
                tint = NavyPrimary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = job.clientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${job.clientPhone} • ${job.frameCategory.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Text(
                    text = "Entregado: $deliveryText ($daysLeft d.)",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Precio: ${MoneyUtils.formatCup(job.salePrice)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = NavyPrimary,
            )
            Text(
                text = "Ganancias: ${MoneyUtils.formatCup(job.profit)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (job.profit >= BigDecimal.ZERO) ProfitGreen else AlertRed,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onRestore,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("trash_restore_button_${job.id}"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Restaurar", fontWeight = FontWeight.SemiBold)
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("trash_delete_button_${job.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = "Eliminar definitivamente",
                    tint = AlertRed,
                )
            }
        }
    }
}
