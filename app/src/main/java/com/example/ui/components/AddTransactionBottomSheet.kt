package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.CategoryEntity
import com.example.data.model.CurrencyCode
import com.example.data.model.TransactionType
import com.example.ui.theme.CardSurfaceWhite
import com.example.ui.theme.ExpenseSoftBg
import com.example.ui.theme.ExpenseTerracotta
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.IncomeSoftBg
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyLightContainer
import com.example.ui.theme.SoftSurfaceVariant
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TextSecondaryGray
import com.example.util.CurrencyUtils

/**
 * Hoja inferior (ModalBottomSheet) minimalista para añadir un ingreso o gasto.
 * Incluye teclado numérico integrado, selector de tipo, chips de categoría editables,
 * nota opcional y botón de guardado con efecto ripple.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionBottomSheet(
    initialDisplayCurrency: CurrencyCode,
    usdToCupRate: Double,
    incomeCategories: List<CategoryEntity>,
    expenseCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSaveTransaction: (
        type: TransactionType,
        category: String,
        amount: Double,
        currency: CurrencyCode,
        note: String
    ) -> Unit,
    onAddCategory: (name: String, type: TransactionType) -> Unit,
    onRenameCategory: (CategoryEntity, String) -> Unit,
    onDeleteCustomCategory: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var inputCurrency by remember { mutableStateOf(initialDisplayCurrency) }
    var amountString by remember { mutableStateOf("0") }
    var noteText by remember { mutableStateOf("") }
    var showManageCategoriesDialog by remember { mutableStateOf(false) }

    val activeCategories = if (selectedType == TransactionType.INCOME) {
        incomeCategories
    } else {
        expenseCategories
    }
    var selectedCategory by remember {
        mutableStateOf(
            activeCategories.firstOrNull()?.name ?: if (selectedType == TransactionType.INCOME) "Salario" else "Alimentos"
        )
    }

    LaunchedEffect(selectedType, activeCategories) {
        if (activeCategories.none { it.name == selectedCategory }) {
            selectedCategory = activeCategories.firstOrNull()?.name
                ?: if (selectedType == TransactionType.INCOME) "Salario" else "Alimentos"
        }
    }

    val numericAmount = amountString.toDoubleOrNull() ?: 0.0
    val isSaveEnabled = numericAmount > 0.0 && selectedCategory.isNotBlank()

    // Vista previa en la moneda contraria usando la tasa TRMI vigente
    val secondaryCurrency = if (inputCurrency == CurrencyCode.CUP) CurrencyCode.USD else CurrencyCode.CUP
    val convertedCupCentavos = CurrencyUtils.convertInputToCupCentavos(
        inputAmount = numericAmount,
        inputCurrency = inputCurrency,
        usdToCupRate = usdToCupRate
    )
    val previewConvertedText = CurrencyUtils.formatCupCentavos(
        amountCupCentavos = convertedCupCentavos,
        displayCurrency = secondaryCurrency,
        usdToCupRate = usdToCupRate
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurfaceWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("add_transaction_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Título y selector de tipo (Ingreso / Gasto)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nuevo movimiento",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TypeSegmentedSelector(
                    selectedType = selectedType,
                    onSelectType = { selectedType = it }
                )
            }

            // 2. Display del monto + selector de moneda de entrada (CUP / USD)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = SoftSurfaceVariant,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (inputCurrency == CurrencyCode.USD) "$$amountString" else amountString,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedType == TransactionType.INCOME) IncomeEmerald else NavyDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("amount_display")
                        )

                        CurrencyToggleSwitch(
                            selectedCurrency = inputCurrency,
                            onSelectCurrency = { inputCurrency = it }
                        )
                    }

                    Text(
                        text = "Equivalente: ≈ $previewConvertedText",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryGray
                    )
                }
            }

            // 3. Selector de Categoría (Chips seleccionables + botón de edición)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Categoría",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = { showManageCategoriesDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("manage_categories_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar categorías",
                            modifier = Modifier.size(15.dp),
                            tint = NavyDeep
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = "Editar",
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyDeep
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeCategories.forEach { cat ->
                        val isSelected = selectedCategory == cat.name
                        val visual = resolveCategoryVisual(cat.name, selectedType)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat.name },
                            label = {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.Check else visual.icon,
                                    contentDescription = cat.name,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyDeep,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = SoftSurfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            // 4. Campo de nota opcional
            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 60) noteText = it },
                label = { Text("Nota opcional (ej. Panadería, Cemento)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NavyDeep,
                    unfocusedBorderColor = SubtleBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_input")
            )

            // 5. Teclado numérico integrado
            IntegratedNumericKeypad(
                onKeyPress = { key ->
                    amountString = applyKeypadInput(amountString, key)
                },
                onBackspace = {
                    amountString = if (amountString.length <= 1) "0" else amountString.dropLast(1)
                }
            )

            // 6. Botón de guardado con efecto ripple sutil
            Button(
                onClick = {
                    if (isSaveEnabled) {
                        onSaveTransaction(
                            selectedType,
                            selectedCategory,
                            numericAmount,
                            inputCurrency,
                            noteText
                        )
                    }
                },
                enabled = isSaveEnabled,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyDeep,
                    contentColor = Color.White,
                    disabledContainerColor = SoftSurfaceVariant,
                    disabledContentColor = TextSecondaryGray
                ),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_transaction_button")
            ) {
                Text(
                    text = "Guardar movimiento",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showManageCategoriesDialog) {
        ManageCategoriesDialog(
            type = selectedType,
            categories = activeCategories,
            onDismiss = { showManageCategoriesDialog = false },
            onAddCategory = { name -> onAddCategory(name, selectedType) },
            onRenameCategory = onRenameCategory,
            onDeleteCustomCategory = onDeleteCustomCategory
        )
    }
}

@Composable
private fun TypeSegmentedSelector(
    selectedType: TransactionType,
    onSelectType: (TransactionType) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SoftSurfaceVariant,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Row(modifier = Modifier.padding(3.dp)) {
            TransactionType.entries.forEach { type ->
                val isSelected = selectedType == type
                val bgColor by animateColorAsState(
                    targetValue = when {
                        !isSelected -> Color.Transparent
                        type == TransactionType.INCOME -> IncomeEmerald
                        else -> ExpenseTerracotta
                    },
                    label = "typeBg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else TextSecondaryGray,
                    label = "typeText"
                )

                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(bgColor)
                        .clickable { onSelectType(type) }
                        .padding(horizontal = 14.dp)
                        .testTag("type_toggle_${type.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun IntegratedNumericKeypad(
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", "BACK")
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowKeys.forEach { key ->
                    val interactionSource = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true, color = NavyDeep)
                            ) {
                                if (key == "BACK") onBackspace() else onKeyPress(key)
                            }
                            .testTag("keypad_${key.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = SoftSurfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (key == "BACK") {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = stringResource(R.string.cd_backspace),
                                    tint = NavyDeep,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NavyDeep
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageCategoriesDialog(
    type: TransactionType,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onAddCategory: (String) -> Unit,
    onRenameCategory: (CategoryEntity, String) -> Unit,
    onDeleteCustomCategory: (Long) -> Unit
) {
    var newCategoryName by remember { mutableStateOf("") }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var editingName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Categorías de ${type.label}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { if (it.length <= 24) newCategoryName = it },
                        label = { Text("Nueva categoría") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (newCategoryName.isNotBlank()) {
                                onAddCategory(newCategoryName)
                                newCategoryName = ""
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .background(NavyLightContainer, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Agregar categoría",
                            tint = NavyDeep
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        if (editingCategory?.id == cat.id) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = editingName,
                                    onValueChange = { if (it.length <= 24) editingName = it },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        onRenameCategory(cat, editingName)
                                        editingCategory = null
                                    }
                                ) {
                                    Text("OK")
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SoftSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingCategory = cat
                                                editingName = cat.name
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Renombrar ${cat.name}",
                                                modifier = Modifier.size(16.dp),
                                                tint = NavyDeep
                                            )
                                        }
                                        if (!cat.isDefault) {
                                            IconButton(
                                                onClick = { onDeleteCustomCategory(cat.id) },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Eliminar ${cat.name}",
                                                    modifier = Modifier.size(16.dp),
                                                    tint = ExpenseTerracotta
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Listo", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

internal fun applyKeypadInput(current: String, key: String): String {
    if (key == ".") {
        if (current.contains(".")) return current
        return if (current.isEmpty()) "0." else "$current."
    }
    if (current == "0") {
        return key
    }
    val dotIndex = current.indexOf('.')
    if (dotIndex != -1 && current.length - dotIndex > 2) {
        return current
    }
    if (current.length >= 10) return current
    return current + key
}
