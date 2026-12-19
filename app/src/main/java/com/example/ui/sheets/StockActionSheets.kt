package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FootwearSizeEntity
import com.example.data.UK_SIZES
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFloorColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StockActionBottomSheet(
    item: FootwearSizeEntity,
    replacementOptions: List<FootwearSizeEntity>,
    onDismiss: () -> Unit,
    onSellOne: () -> Unit,
    onExchangeSize: (FootwearSizeEntity) -> Unit,
    onCustomerReturn: () -> Unit,
    onQuickInward: () -> Unit,
    onMarkDamaged: () -> Unit,
    onToggleDisplay: () -> Unit,
    onScanBarcodeForSize: () -> Unit,
    onUpdateBarcodeManually: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val floorColors = LocalFloorColors.current
    var showBarcodeEditor by remember(item.articleNumber, item.color, item.sizeUk) {
        mutableStateOf(false)
    }
    var editedBarcode by remember(item.barcode) { mutableStateOf(item.barcode) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.articleNumber} • ${item.color}",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Size UK ${item.sizeUk}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = floorColors.accentAmber
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        item.available == 0 -> floorColors.outOfStockContainer
                        item.available == 1 -> floorColors.lowStockContainer
                        else -> floorColors.healthyContainer
                    }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "${item.available}",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = when {
                                item.available == 0 -> floorColors.outOfStock
                                item.available == 1 -> floorColors.lowStock
                                else -> floorColors.healthy
                            }
                        )
                        Text(
                            text = "LEFT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Linked EAN/UPC Barcode row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Linked EAN / UPC Barcode",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = item.barcode.ifBlank { "Not linked yet" },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = if (item.barcode.isBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(
                                onClick = { showBarcodeEditor = !showBarcodeEditor },
                                modifier = Modifier.testTag("sheet_edit_barcode_button")
                            ) {
                                Text(if (showBarcodeEditor) "Cancel" else "Edit")
                            }
                            FilledTonalButton(
                                onClick = onScanBarcodeForSize,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("sheet_scan_barcode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = "Scan barcode for this size",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan")
                            }
                        }
                    }

                    if (showBarcodeEditor) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = editedBarcode,
                                onValueChange = { editedBarcode = it },
                                placeholder = { Text("Enter EAN/UPC digits") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sheet_barcode_input")
                            )
                            Button(
                                onClick = {
                                    onUpdateBarcodeManually(editedBarcode.trim())
                                    showBarcodeEditor = false
                                },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("sheet_save_barcode_button")
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            }

            // Stock Breakdown Grid
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Monthly Stock Breakdown",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BreakdownCell("Opening", item.opening, Modifier.weight(1f))
                    BreakdownCell("Inward +", item.inward, Modifier.weight(1f))
                    BreakdownCell("Sold -", item.sold, Modifier.weight(1f))
                    BreakdownCell("Return +", item.returned, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BreakdownCell("Repl In +", item.exchangedIn, Modifier.weight(1f))
                    BreakdownCell("Repl Out -", item.exchangedOut, Modifier.weight(1f))
                    BreakdownCell("Damaged -", item.damaged, Modifier.weight(1f))
                    BreakdownCell(
                        "Display",
                        if (item.onDisplay) 1 else 0,
                        Modifier.weight(1f),
                        overrideText = if (item.onDisplay) "★ YES" else "NO"
                    )
                }
            }

            HorizontalDivider()

            // Quick Sell CTA inside sheet as well (handy right after scanning!)
            Button(
                onClick = onSellOne,
                enabled = item.available > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = floorColors.accentAmber,
                    contentColor = floorColors.onAccentAmber
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sheet_sell_button")
            ) {
                Text(
                    text = if (item.available > 0) "SELL 1 PAIR (-1)" else "OUT OF STOCK",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            // 1. Size Replacement / Customer Exchange
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = null,
                            tint = floorColors.accentAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Size Replacement / Customer Exchange",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    Text(
                        text = "Returns UK ${item.sizeUk} (+1 Repl. In) and gives out replacement size (-1 Repl. Out):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (replacementOptions.isEmpty()) {
                        Text(
                            text = "No other sizes of ${item.articleNumber} (${item.color}) are currently in stock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = floorColors.outOfStock
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            replacementOptions.forEach { target ->
                                OutlinedButton(
                                    onClick = { onExchangeSize(target) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("exchange_to_uk_${target.sizeUk}")
                                ) {
                                    Text(
                                        text = "Swap → UK ${target.sizeUk} (${target.available})",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2..5 Floor Action Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCustomerReturn,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("sheet_return_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AssignmentReturn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Return (+1)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onQuickInward,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("sheet_inward_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Inward (+1)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onMarkDamaged,
                    enabled = item.available > 0,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = floorColors.outOfStock
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("sheet_damaged_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReportProblem,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Damaged (-1)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                FilledTonalButton(
                    onClick = onToggleDisplay,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (item.onDisplay) {
                            floorColors.lowStockContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (item.onDisplay) {
                            floorColors.displayGold
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("sheet_display_toggle_button")
                ) {
                    Icon(
                        imageVector = if (item.onDisplay) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (item.onDisplay) "On Display ★" else "Set Display",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BreakdownCell(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    overrideText: String? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = overrideText ?: value.toString(),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun UnmappedBarcodeDialog(
    barcode: String,
    allSizes: List<FootwearSizeEntity>,
    onDismiss: () -> Unit,
    onLinkToExisting: (FootwearSizeEntity) -> Unit,
    onStartAddStockWithSize: (Int) -> Unit
) {
    val floorColors = LocalFloorColors.current
    var filterText by remember { mutableStateOf("") }
    val candidates = remember(allSizes, filterText) {
        val q = filterText.trim().lowercase()
        if (q.isEmpty()) {
            allSizes.take(24)
        } else {
            allSizes.filter {
                it.articleNumber.lowercase().contains(q) ||
                    it.color.lowercase().contains(q) ||
                    "uk ${it.sizeUk}".contains(q) ||
                    it.sizeUk.toString() == q
            }.take(24)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Barcode Not Mapped Yet")
                Text(
                    text = barcode,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = floorColors.accentAmber
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Add this EAN/UPC to a new stock entry or link it to an existing size:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Quick Add Stock (choose UK size):",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UK_SIZES.forEach { uk ->
                        FilledTonalButton(
                            onClick = { onStartAddStockWithSize(uk) },
                            modifier = Modifier.height(42.dp)
                        ) {
                            Text("UK $uk")
                        }
                    }
                }

                if (allSizes.isNotEmpty()) {
                    HorizontalDivider()
                    OutlinedTextField(
                        value = filterText,
                        onValueChange = { filterText = it },
                        placeholder = { Text("Filter existing sizes (e.g. 4092 Olive)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(
                            items = candidates,
                            key = { "${it.articleNumber}_${it.color}_${it.sizeUk}" }
                        ) { item ->
                            Surface(
                                onClick = { onLinkToExisting(item) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.articleNumber} • ${item.color} • UK ${item.sizeUk}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Link",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = floorColors.accentAmber
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun MultiMatchBarcodeDialog(
    candidates: List<FootwearSizeEntity>,
    onDismiss: () -> Unit,
    onSelect: (FootwearSizeEntity) -> Unit
) {
    val floorColors = LocalFloorColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Matching Size") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = candidates,
                    key = { "${it.articleNumber}_${it.color}_${it.sizeUk}" }
                ) { item ->
                    Surface(
                        onClick = { onSelect(item) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${item.articleNumber} • ${item.color}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "UK ${item.sizeUk} (${item.available} left)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelLarge,
                                color = floorColors.accentAmber
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
