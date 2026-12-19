package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PRESET_COLORS
import com.example.data.UK_SIZES
import com.example.ui.BatchEntryState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFloorColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddStockScreen(
    state: BatchEntryState,
    distinctArticles: List<String>,
    onToggleManualForm: () -> Unit,
    onScanFromAddTab: () -> Unit,
    onArticleChange: (String) -> Unit,
    onColorChange: (String) -> Unit,
    onToggleSize: (Int) -> Unit,
    onAdjustQuantity: (Int, Int) -> Unit,
    onDecrementAllSelected: () -> Unit,
    onIncrementAllSelected: () -> Unit,
    onUpdateBarcode: (Int, String) -> Unit,
    onScanBarcodeForSize: (Int) -> Unit,
    onQuickFillUk6To10: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val floorColors = LocalFloorColors.current
    var showSuggestions by remember { mutableStateOf(false) }

    val matchingSuggestions = remember(state.articleNumber, distinctArticles) {
        val q = state.articleNumber.trim().lowercase()
        if (q.isEmpty()) {
            distinctArticles.take(6)
        } else {
            distinctArticles.filter {
                it.lowercase().contains(q) && !it.equals(state.articleNumber.trim(), ignoreCase = true)
            }.take(6)
        }
    }

    val selectedSizeList = remember(state.selectedSizes) {
        state.selectedSizes.sorted()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Simple entry row: "Add Manually" + Scanner icon
            item(key = "entry_mode_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onToggleManualForm,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isManualFormOpen) {
                                floorColors.accentAmber
                            } else {
                                floorColors.headerSlate
                            },
                            contentColor = if (state.isManualFormOpen) {
                                floorColors.onAccentAmber
                            } else {
                                floorColors.onHeaderSlate
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("add_manually_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Manually",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Surface(
                        onClick = onScanFromAddTab,
                        shape = RoundedCornerShape(14.dp),
                        color = floorColors.headerSlate,
                        contentColor = floorColors.accentAmber,
                        border = BorderStroke(1.5.dp, floorColors.accentAmber.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("add_tab_scanner_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = "Scan barcode to add stock",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            // Expandable Batch / Manual Stock Entry form
            if (state.isManualFormOpen) {
                item(key = "manual_entry_header_and_bar") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Batch Stock Entry",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                OutlinedButton(
                                    onClick = onReset,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("batch_reset_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset")
                                }
                            }

                            // Progressive Live Details Bar right under "Batch Stock Entry"
                            AnimatedVisibility(
                                visible = state.hasArticle || state.hasColor || state.hasSize,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                LiveEntryDetailsBar(
                                    state = state,
                                    selectedSizeList = selectedSizeList,
                                    onDecrementAllSelected = onDecrementAllSelected,
                                    onIncrementAllSelected = onIncrementAllSelected,
                                    onAddToStock = onSave
                                )
                            }

                            if (state.pendingBarcode.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = floorColors.accentAmber.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Barcode ${state.pendingBarcode} ready — tap a size below to link it",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // 1. Article Number with autocomplete
                            ExposedDropdownMenuBox(
                                expanded = showSuggestions && matchingSuggestions.isNotEmpty(),
                                onExpandedChange = { showSuggestions = it }
                            ) {
                                OutlinedTextField(
                                    value = state.articleNumber,
                                    onValueChange = {
                                        onArticleChange(it)
                                        showSuggestions = true
                                    },
                                    label = { Text("Article Number") },
                                    placeholder = { Text("e.g. 4092") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        imeAction = ImeAction.Next
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = floorColors.accentAmber
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryEditable, true)
                                        .testTag("batch_article_input")
                                )

                                ExposedDropdownMenu(
                                    expanded = showSuggestions && matchingSuggestions.isNotEmpty(),
                                    onDismissRequest = { showSuggestions = false }
                                ) {
                                    matchingSuggestions.forEach { suggestion ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = suggestion,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontFamily = JetBrainsMonoFontFamily
                                                    )
                                                )
                                            },
                                            onClick = {
                                                onArticleChange(suggestion)
                                                showSuggestions = false
                                            }
                                        )
                                    }
                                }
                            }

                            // 2. Color selector (preset swatches + custom input)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Color",
                                    style = MaterialTheme.typography.titleSmall
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PRESET_COLORS.forEach { preset ->
                                        val selected = state.color.equals(preset.name, ignoreCase = true)
                                        Surface(
                                            onClick = { onColorChange(preset.name) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) {
                                                floorColors.accentAmber.copy(alpha = 0.18f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            border = BorderStroke(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) {
                                                    floorColors.accentAmber
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            modifier = Modifier
                                                .height(44.dp)
                                                .testTag("color_preset_${preset.name.lowercase()}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(preset.swatchHex))
                                                        .border(
                                                            1.dp,
                                                            MaterialTheme.colorScheme.outline,
                                                            CircleShape
                                                        )
                                                )
                                                Text(
                                                    text = preset.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = state.color,
                                    onValueChange = onColorChange,
                                    label = { Text("Custom or Selected Color") },
                                    placeholder = { Text("e.g. Burgundy") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = floorColors.accentAmber
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("batch_color_input")
                                )
                            }

                            // 3. Size selector chips (UK 5 – UK 12)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Select Size(s)",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Surface(
                                        onClick = onQuickFillUk6To10,
                                        shape = RoundedCornerShape(8.dp),
                                        color = floorColors.accentAmber.copy(alpha = 0.14f),
                                        modifier = Modifier.testTag("quick_fill_6_10_button")
                                    ) {
                                        Text(
                                            text = "+1 UK 6–10",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = floorColors.accentAmber,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UK_SIZES.forEach { uk ->
                                        val isSelected = uk in state.selectedSizes
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { onToggleSize(uk) },
                                            label = {
                                                Text(
                                                    text = "UK $uk",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = JetBrainsMonoFontFamily
                                                    )
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = floorColors.accentAmber.copy(alpha = 0.22f),
                                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = isSelected,
                                                selectedBorderColor = floorColors.accentAmber,
                                                borderColor = MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier
                                                .height(44.dp)
                                                .testTag("select_size_uk_$uk")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Quantity & optional barcode rows ONLY for selected sizes
                if (selectedSizeList.isNotEmpty()) {
                    items(items = selectedSizeList, key = { "selected_$it" }) { uk ->
                        val qty = state.quantities[uk] ?: 0
                        val barcode = state.barcodes[uk].orEmpty()
                        SelectedSizeQtyRow(
                            sizeUk = uk,
                            quantity = qty,
                            barcode = barcode,
                            onDecrement = { onAdjustQuantity(uk, -1) },
                            onIncrement = { onAdjustQuantity(uk, 1) },
                            onBarcodeChange = { onUpdateBarcode(uk, it) },
                            onScanBarcode = { onScanBarcodeForSize(uk) }
                        )
                    }

                    item(key = "save_batch_cta") {
                        Button(
                            onClick = onSave,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = floorColors.accentAmber,
                                contentColor = floorColors.onAccentAmber
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_batch_stock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.totalPairsToAdd > 0) {
                                    "Add +${state.totalPairsToAdd} Pairs to Stock"
                                } else {
                                    "Add to Stock"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveEntryDetailsBar(
    state: BatchEntryState,
    selectedSizeList: List<Int>,
    onDecrementAllSelected: () -> Unit,
    onIncrementAllSelected: () -> Unit,
    onAddToStock: () -> Unit
) {
    val floorColors = LocalFloorColors.current
    val resolvedColor = remember(state.color) {
        resolveColorSwatch(state.color)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = floorColors.headerSlate,
        contentColor = floorColors.onHeaderSlate,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_entry_details_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Progressive entered details (Article | Color icon only | Size(s))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state.hasArticle) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = state.articleNumber.trim(),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                if (state.hasColor) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(resolvedColor)
                            .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                            .testTag("details_bar_color_icon")
                    )
                }

                if (state.hasSize) {
                    val sizeText = if (selectedSizeList.size <= 2) {
                        selectedSizeList.joinToString(", ") { "UK $it" }
                    } else {
                        "UK ${selectedSizeList.first()}–${selectedSizeList.last()} (${selectedSizeList.size})"
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = floorColors.accentAmber.copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = sizeText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = floorColors.accentAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Row 2: Once ALL details entered -> [-] [count] [+] and "Add to Stock"
            if (state.hasAllDetails) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onDecrementAllSelected,
                            enabled = state.totalPairsToAdd > 0,
                            shape = CircleShape,
                            color = if (state.totalPairsToAdd > 0) {
                                Color.White.copy(alpha = 0.18f)
                            } else {
                                Color.White.copy(alpha = 0.08f)
                            },
                            contentColor = Color.White,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("details_bar_minus_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = "Subtract 1 from selected sizes",
                                    tint = if (state.totalPairsToAdd > 0) {
                                        Color.White
                                    } else {
                                        Color.White.copy(alpha = 0.35f)
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Text(
                            text = "${state.totalPairsToAdd}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = 32.dp)
                        )

                        Surface(
                            onClick = onIncrementAllSelected,
                            shape = CircleShape,
                            color = floorColors.accentAmber,
                            contentColor = floorColors.onAccentAmber,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("details_bar_plus_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add 1 to selected sizes",
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onAddToStock,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = floorColors.accentAmber,
                            contentColor = floorColors.onAccentAmber
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("details_bar_add_to_stock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add to Stock",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun resolveColorSwatch(colorName: String): Color {
    val clean = colorName.trim().lowercase()
    PRESET_COLORS.firstOrNull { it.name.lowercase() == clean }?.let {
        return Color(it.swatchHex)
    }
    return when {
        clean.contains("red") || clean.contains("maroon") || clean.contains("burgundy") -> Color(0xFF9E2A2B)
        clean.contains("blue") -> Color(0xFF2B5B84)
        clean.contains("green") -> Color(0xFF3A6B4C)
        clean.contains("yellow") || clean.contains("mustard") || clean.contains("gold") -> Color(0xFFD4A017)
        clean.contains("pink") -> Color(0xFFD47B92)
        clean.contains("purple") -> Color(0xFF6B4E8A)
        clean.contains("orange") || clean.contains("rust") -> Color(0xFFC85E2B)
        clean.contains("silver") -> Color(0xFFB5BDC4)
        else -> {
            // Deterministic color swatch for arbitrary custom color names
            val palette = listOf(
                Color(0xFF6D5A47),
                Color(0xFF4A6670),
                Color(0xFF8C583A),
                Color(0xFF5D6D4E),
                Color(0xFF7D626E)
            )
            palette[kotlin.math.abs(clean.hashCode()) % palette.size]
        }
    }
}

@Composable
private fun SelectedSizeQtyRow(
    sizeUk: Int,
    quantity: Int,
    barcode: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onBarcodeChange: (String) -> Unit,
    onScanBarcode: () -> Unit
) {
    val floorColors = LocalFloorColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (quantity > 0) {
            floorColors.accentAmber.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (quantity > 0) floorColors.accentAmber else MaterialTheme.colorScheme.outlineVariant
        ),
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
                Text(
                    text = "UK $sizeUk",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onDecrement,
                        enabled = quantity > 0,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("batch_minus_uk_$sizeUk")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "Decrease UK $sizeUk quantity"
                            )
                        }
                    }

                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(min = 36.dp)
                    )

                    Surface(
                        onClick = onIncrement,
                        shape = RoundedCornerShape(10.dp),
                        color = floorColors.accentAmber,
                        contentColor = floorColors.onAccentAmber,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("batch_plus_uk_$sizeUk")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Increase UK $sizeUk quantity"
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = barcode,
                    onValueChange = onBarcodeChange,
                    placeholder = { Text("Optional EAN / UPC barcode") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("batch_barcode_uk_$sizeUk")
                )

                Surface(
                    onClick = onScanBarcode,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("batch_scan_uk_$sizeUk")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "Scan barcode for UK $sizeUk",
                            tint = floorColors.accentAmber
                        )
                    }
                }
            }
        }
    }
}
