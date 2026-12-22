package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.SkuEntity
import com.example.data.model.CountingMode
import com.example.data.model.StoreDepartment
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SafetyAmber

@Composable
fun CustomSkuDialog(
    existingSku: SkuEntity?,
    onSave: (
        existingSku: SkuEntity?,
        name: String,
        department: StoreDepartment,
        bulkUnitName: String,
        retailUnitName: String,
        unitsPerBulk: Int,
        costPriceNaira: Double,
        sellingPriceNaira: Double,
        marginPercentFloor: Double,
        reorderPoint: Int,
        initialStock: Int,
        countingMode: CountingMode
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(existingSku) { mutableStateOf(existingSku?.name ?: "") }
    var selectedDept by remember(existingSku) {
        mutableStateOf(
            StoreDepartment.entries.firstOrNull {
                it.label.equals(existingSku?.category, ignoreCase = true)
            } ?: StoreDepartment.GENERAL_PROVISIONS
        )
    }
    var deptMenuOpen by remember { mutableStateOf(false) }

    var bulkUnit by remember(existingSku) { mutableStateOf(existingSku?.bulkUnitName ?: "Carton") }
    var retailUnit by remember(existingSku) { mutableStateOf(existingSku?.retailUnitName ?: "Piece") }
    var unitsPerBulkText by remember(existingSku) { mutableStateOf((existingSku?.unitsPerBulk ?: 12).toString()) }
    var costText by remember(existingSku) { mutableStateOf(existingSku?.costPriceNaira?.toInt()?.toString() ?: "4500") }
    var sellText by remember(existingSku) { mutableStateOf(existingSku?.sellingPriceNaira?.toInt()?.toString() ?: "5400") }
    var marginText by remember(existingSku) { mutableStateOf(existingSku?.marginPercentFloor?.toInt()?.toString() ?: "15") }
    var reorderText by remember(existingSku) { mutableStateOf((existingSku?.reorderPoint ?: 10).toString()) }
    var initialStockText by remember(existingSku) { mutableStateOf((existingSku?.currentBookStock ?: 25).toString()) }

    var countingMode by remember(existingSku) {
        mutableStateOf(CountingMode.fromLabel(existingSku?.countingMode))
    }
    var modeMenuOpen by remember { mutableStateOf(false) }
    var allowBelowCost by remember(existingSku) { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Text(if (existingSku == null) "Add Custom Store Item" else "Edit Item Settings")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(160)
                        errorMessage = null
                    },
                    label = { Text("Item Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_sku_name_input")
                )

                Box {
                    OutlinedButton(
                        onClick = { deptMenuOpen = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Dept: ${selectedDept.label}",
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = deptMenuOpen, onDismissRequest = { deptMenuOpen = false }) {
                        StoreDepartment.entries.forEach { dept ->
                            DropdownMenuItem(
                                text = { Text(dept.label) },
                                onClick = {
                                    selectedDept = dept
                                    deptMenuOpen = false
                                }
                            )
                        }
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { modeMenuOpen = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Counting Mode: ${countingMode.label}",
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = modeMenuOpen, onDismissRequest = { modeMenuOpen = false }) {
                        CountingMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.label) },
                                onClick = {
                                    countingMode = mode
                                    modeMenuOpen = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bulkUnit,
                        onValueChange = {
                            bulkUnit = it.take(40)
                            errorMessage = null
                        },
                        label = { Text("Bulk Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = retailUnit,
                        onValueChange = {
                            retailUnit = it.take(40)
                            errorMessage = null
                        },
                        label = { Text("Retail Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitsPerBulkText,
                        onValueChange = {
                            unitsPerBulkText = it.filter(Char::isDigit).take(6)
                            errorMessage = null
                        },
                        label = { Text("Units / Bulk") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = marginText,
                        onValueChange = {
                            marginText = it.filter(Char::isDigit).take(2)
                            errorMessage = null
                        },
                        label = { Text("Margin Floor %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = {
                            costText = it.filter(Char::isDigit).take(10)
                            errorMessage = null
                        },
                        label = { Text("Cost (₦)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sellText,
                        onValueChange = {
                            sellText = it.filter(Char::isDigit).take(10)
                            errorMessage = null
                        },
                        label = { Text("Sell Price (₦)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                val parsedCostPreview = costText.toDoubleOrNull()
                val parsedSellPreview = sellText.toDoubleOrNull()
                if (parsedCostPreview != null && parsedSellPreview != null && parsedSellPreview < parsedCostPreview) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = allowBelowCost,
                            onCheckedChange = {
                                allowBelowCost = it
                                errorMessage = null
                            }
                        )
                        Text(
                            text = "Confirm selling price is intentionally below cost",
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonAlert
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reorderText,
                        onValueChange = {
                            reorderText = it.filter(Char::isDigit).take(6)
                            errorMessage = null
                        },
                        label = { Text("Reorder Pt") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (existingSku == null) {
                        OutlinedTextField(
                            value = initialStockText,
                            onValueChange = {
                                initialStockText = it.filter(Char::isDigit).take(6)
                                errorMessage = null
                            },
                            label = { Text("Opening Stock") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAlert
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanBulk = bulkUnit.trim()
                    val cleanRetail = retailUnit.trim()
                    val parsedUnitsPerBulk = unitsPerBulkText.toIntOrNull()
                    val parsedCost = costText.toDoubleOrNull()
                    val parsedSell = sellText.toDoubleOrNull()
                    val parsedMargin = marginText.toDoubleOrNull()
                    val parsedReorder = reorderText.toIntOrNull()
                    val parsedInitialStock = if (existingSku == null) initialStockText.toIntOrNull() else existingSku.currentBookStock

                    when {
                        cleanName.isBlank() -> errorMessage = "Enter an item name."
                        cleanBulk.isBlank() || cleanRetail.isBlank() -> errorMessage = "Enter both bulk and retail unit names."
                        parsedUnitsPerBulk == null || parsedUnitsPerBulk !in 1..10_000 -> errorMessage = "Units per bulk must be 1 to 10,000."
                        parsedCost == null || !parsedCost.isFinite() || parsedCost <= 0.0 -> errorMessage = "Enter a valid positive cost price."
                        parsedSell == null || !parsedSell.isFinite() || parsedSell <= 0.0 -> errorMessage = "Enter a valid positive selling price."
                        parsedMargin == null || parsedMargin !in 1.0..80.0 -> errorMessage = "Margin floor must be between 1% and 80%."
                        parsedReorder == null || parsedReorder < 0 -> errorMessage = "Reorder point cannot be negative."
                        parsedInitialStock == null || parsedInitialStock < 0 -> errorMessage = "Opening stock cannot be negative."
                        parsedSell < parsedCost && !allowBelowCost -> errorMessage = "Confirm below-cost selling price or adjust price."
                        else -> {
                            onSave(
                                existingSku,
                                cleanName,
                                selectedDept,
                                cleanBulk,
                                cleanRetail,
                                parsedUnitsPerBulk,
                                parsedCost,
                                parsedSell,
                                parsedMargin,
                                parsedReorder,
                                parsedInitialStock,
                                countingMode
                            )
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyAmber,
                    contentColor = PureWhite
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_custom_sku_button")
            ) {
                Text(if (existingSku == null) "Add Item" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
