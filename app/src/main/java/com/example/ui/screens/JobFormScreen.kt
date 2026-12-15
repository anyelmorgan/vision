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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.models.FrameCategory
import com.example.models.LensIndication
import com.example.ui.components.DatePickerField
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OnAlertRedContainer
import com.example.ui.theme.OnProfitGreenContainer
import com.example.ui.theme.OpticalBlue
import com.example.ui.theme.OpticalBlueContainer
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenContainer
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.utils.DateUtils
import com.example.utils.MoneyUtils
import com.example.viewmodel.JobFormUiState
import com.example.viewmodel.JobFormViewModel
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobFormScreen(
    viewModel: JobFormViewModel,
    uiState: JobFormUiState,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(uiState.navigateBack) {
        if (uiState.navigateBack) {
            onNavigateBack()
        }
    }

    var showDeliverDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var indicationMenuExpanded by remember { mutableStateOf(false) }

    val screenTitle = when {
        uiState.isReadOnly -> "Detalle de Trabajo"
        uiState.isEditMode -> "Editar Trabajo"
        else -> "Nuevo Trabajo"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = screenTitle,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("job_form_back_button"),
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
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = NavyPrimary)
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (uiState.isReadOnly) {
                    item {
                        SectionCard(
                            containerColor = ProfitGreenContainer,
                            borderColor = ProfitGreen,
                        ) {
                            Text(
                                text = "Trabajo entregado (en Papelera)",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnProfitGreenContainer,
                            )
                            val deliveredDate = uiState.deliveryDateMillis?.let { DateUtils.formatDateTime(it) } ?: "—"
                            Text(
                                text = "Fecha de entrega: $deliveredDate. Puede restaurarlo desde Ajustes > Papelera.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnProfitGreenContainer,
                            )
                        }
                    }
                }

                if (uiState.appliedExchangeRate == null || uiState.appliedExchangeRate <= BigDecimal.ZERO) {
                    item {
                        SectionCard(
                            containerColor = AlertRedContainer,
                            borderColor = AlertRed,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = AlertRed,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Configure primero la tasa de cambio del dólar en Inicio o Ajustes para calcular el precio de venta.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnAlertRedContainer,
                                )
                            }
                        }
                    }
                }

                // Block 1: Datos del Cliente
                item {
                    SectionCard {
                        Text(
                            text = "Datos del Cliente",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = uiState.clientName,
                            onValueChange = viewModel::onClientNameChanged,
                            label = { Text("Nombre completo *") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Person, contentDescription = null, tint = NavyPrimary)
                            },
                            enabled = !uiState.isReadOnly,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("job_client_name_input"),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = uiState.clientPhone,
                            onValueChange = viewModel::onClientPhoneChanged,
                            label = { Text("Teléfono *") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Phone, contentDescription = null, tint = NavyPrimary)
                            },
                            enabled = !uiState.isReadOnly,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("job_client_phone_input"),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            DatePickerField(
                                label = "Fecha de Entrada",
                                dateMillis = uiState.entryDateMillis,
                                enabled = !uiState.isReadOnly,
                                onDateSelected = viewModel::onEntryDateChanged,
                                modifier = Modifier.weight(1f),
                            )
                            DatePickerField(
                                label = "Fecha de Taller",
                                dateMillis = uiState.workshopDateMillis,
                                enabled = !uiState.isReadOnly,
                                onDateSelected = viewModel::onWorkshopDateChanged,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Block 2: Armadura e Indicación + Precio de Venta
                item {
                    SectionCard {
                        Text(
                            text = "Armadura e Indicación",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        ExposedDropdownMenuBox(
                            expanded = categoryMenuExpanded && !uiState.isReadOnly,
                            onExpandedChange = {
                                if (!uiState.isReadOnly) categoryMenuExpanded = !categoryMenuExpanded
                            },
                        ) {
                            OutlinedTextField(
                                value = "${uiState.selectedCategory.displayName} (${uiState.selectedCategoryStock} u.)",
                                onValueChange = {},
                                readOnly = true,
                                enabled = !uiState.isReadOnly,
                                label = { Text("Tipo de Armadura") },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_glasses),
                                        contentDescription = null,
                                        tint = NavyPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .testTag("job_category_selector"),
                            )
                            ExposedDropdownMenu(
                                expanded = categoryMenuExpanded && !uiState.isReadOnly,
                                onDismissRequest = { categoryMenuExpanded = false },
                            ) {
                                FrameCategory.entries.forEach { category ->
                                    val stock = uiState.categoryStocks.firstOrNull { it.category == category }?.stock ?: 0
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(category.displayName)
                                                Text(
                                                    text = "$stock u.",
                                                    color = if (stock <= 0) AlertRed else ProfitGreen,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.onCategorySelected(category)
                                            categoryMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        val needsStockCheck = !uiState.isEditMode || uiState.selectedCategory != uiState.originalCategory
                        if (!uiState.isReadOnly && needsStockCheck && uiState.selectedCategoryStock < 1) {
                            Spacer(modifier = Modifier.height(6.dp))
                            StatusBadge(
                                text = "Sin stock disponible en esta categoría",
                                containerColor = AlertRedContainer,
                                contentColor = OnAlertRedContainer,
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        ExposedDropdownMenuBox(
                            expanded = indicationMenuExpanded && !uiState.isReadOnly,
                            onExpandedChange = {
                                if (!uiState.isReadOnly) indicationMenuExpanded = !indicationMenuExpanded
                            },
                        ) {
                            OutlinedTextField(
                                value = uiState.selectedIndication.displayName,
                                onValueChange = {},
                                readOnly = true,
                                enabled = !uiState.isReadOnly,
                                label = { Text("Indicación") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Visibility, contentDescription = null, tint = NavyPrimary)
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = indicationMenuExpanded)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .testTag("job_indication_selector"),
                            )
                            ExposedDropdownMenu(
                                expanded = indicationMenuExpanded && !uiState.isReadOnly,
                                onDismissRequest = { indicationMenuExpanded = false },
                            ) {
                                LensIndication.entries.forEach { indication ->
                                    DropdownMenuItem(
                                        text = { Text(indication.displayName) },
                                        onClick = {
                                            viewModel.onIndicationSelected(indication)
                                            indicationMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        if (uiState.selectedIndication == LensIndication.OTROS) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = uiState.otherIndicationText,
                                onValueChange = viewModel::onOtherIndicationChanged,
                                label = { Text("Otros (especificar) *") },
                                placeholder = { Text("Ej: Trabajo en oficina") },
                                enabled = !uiState.isReadOnly,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("job_other_indication_input"),
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Highlighted Venta Price Box matching reference
                        SectionCard(
                            containerColor = OpticalBlueContainer.copy(alpha = 0.6f),
                            borderColor = OpticalBlue.copy(alpha = 0.35f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Precio de Venta (${uiState.selectedCategory.material.displayName}):",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NavyPrimary,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val rateLabel = uiState.appliedExchangeRate?.let {
                                        "× ${MoneyUtils.formatAmount(it)} CUP"
                                    } ?: "(sin tasa)"
                                    Text(
                                        text = "$ ${MoneyUtils.formatAmount(uiState.basePriceUsd)} USD $rateLabel → $ ${MoneyUtils.formatCup(uiState.calculatedSalePrice)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NavyPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "Cálculo automático",
                                    tint = OpticalBlue,
                                )
                            }
                        }
                    }
                }

                // Block 3: Costos y Pagos
                item {
                    SectionCard {
                        Text(
                            text = "Costos y Pago",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        MoneyInputField(
                            label = "Costo Armadura (CUP)",
                            value = uiState.frameCostInput,
                            onValueChange = viewModel::onFrameCostChanged,
                            enabled = !uiState.isReadOnly,
                            testTag = "job_frame_cost_input",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        MoneyInputField(
                            label = "Costo Lente (CUP)",
                            value = uiState.lensCostInput,
                            onValueChange = viewModel::onLensCostChanged,
                            enabled = !uiState.isReadOnly,
                            testTag = "job_lens_cost_input",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        MoneyInputField(
                            label = "Costo Corte/Monta (CUP)",
                            value = uiState.cuttingCostInput,
                            onValueChange = viewModel::onCuttingCostChanged,
                            enabled = !uiState.isReadOnly,
                            testTag = "job_cutting_cost_input",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        MoneyInputField(
                            label = "Monto Pagado (CUP)",
                            value = uiState.amountPaidInput,
                            onValueChange = viewModel::onAmountPaidChanged,
                            enabled = !uiState.isReadOnly,
                            testTag = "job_amount_paid_input",
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(10.dp))

                        val debtColor = if (uiState.calculatedPendingDebt > BigDecimal.ZERO) WarningAmber else ProfitGreen
                        val profitColor = if (uiState.calculatedProfit >= BigDecimal.ZERO) ProfitGreen else AlertRed

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Inversión: ${MoneyUtils.formatCup(uiState.calculatedInvestment)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Ganancias: ${MoneyUtils.formatCup(uiState.calculatedProfit)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = profitColor,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Deuda pendiente: ${MoneyUtils.formatCup(uiState.calculatedPendingDebt)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = debtColor,
                        )
                    }
                }

                if (uiState.errorMessage != null) {
                    item {
                        SectionCard(
                            containerColor = AlertRedContainer,
                            borderColor = AlertRed,
                        ) {
                            Text(
                                text = uiState.errorMessage,
                                color = OnAlertRedContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                if (!uiState.isReadOnly) {
                    item {
                        Button(
                            onClick = viewModel::saveJob,
                            enabled = !uiState.isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("job_save_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Outlined.Save, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.isEditMode) "Guardar Cambios" else "Guardar Trabajo",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (uiState.isEditMode) {
                        item {
                            Button(
                                onClick = { showDeliverDialog = true },
                                enabled = !uiState.isSaving,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ProfitGreen,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("job_mark_delivered_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "MARCAR COMO ENTREGADO",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        item {
                            OutlinedButton(
                                onClick = { showDeleteDialog = true },
                                enabled = !uiState.isSaving,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("job_delete_pending_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Eliminar trabajo pendiente")
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    if (showDeliverDialog) {
        AlertDialog(
            onDismissRequest = { showDeliverDialog = false },
            title = { Text("Confirmar entrega") },
            text = {
                Text("¿Marcar este trabajo como entregado? Pasará a la Papelera y dejará de mostrarse en pendientes. El inventario no se volverá a descontar.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeliverDialog = false
                        viewModel.markAsDelivered()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProfitGreen),
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeliverDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar trabajo pendiente") },
            text = {
                Text("¿Está seguro de eliminar este trabajo pendiente? Se devolverá 1 unidad de ${uiState.selectedCategory.displayName} al inventario.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deletePendingJob()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun MoneyInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    testTag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    )
}
