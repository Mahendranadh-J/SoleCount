package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ArticleColorGroup
import com.example.data.FootwearSizeEntity
import com.example.data.MonthlySummary
import com.example.data.PRESET_COLORS
import com.example.data.UK_SIZES
import com.example.ui.ArticleStockGroup
import com.example.ui.StockFilter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFloorColors

@Composable
fun StockScreen(
    summary: MonthlySummary,
    articleGroups: List<ArticleStockGroup>,
    expandedArticles: Set<String>,
    hasAnyStock: Boolean,
    searchQuery: String,
    selectedFilter: StockFilter,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (StockFilter) -> Unit,
    onToggleArticleExpanded: (String) -> Unit,
    onAddStockForArticle: (String) -> Unit,
    onScanBarcodeClick: () -> Unit,
    onSellOne: (FootwearSizeEntity) -> Unit,
    onOpenSizeActions: (FootwearSizeEntity) -> Unit,
    onLoadSampleStock: () -> Unit,
    onNavigateToAddStock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val floorColors = LocalFloorColors.current
    val hasActiveSearch = searchQuery.isNotBlank()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "summary_strip") {
                SummaryStrip(summary = summary)
            }

            item(key = "search_and_scan") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "Article, color, size, or barcode…",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search inventory"
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = floorColors.accentAmber,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stock_search_input")
                    )

                    Surface(
                        onClick = onScanBarcodeClick,
                        shape = RoundedCornerShape(14.dp),
                        color = floorColors.headerSlate,
                        contentColor = floorColors.onHeaderSlate,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("stock_scan_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = "Scan box barcode",
                                tint = floorColors.accentAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Scan",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item(key = "filter_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StockFilter.entries.forEach { filter ->
                        val selected = selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = floorColors.accentAmber.copy(alpha = 0.18f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                selectedBorderColor = floorColors.accentAmber,
                                borderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (articleGroups.isEmpty()) {
                item(key = "empty_state") {
                    EmptyStockCard(
                        hasAnyStock = hasAnyStock,
                        onLoadSampleStock = onLoadSampleStock,
                        onNavigateToAddStock = onNavigateToAddStock,
                        onClearFilters = {
                            onSearchQueryChange("")
                            onSelectFilter(StockFilter.ALL)
                        }
                    )
                }
            } else {
                items(
                    items = articleGroups,
                    key = { it.articleNumber }
                ) { articleGroup ->
                    val isExpanded = articleGroup.articleNumber in expandedArticles || hasActiveSearch
                    ArticleAccordionCard(
                        articleGroup = articleGroup,
                        isExpanded = isExpanded,
                        onToggle = { onToggleArticleExpanded(articleGroup.articleNumber) },
                        onAddClick = { onAddStockForArticle(articleGroup.articleNumber) },
                        onSellOne = onSellOne,
                        onOpenSizeActions = onOpenSizeActions
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStrip(summary: MonthlySummary) {
    val floorColors = LocalFloorColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryStatTile(
            label = "Available",
            value = summary.totalClosing.toString(),
            accentColor = floorColors.healthy,
            modifier = Modifier.weight(1f)
        )
        SummaryStatTile(
            label = "Sold",
            value = summary.totalSold.toString(),
            accentColor = floorColors.accentAmber,
            modifier = Modifier.weight(1f)
        )
        SummaryStatTile(
            label = "Repl / Ret",
            value = summary.totalReplacementsAndReturns.toString(),
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        SummaryStatTile(
            label = "Display ★",
            value = summary.totalOnDisplay.toString(),
            accentColor = floorColors.displayGold,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accentColor,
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
private fun ArticleAccordionCard(
    articleGroup: ArticleStockGroup,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onAddClick: () -> Unit,
    onSellOne: (FootwearSizeEntity) -> Unit,
    onOpenSizeActions: (FootwearSizeEntity) -> Unit
) {
    val floorColors = LocalFloorColors.current

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) floorColors.accentAmber else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 2.dp else 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Simplified header: JUST the Article Number + expand/collapse chevron
            Surface(
                onClick = onToggle,
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("article_header_${articleGroup.articleNumber}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = articleGroup.articleNumber,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        imageVector = if (isExpanded) {
                            Icons.Filled.KeyboardArrowUp
                        } else {
                            Icons.Filled.KeyboardArrowDown
                        },
                        contentDescription = if (isExpanded) {
                            "Collapse ${articleGroup.articleNumber}"
                        } else {
                            "Expand ${articleGroup.articleNumber}"
                        },
                        tint = if (isExpanded) floorColors.accentAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Dropdown showing ONLY in-stock colors and sizes + Add button underneath
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    articleGroup.colorGroups.forEach { colorGroup ->
                        InStockColorSection(
                            group = colorGroup,
                            onSellOne = onSellOne,
                            onOpenSizeActions = onOpenSizeActions
                        )
                    }

                    // Add button directly under the article dropdown details
                    OutlinedButton(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, floorColors.accentAmber),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = floorColors.accentAmber
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("article_add_btn_${articleGroup.articleNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InStockColorSection(
    group: ArticleColorGroup,
    onSellOne: (FootwearSizeEntity) -> Unit,
    onOpenSizeActions: (FootwearSizeEntity) -> Unit
) {
    val floorColors = LocalFloorColors.current
    val swatchColor = PRESET_COLORS.firstOrNull {
        it.name.equals(group.color, ignoreCase = true)
    }?.let { Color(it.swatchHex) }
    val orderedSizes = UK_SIZES.mapNotNull { uk -> group.sizesByUk[uk] }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(swatchColor ?: floorColors.accentAmber)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                Text(
                    text = group.color,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            val sizeCountLabel = if (orderedSizes.size == 1) "1 size" else "${orderedSizes.size} sizes"
            Text(
                text = "$sizeCountLabel • ${group.totalAvailable} left",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= 520.dp) 4 else 2
            val rows = orderedSizes.chunked(columns)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            SizeActionTile(
                                item = item,
                                isHighlighted = item.sizeUk in group.matchingSizes,
                                onSellOne = { onSellOne(item) },
                                onOpenActions = { onOpenSizeActions(item) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SizeActionTile(
    item: FootwearSizeEntity,
    isHighlighted: Boolean,
    onSellOne: () -> Unit,
    onOpenActions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val floorColors = LocalFloorColors.current
    val haptic = LocalHapticFeedback.current

    val containerColor = when {
        item.available == 0 -> floorColors.outOfStockContainer
        item.available == 1 -> floorColors.lowStockContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    val borderColor = when {
        isHighlighted -> floorColors.accentAmber
        item.available == 0 -> floorColors.outOfStock.copy(alpha = 0.55f)
        item.available == 1 -> floorColors.lowStock.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val qtyColor = when {
        item.available == 0 -> floorColors.outOfStock
        item.available == 1 -> floorColors.lowStock
        else -> floorColors.healthy
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (isHighlighted) 2.dp else 1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "UK ${item.sizeUk}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (item.onDisplay) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "On display",
                            tint = floorColors.displayGold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (item.barcode.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = "Barcode linked",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Text(
                    text = "${item.available}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = qtyColor
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSellOne()
                    },
                    enabled = item.available > 0,
                    shape = RoundedCornerShape(10.dp),
                    color = if (item.available > 0) {
                        floorColors.accentAmber
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (item.available > 0) {
                        floorColors.onAccentAmber
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sell_btn_${item.articleNumber}_${item.color}_${item.sizeUk}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (item.available > 0) "SELL -1" else "OUT",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = onOpenActions,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("more_btn_${item.articleNumber}_${item.color}_${item.sizeUk}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.MoreHoriz,
                            contentDescription = "Size actions for UK ${item.sizeUk}",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStockCard(
    hasAnyStock: Boolean,
    onLoadSampleStock: () -> Unit,
    onNavigateToAddStock: () -> Unit,
    onClearFilters: () -> Unit
) {
    val floorColors = LocalFloorColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = floorColors.accentAmber.copy(alpha = 0.14f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = floorColors.accentAmber,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Text(
                text = if (hasAnyStock) "No Matching Pairs In Stock" else "Your Floor Ledger Is Empty",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (hasAnyStock) {
                    "Try clearing your search or switching the active filter pill."
                } else {
                    "Load realistic sample footwear with EAN-13 barcodes to test scanning and floor actions, or add your own stock."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (hasAnyStock) {
                Button(
                    onClick = onClearFilters,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = floorColors.accentAmber,
                        contentColor = floorColors.onAccentAmber
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("clear_filters_button")
                ) {
                    Text("Show All Stock")
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onLoadSampleStock,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = floorColors.accentAmber,
                            contentColor = floorColors.onAccentAmber
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("load_sample_stock_button")
                    ) {
                        Text("Load Sample Stock")
                    }

                    OutlinedButton(
                        onClick = onNavigateToAddStock,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("empty_add_stock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Stock")
                    }
                }
            }
        }
    }
}
