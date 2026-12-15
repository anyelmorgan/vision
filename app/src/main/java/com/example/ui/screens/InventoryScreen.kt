package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.database.entities.InventoryMovementEntity
import com.example.models.CategoryStock
import com.example.models.FrameCategory
import com.example.models.MovementType
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OnAlertRedContainer
import com.example.ui.theme.OnProfitGreenContainer
import com.example.ui.theme.OpticalBlue
import com.example.ui.theme.ProfitGreen
import com.example.ui.theme.ProfitGreenContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.utils.DateUtils
import com.example.viewmodel.InventoryUiState
import com.example.viewmodel.InventoryViewModel

private enum class InventoryTab {
    STOCK,
    HISTORY,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    viewModel: InventoryViewModel,
    uiState: InventoryUiState,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(InventoryTab.STOCK) }
    var showAddStockDialog by remember { mutableStateOf(false) }
    var addStockDefaultCategory by remember { mutableStateOf(FrameCategory.HOMBRE_PASTA) }
    var showDailyCountDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Inventario",
                        fontWeight = FontWeight.Bold,
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showDailyCountDialog = true },
                        modifier = Modifier.testTag("inventory_daily_count_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FactCheck,
                            contentDescription = "Conteo diario",
                        )
                    }
                    IconButton(
                        onClick = {
                            selectedTab = if (selectedTab == InventoryTab.STOCK) {
                                InventoryTab.HISTORY
                            } else {
                                InventoryTab.STOCK
                            }
                        },
                        modifier = Modifier.testTag("inventory_toggle_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "Historial de movimientos",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyPrimary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White,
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
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = selectedTab == InventoryTab.STOCK,
                        onClick = { selectedTab = InventoryTab.STOCK },
                        label = { Text("Existencias") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimary,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.testTag("inventory_tab_stock"),
                    )
                    FilterChip(
                        selected = selectedTab == InventoryTab.HISTORY,
                        onClick = { selectedTab = InventoryTab.HISTORY },
                        label = { Text("Historial") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimary,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.testTag("inventory_tab_history"),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { showDailyCountDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FactCheck,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Conteo", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                when (selectedTab) {
                    InventoryTab.STOCK -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(uiState.categoryStocks.chunked(2)) { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowItems.forEach { item ->
                                        InventoryGridCard(
                                            item = item,
                                            onClick = {
                                                addStockDefaultCategory = item.category
                                                showAddStockDialog = true
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { showAddStockDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .height(50.dp)
                                .testTag("inventory_add_stock_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyPrimary,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Añadir Stock", fontWeight = FontWeight.Bold)
                        }
                    }

                    InventoryTab.HISTORY -> {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            item {
                                FilterChip(
                                    selected = uiState.selectedHistoryFilter == null,
                                    onClick = { viewModel.setHistoryFilter(null) },
                                    label = { Text("Todas") },
                                )
                            }
                            items(FrameCategory.entries) { cat ->
                                FilterChip(
                                    selected = uiState.selectedHistoryFilter == cat,
                                    onClick = { viewModel.setHistoryFilter(cat) },
                                    label = { Text(cat.displayName) },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        if (uiState.movements.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "No hay movimientos registrados",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextSecondary,
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(uiState.movements, key = { it.id }) { movement ->
                                    MovementCard(movement = movement)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddStockDialog) {
        AddStockDialog(
            initialCategory = addStockDefaultCategory,
            onDismiss = { showAddStockDialog = false },
            onConfirm = { cat, qty, desc ->
                viewModel.addStock(cat, qty, desc)
                showAddStockDialog = false
            },
        )
    }

    if (showDailyCountDialog) {
        DailyCountDialog(
            stocks = uiState.categoryStocks,
            onDismiss = { showDailyCountDialog = false },
            onConfirm = { countsMap ->
                viewModel.submitDailyCount(countsMap)
                showDailyCountDialog = false
            },
        )
    }
}

@Composable
private fun InventoryGridCard(
    item: CategoryStock,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val parts = item.category.displayName.split(" - ")
    val line1 = parts.getOrElse(0) { item.category.displayName }
    val line2 = parts.getOrElse(1) { "" }

    SectionCard(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("inventory_card_${item.category.name}"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_glasses),
                contentDescription = stringResource(R.string.cd_glasses),
                tint = NavyPrimary,
                modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$line1\n$line2",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "${item.stock}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.width(6.dp))
                if (item.isLowStock) {
                    Icon(
                        imageVector = Icons.Outlined.Warning,
                        contentDescription = "Stock bajo",
                        tint = AlertRed,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(ProfitGreen),
                    )
                }
            }
            if (item.isLowStock) {
                Spacer(modifier = Modifier.height(6.dp))
                StatusBadge(
                    text = "Stock bajo",
                    containerColor = AlertRedContainer,
                    contentColor = OnAlertRedContainer,
                )
            }
        }
    }
}

@Composable
private fun MovementCard(movement: InventoryMovementEntity) {
    val isEntry = movement.type == MovementType.ENTRADA
    val badgeBg = if (isEntry) ProfitGreenContainer else AlertRedContainer
    val badgeFg = if (isEntry) OnProfitGreenContainer else OnAlertRedContainer
    val sign = if (isEntry) "+" else "-"

    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movement.category.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = DateUtils.formatDateTime(movement.dateMillis),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(
                    text = movement.type.displayName,
                    containerColor = badgeBg,
                    contentColor = badgeFg,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$sign${movement.quantity}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (isEntry) ProfitGreen else AlertRed,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (!movement.description.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = movement.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddStockDialog(
    initialCategory: FrameCategory,
    onDismiss: () -> Unit,
    onConfirm: (FrameCategory, String, String) -> Unit,
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var quantity by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir stock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                ) {
                    OutlinedTextField(
                        value = selectedCategory.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Categoría") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        FrameCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName) },
                                onClick = {
                                    selectedCategory = cat
                                    expanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Cantidad *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_stock_quantity_input"),
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    placeholder = { Text("Ej: Compra de mercancía") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedCategory, quantity, description) },
                modifier = Modifier.testTag("confirm_add_stock_button"),
            ) {
                Text("Confirmar entrada")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}

@Composable
private fun DailyCountDialog(
    stocks: List<CategoryStock>,
    onDismiss: () -> Unit,
    onConfirm: (Map<FrameCategory, String>) -> Unit,
) {
    val countInputs = remember(stocks) {
        mutableStateMapOf<FrameCategory, String>().apply {
            stocks.forEach { put(it.category, it.stock.toString()) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Conteo diario físico") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Introduzca la cantidad física real contada por categoría. Si hay diferencias, se registrará un movimiento de ajuste.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                HorizontalDivider()

                stocks.forEach { item ->
                    val raw = countInputs[item.category] ?: item.stock.toString()
                    val parsed = raw.trim().toIntOrNull()
                    val diff = if (parsed != null) parsed - item.stock else null

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.category.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Sistema: ${item.stock}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OpticalBlue,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = raw,
                                onValueChange = { countInputs[item.category] = it },
                                label = { Text("Conteo real") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("daily_count_input_${item.category.name}"),
                            )
                            if (diff != null) {
                                val diffText = when {
                                    diff > 0 -> "+$diff"
                                    diff < 0 -> "$diff"
                                    else -> "0"
                                }
                                StatusBadge(
                                    text = diffText,
                                    containerColor = when {
                                        diff > 0 -> ProfitGreenContainer
                                        diff < 0 -> AlertRedContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = when {
                                        diff > 0 -> OnProfitGreenContainer
                                        diff < 0 -> OnAlertRedContainer
                                        else -> TextSecondary
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(countInputs.toMap()) },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                modifier = Modifier.testTag("confirm_daily_count_button"),
            ) {
                Text("Confirmar ajustes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}
