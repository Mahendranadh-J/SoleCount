package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.sp
import com.example.data.PRESET_COLORS
import com.example.data.StagedStockItem
import com.example.data.UK_SIZES
import com.example.ui.StagingState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFloorColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStockScreen(
    state: StagingState,
    distinctArticles: List<String>,
    distinctSizes: List<Int>,
    distinctColors: List<String>,
    isBusy: Boolean,
    onScanFromAddTab: () -> Unit,
    onDraftArticleChange: (String) -> Unit,
    onDraftSizeChange: (String) -> Unit,
    onDraftColorChange: (String) -> Unit,
    onClearDraftBarcode: () -> Unit,
    onAddDraftEntry: () -> Unit,
    onAdjustStagedQuantity: (String, Int) -> Unit,
    onRemoveStagedItem: (String) -> Unit,
    onCommitStagedToStock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val floorColors = LocalFloorColors.current
    var showArticleSuggestions by remember { mutableStateOf(false) }
    var showSizeMenu by remember { mutableStateOf(false) }
    var showColorMenu by remember { mutableStateOf(false) }

    val articleSuggestions = remember(state.draftArticle, distinctArticles) {
        val q = state.draftArticle.trim().lowercase()
        if (q.isEmpty()) {
            distinctArticles.take(6)
        } else {
            distinctArticles.filter {
                it.lowercase().contains(q) && !it.equals(state.draftArticle.trim(), ignoreCase = true)
            }.take(6)
        }
    }

    val sizeOptions = remember(distinctSizes) {
        if (distinctSizes.isNotEmpty()) {
            (distinctSizes + UK_SIZES).distinct().sorted()
        } else {
            UK_SIZES
        }
    }

    val filteredSizeOptions = remember(state.draftSizeText, sizeOptions) {
        val q = state.draftSizeText.trim().uppercase().removePrefix("UK").trim()
        if (q.isEmpty() || sizeOptions.any { it.toString() == q }) {
            sizeOptions
        } else {
            sizeOptions.filter { it.toString().contains(q) }
        }
    }

    val colorOptions = remember(distinctColors) {
        val presetNames = PRESET_COLORS.map { it.name }
        (distinctColors + presetNames).distinctBy { it.lowercase() }
    }

    val filteredColorOptions = remember(state.draftColor, colorOptions) {
        val q = state.draftColor.trim().lowercase()
        if (q.isEmpty() || colorOptions.any { it.equals(q, ignoreCase = true) }) {
            colorOptions
        } else {
            colorOptions.filter { it.lowercase().contains(q) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // --- TOP SECTION: TEMPORARY STOCK LIST (Staging Area) ---
            item(key = "staging_card_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add Stock",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "TEMPORARY STOCK LIST • Draft entries",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = floorColors.accentAmber
                        )
                    }

                    Surface(
                        onClick = onScanFromAddTab,
                        shape = RoundedCornerShape(12.dp),
                        color = floorColors.headerSlate,
                        contentColor = floorColors.accentAmber,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("add_tab_scanner_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = "Scan barcode to stage stock",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            if (state.entries.isEmpty()) {
                item(key = "staging_empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "No draft entries yet. Enter article, size & colour below or scan a barcode.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = state.entries,
                    key = { it.id }
                ) { entry ->
                    StagedEntryRow(
                        entry = entry,
                        onDecrement = { onAdjustStagedQuantity(entry.id, -1) },
                        onIncrement = { onAdjustStagedQuantity(entry.id, 1) },
                        onRemove = { onRemoveStagedItem(entry.id) }
                    )
                }
            }

            // Summary Totals & Prominent ADD TO STOCK Button
            item(key = "staging_totals_and_commit") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Total unique entries",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${state.totalUniqueEntries}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Total quantity",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${state.totalQuantity}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = floorColors.accentAmber
                                )
                            }
                        }

                        Button(
                            onClick = onCommitStagedToStock,
                            enabled = state.entries.isNotEmpty() && !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = floorColors.accentAmber,
                                contentColor = floorColors.onAccentAmber
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("commit_add_to_stock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ADD TO STOCK",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            )
                        }
                    }
                }
            }

            // --- BOTTOM SECTION: Manual Stock Entry ---
            item(key = "manual_stock_entry_section") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Manual stock entry",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Add a new item to the temporary list.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (state.draftBarcode.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = floorColors.accentAmber.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.QrCode2,
                                            contentDescription = null,
                                            tint = floorColors.accentAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Barcode: ${state.draftBarcode}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    IconButton(
                                        onClick = onClearDraftBarcode,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear scanned barcode",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // 1. Article Number with Autocomplete
                        ExposedDropdownMenuBox(
                            expanded = showArticleSuggestions && articleSuggestions.isNotEmpty(),
                            onExpandedChange = { showArticleSuggestions = it }
                        ) {
                            OutlinedTextField(
                                value = state.draftArticle,
                                onValueChange = {
                                    onDraftArticleChange(it)
                                    showArticleSuggestions = true
                                },
                                label = { Text("Article Number") },
                                placeholder = { Text("Search or enter article number…") },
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
                                    .testTag("draft_article_input")
                            )

                            ExposedDropdownMenu(
                                expanded = showArticleSuggestions && articleSuggestions.isNotEmpty(),
                                onDismissRequest = { showArticleSuggestions = false }
                            ) {
                                articleSuggestions.forEach { suggestion ->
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
                                            onDraftArticleChange(suggestion)
                                            showArticleSuggestions = false
                                        }
                                    )
                                }
                            }
                        }

                        // 2. Size (Editable dropdown: select from list or enter manually)
                        ExposedDropdownMenuBox(
                            expanded = showSizeMenu && filteredSizeOptions.isNotEmpty(),
                            onExpandedChange = { showSizeMenu = it }
                        ) {
                            OutlinedTextField(
                                value = state.draftSizeText,
                                onValueChange = {
                                    onDraftSizeChange(it)
                                    showSizeMenu = true
                                },
                                label = { Text("Size") },
                                placeholder = { Text("Select or type size (e.g. 9)") },
                                singleLine = true,
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                        expanded = showSizeMenu && filteredSizeOptions.isNotEmpty()
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = floorColors.accentAmber
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryEditable, true)
                                    .testTag("draft_size_input")
                            )

                            ExposedDropdownMenu(
                                expanded = showSizeMenu && filteredSizeOptions.isNotEmpty(),
                                onDismissRequest = { showSizeMenu = false }
                            ) {
                                filteredSizeOptions.forEach { size ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "UK $size",
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontFamily = JetBrainsMonoFontFamily
                                                )
                                            )
                                        },
                                        onClick = {
                                            onDraftSizeChange(size.toString())
                                            showSizeMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        // 3. Colour (Editable dropdown: select from list or enter manually)
                        ExposedDropdownMenuBox(
                            expanded = showColorMenu && filteredColorOptions.isNotEmpty(),
                            onExpandedChange = { showColorMenu = it }
                        ) {
                            OutlinedTextField(
                                value = state.draftColor,
                                onValueChange = {
                                    onDraftColorChange(it)
                                    showColorMenu = true
                                },
                                label = { Text("Colour") },
                                placeholder = { Text("Select or type colour") },
                                singleLine = true,
                                leadingIcon = if (state.draftColor.isNotBlank()) {
                                    {
                                        val selectedSwatch = remember(state.draftColor) {
                                            resolveColorSwatch(state.draftColor)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(selectedSwatch)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        )
                                    }
                                } else {
                                    null
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                        expanded = showColorMenu && filteredColorOptions.isNotEmpty()
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { onAddDraftEntry() }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = floorColors.accentAmber
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryEditable, true)
                                    .testTag("draft_color_input")
                            )

                            ExposedDropdownMenu(
                                expanded = showColorMenu && filteredColorOptions.isNotEmpty(),
                                onDismissRequest = { showColorMenu = false }
                            ) {
                                filteredColorOptions.forEach { colorName ->
                                    val swatch = remember(colorName) { resolveColorSwatch(colorName) }
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch)
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = colorName,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        },
                                        onClick = {
                                            onDraftColorChange(colorName)
                                            showColorMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        if (state.validationError != null) {
                            Text(
                                text = state.validationError,
                                style = MaterialTheme.typography.bodySmall,
                                color = floorColors.outOfStock
                            )
                        }

                        OutlinedButton(
                            onClick = onAddDraftEntry,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, floorColors.headerSlate),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = floorColors.headerSlate,
                                contentColor = floorColors.onHeaderSlate
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("add_entry_to_staging_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = floorColors.accentAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Add entry",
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
private fun StagedEntryRow(
    entry: StagedStockItem,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onRemove: () -> Unit
) {
    val floorColors = LocalFloorColors.current
    val swatch = remember(entry.color) { resolveColorSwatch(entry.color) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staged_row_${entry.articleNumber}_${entry.color}_${entry.sizeUk}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Article Number | Size · Colour
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = entry.articleNumber,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.barcode.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = "Barcode attached",
                            tint = floorColors.accentAmber,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "UK ${entry.sizeUk}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = floorColors.accentAmber
                    )
                    Text(
                        text = "·",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    Text(
                        text = entry.color,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Actions: [-] [Qty] [+] [Trash]
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = onDecrement,
                    enabled = entry.quantity > 1,
                    shape = RoundedCornerShape(8.dp),
                    color = if (entry.quantity > 1) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("staged_minus_${entry.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Decrease quantity",
                            tint = if (entry.quantity > 1) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = "${entry.quantity}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 26.dp)
                )

                Surface(
                    onClick = onIncrement,
                    shape = RoundedCornerShape(8.dp),
                    color = floorColors.accentAmber,
                    contentColor = floorColors.onAccentAmber,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("staged_plus_${entry.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Increase quantity",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("staged_delete_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Remove entry",
                        tint = floorColors.outOfStock,
                        modifier = Modifier.size(20.dp)
                    )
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
