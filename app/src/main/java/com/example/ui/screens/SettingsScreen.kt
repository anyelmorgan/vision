package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OnAlertRedContainer
import com.example.ui.theme.OpticalBlue
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.utils.DateUtils
import com.example.utils.MoneyUtils
import com.example.viewmodel.SettingsUiState
import com.example.viewmodel.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    uiState: SettingsUiState,
    onOpenTrash: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showRateHistoryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(context.contentResolver, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.prepareBackupImport(context.contentResolver, uri)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ajustes",
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    StatusBadge(
                        text = "100% Offline",
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyPrimary,
                    titleContentColor = Color.White,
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Tipo de Cambio del USD
                item {
                    SectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AttachMoney,
                                contentDescription = null,
                                tint = OpticalBlue,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Tipo de Cambio del USD",
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val currentRateText = uiState.settings.exchangeRate?.let {
                            "Tasa actual: ${MoneyUtils.formatCup(it)}"
                        } ?: "Tasa actual: Sin configurar"
                        Text(
                            text = currentRateText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (uiState.settings.exchangeRate == null) WarningAmber else TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = uiState.exchangeRateInput,
                                onValueChange = viewModel::onExchangeRateChanged,
                                label = { Text("Tasa (CUP)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_exchange_rate_input"),
                            )
                            Button(
                                onClick = viewModel::saveExchangeRate,
                                enabled = !uiState.isBusy,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("settings_save_rate_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("Guardar")
                            }
                        }
                    }
                }

                // Precios Base (USD)
                item {
                    SectionCard {
                        Text(
                            text = "Precios Base (USD)",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Solo afectan a trabajos nuevos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = uiState.metalPriceInput,
                                onValueChange = viewModel::onMetalPriceChanged,
                                label = { Text("Metal (USD)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_metal_price_input"),
                            )
                            OutlinedTextField(
                                value = uiState.plasticPriceInput,
                                onValueChange = viewModel::onPlasticPriceChanged,
                                label = { Text("Pasta (USD)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_plastic_price_input"),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = viewModel::saveBasePrices,
                            enabled = !uiState.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_save_prices_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Guardar")
                        }
                    }
                }

                // Clean action rows matching reference
                item {
                    SectionCard {
                        SettingsActionRow(
                            icon = Icons.Outlined.History,
                            title = "Historial de Cambios",
                            subtitle = "${uiState.exchangeHistory.size} registro(s)",
                            onClick = { showRateHistoryDialog = true },
                            testTag = "settings_history_row",
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SettingsActionRow(
                            icon = Icons.Outlined.Upload,
                            title = "Exportar Base de Datos",
                            subtitle = "Guardar copia JSON en el dispositivo",
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportLauncher.launch("optivision_respaldo_$stamp.json")
                            },
                            testTag = "settings_export_backup_button",
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        SettingsActionRow(
                            icon = Icons.Outlined.Download,
                            title = "Importar Base de Datos",
                            subtitle = "Restaurar desde un archivo JSON",
                            onClick = {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            testTag = "settings_import_backup_button",
                        )
                    }
                }

                // Papelera highlighted row
                item {
                    SectionCard(
                        containerColor = AlertRedContainer.copy(alpha = 0.5f),
                        borderColor = AlertRed.copy(alpha = 0.35f),
                        modifier = Modifier
                            .clickable(onClick = onOpenTrash)
                            .testTag("settings_open_trash_card"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Papelera",
                                    tint = AlertRed,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Papelera",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnAlertRedContainer,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusBadge(
                                    text = "${uiState.trashCount}",
                                    containerColor = AlertRed,
                                    contentColor = Color.White,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = AlertRed,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRateHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showRateHistoryDialog = false },
            title = { Text("Historial de cambios") },
            text = {
                if (uiState.exchangeHistory.isEmpty()) {
                    Text("Aún no se han registrado cambios de tasa.")
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.exchangeHistory.forEachIndexed { index, entry ->
                            if (index > 0) HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = DateUtils.formatDateTime(entry.dateMillis),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = MoneyUtils.formatCup(entry.rate),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRateHistoryDialog = false }) {
                    Text("Cerrar")
                }
            },
        )
    }

    if (uiState.pendingImportJson != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelPendingImport,
            title = { Text("Confirmar importación") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "La copia de seguridad es válida y reemplazará los datos actuales de la aplicación. ¿Desea continuar?"
                    )
                    uiState.pendingImportSummary?.let { summary ->
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = NavyPrimary,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmPendingImport,
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                ) {
                    Text("Reemplazar datos")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelPendingImport) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NavyPrimary,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextSecondary,
        )
    }
}
