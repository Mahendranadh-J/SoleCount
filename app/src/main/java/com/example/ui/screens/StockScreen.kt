package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Inventory2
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
import androidx.compose.ui.unit.sp
import com.example.data.FootwearSizeEntity
import com.example.data.MonthlySummary
import com.example.data.PRESET_COLORS
import com.example.ui.ArticleStockGroup
import com.example.ui.StockFilter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFloorColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StockScreen(
    summary: MonthlySummary,
    articleGroups: List<ArticleStockGroup>,
    selectedArticleNumber: String?,
    hasAnyStock: Boolean,
    searchQuery: String,
    selectedFilter: StockFilter,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (StockFilter) -> Unit,
    onSelectArticle: (String?) -> Unit,
    onAddStockForArticle: (String) -> Unit,
    onScanBarcodeClick: () -> Unit,
    onSellOne: (FootwearSizeEntity) -> Unit,
    onReturnOne: (FootwearSizeEntity) -> Unit,
    onOpenSizeActions: (FootwearSizeEntity) -> Unit,
    onLoadSampleStock: () -> Unit,
    onNavigateToAddStock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val floorColors = LocalFloorColors.current
    val selectedGroup = articleGroups.firstOrNull { it.articleNumber == selectedArticleNumber }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStrip(summary = summary)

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

            if (articleGroups.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 80.dp)
                ) {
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
                AnimatedContent(
                    targetState = selectedGroup,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "article_nav_transition",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { activeGroup ->
                    if (activeGroup == null) {
                        // Initial Home Page: Individual rectangular auto-width boxes in a flexible grid
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 96.dp, top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "ARTICLES",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                articleGroups.forEach { group ->
                                    ArticleNumberBox(
                                        articleNumber = group.articleNumber,
                                        onClick = { onSelectArticle(group.articleNumber) }
                                    )
                                }
                            }
                        }
                    } else {
                        // After clicking an article: Left vertical sidebar + Right structured details table
                        ArticleSplitBrowser(
                            articleGroups = articleGroups,
                            selectedGroup = activeGroup,
                            onSelectArticle = { onSelectArticle(it) },
                            onBackToGrid = { onSelectArticle(null) },
                            onAddStockForArticle = { onAddStockForArticle(activeGroup.articleNumber) },
                            onSellOne = onSellOne,
                            onReturnOne = onReturnOne,
                            onOpenSizeActions = onOpenSizeActions,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleNumberBox(
    articleNumber: String,
    onClick: () -> Unit
) {
    val floorColors = LocalFloorColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier
            .height(52.dp)
            .testTag("article_box_$articleNumber")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            Text(
                text = articleNumber,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun ArticleSplitBrowser(
    articleGroups: List<ArticleStockGroup>,
    selectedGroup: ArticleStockGroup,
    onSelectArticle: (String) -> Unit,
    onBackToGrid: () -> Unit,
    onAddStockForArticle: () -> Unit,
    onSellOne: (FootwearSizeEntity) -> Unit,
    onReturnOne: (FootwearSizeEntity) -> Unit,
    onOpenSizeActions: (FootwearSizeEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val floorColors = LocalFloorColors.current

    BoxWithConstraints(modifier = modifier) {
        val sidebarWidth = when {
            maxWidth >= 560.dp -> 136.dp
            maxWidth >= 420.dp -> 90.dp
            else -> 76.dp
        }
        val showInlineArticleColumn = maxWidth >= 540.dp

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 72.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Vertical Sidebar Menu
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .width(sidebarWidth)
                    .fillMaxHeight()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        onClick = onBackToGrid,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sidebar_all_articles_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = "Show all articles grid",
                                tint = floorColors.accentAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ARTICLES",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(
                            items = articleGroups,
                            key = { "sidebar_${it.articleNumber}" }
                        ) { group ->
                            val isSelected = group.articleNumber == selectedGroup.articleNumber
                            Surface(
                                onClick = { onSelectArticle(group.articleNumber) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) {
                                    floorColors.accentAmber
                                } else {
                                    Color.Transparent
                                },
                                border = if (isSelected) {
                                    null
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("sidebar_article_${group.articleNumber}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = group.articleNumber,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) {
                                            floorColors.onAccentAmber
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Right Side Details Panel
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Panel Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(floorColors.headerSlate)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Article ${selectedGroup.articleNumber}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = floorColors.onHeaderSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Stock details • ${selectedGroup.totalAvailable} left",
                                style = MaterialTheme.typography.labelSmall,
                                color = floorColors.onHeaderSlate.copy(alpha = 0.78f)
                            )
                        }

                        Surface(
                            onClick = onAddStockForArticle,
                            shape = RoundedCornerShape(10.dp),
                            color = floorColors.accentAmber,
                            contentColor = floorColors.onAccentAmber,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("detail_add_stock_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add stock for article ${selectedGroup.articleNumber}",
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Add",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Table Header Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showInlineArticleColumn) {
                            Text(
                                text = "Article",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(0.95f)
                            )
                        }
                        Text(
                            text = "Size",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(0.55f)
                        )
                        Text(
                            text = "Colour",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.25f)
                        )
                        Text(
                            text = "Qty",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(34.dp)
                        )
                        Text(
                            text = "S / R",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(80.dp)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    val rows = selectedGroup.allItemsSorted
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(
                            items = rows,
                            key = { "${it.articleNumber}_${it.color}_${it.sizeUk}" }
                        ) { item ->
                            ArticleDetailTableRow(
                                item = item,
                                showArticleColumn = showInlineArticleColumn,
                                onSellOne = { onSellOne(item) },
                                onReturnOne = { onReturnOne(item) },
                                onClick = { onOpenSizeActions(item) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        }

                        item(key = "tap_hint") {
                            Text(
                                text = "S = Sold (−1) • R = Return (+1). Tap row for more actions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleDetailTableRow(
    item: FootwearSizeEntity,
    showArticleColumn: Boolean,
    onSellOne: () -> Unit,
    onReturnOne: () -> Unit,
    onClick: () -> Unit
) {
    val floorColors = LocalFloorColors.current
    val haptics = LocalHapticFeedback.current
    val canSell = item.available > 0

    val swatchColor = PRESET_COLORS.firstOrNull {
        it.name.equals(item.color, ignoreCase = true)
    }?.let { Color(it.swatchHex) } ?: floorColors.accentAmber

    val qtyColor = when {
        item.available == 0 -> floorColors.outOfStock
        item.available == 1 -> floorColors.lowStock
        else -> floorColors.healthy
    }

    val qtyBg = when {
        item.available == 0 -> floorColors.outOfStockContainer
        item.available == 1 -> floorColors.lowStockContainer
        else -> floorColors.healthyContainer
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .testTag("detail_row_${item.articleNumber}_${item.color}_${item.sizeUk}"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showArticleColumn) {
            Text(
                text = item.articleNumber,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.95f)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(0.55f)
        ) {
            Text(
                text = "${item.sizeUk}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
            if (item.onDisplay) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "On display",
                    tint = floorColors.displayGold,
                    modifier = Modifier.size(11.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1.25f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
            Text(
                text = item.color,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.width(34.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = qtyBg
            ) {
                Text(
                    text = "${item.available}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = qtyColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }

        Row(
            modifier = Modifier.width(80.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // S (Sold)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(40.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        enabled = canSell,
                        onClickLabel = "Record 1 sold for ${item.articleNumber} ${item.color} size ${item.sizeUk}"
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSellOne()
                    }
                    .testTag("row_sold_btn_${item.articleNumber}_${item.color}_${item.sizeUk}")
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (canSell) {
                        floorColors.accentAmber.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (canSell) {
                            floorColors.accentAmber.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "S",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (canSell) {
                                floorColors.accentAmber
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // R (Return)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(40.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        onClickLabel = "Record 1 return for ${item.articleNumber} ${item.color} size ${item.sizeUk}"
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onReturnOne()
                    }
                    .testTag("row_return_btn_${item.articleNumber}_${item.color}_${item.sizeUk}")
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = floorColors.healthy.copy(alpha = 0.14f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = floorColors.healthy.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "R",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = floorColors.healthy,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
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
