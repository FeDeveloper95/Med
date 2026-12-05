@file:OptIn(
    ExperimentalTextApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.fedeveloper95.med.elements.MainActivity.tabs

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedToggleButton
import androidx.compose.material3.OutlinedToggleButtonDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.fedeveloper95.med.AVAILABLE_ICONS
import com.fedeveloper95.med.ExpressiveIconButton
import com.fedeveloper95.med.R
import com.fedeveloper95.med.elements.MainActivity.MedSnackbarHost
import com.fedeveloper95.med.services.InventoryCalc
import com.fedeveloper95.med.services.InventoryEntry
import com.fedeveloper95.med.services.InventoryPrefs
import com.fedeveloper95.med.services.InventorySort
import com.fedeveloper95.med.services.MedViewModel
import com.fedeveloper95.med.services.StockStatus
import com.fedeveloper95.med.ui.theme.GoogleSansFlex
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class InventoryFilter { All, Low, NotSet }

private class SortOption(val sort: InventorySort, val labelRes: Int, val icon: ImageVector)

@Composable
fun InventoryTab(
    viewModel: MedViewModel,
    modifier: Modifier = Modifier,
    snackbarBottomPadding: Dp = 16.dp
) {
    InventoryContent(
        viewModel = viewModel,
        modifier = modifier,
        snackbarBottomPadding = snackbarBottomPadding
    )
}

@Composable
fun InventoryContent(
    viewModel: MedViewModel,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    snackbarBottomPadding: Dp = 16.dp
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("med_settings", Context.MODE_PRIVATE) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var prefsVersion by remember { mutableIntStateOf(0) }
    var filterIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key != null && (key.startsWith("pref_inventory") || key.startsWith("refill_"))) {
                prefsVersion++
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) prefsVersion++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val itemsSnapshot = viewModel.items.toList()
    val enabled = remember(prefsVersion) { InventoryPrefs.isEnabled(prefs) }
    val sort = remember(prefsVersion) { InventoryPrefs.sort(prefs) }
    val entries = remember(itemsSnapshot, prefsVersion, enabled) {
        if (enabled) InventoryCalc.build(itemsSnapshot, prefs) else emptyList()
    }

    val filter = InventoryFilter.values()[filterIndex.coerceIn(0, InventoryFilter.values().lastIndex)]
    val lowCount = entries.count { it.status == StockStatus.Low || it.status == StockStatus.Empty }
    val nextRunOut = entries
        .filter { it.status != StockStatus.NotSet && it.status != StockStatus.Empty }
        .mapNotNull { it.daysLeft }
        .minOrNull()
    val visible = InventoryCalc.sort(
        entries.filter {
            when (filter) {
                InventoryFilter.All -> true
                InventoryFilter.Low -> it.status == StockStatus.Low || it.status == StockStatus.Empty
                InventoryFilter.NotSet -> it.status == StockStatus.NotSet
            }
        },
        sort
    )

    val selected = entries.firstOrNull { it.key == selectedKey }
    LaunchedEffect(selected, selectedKey) {
        if (selectedKey != null && selected == null) selectedKey = null
    }

    fun refill(entry: InventoryEntry) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        InventoryPrefs.refill(prefs, entry.key)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = context.getString(R.string.inventory_refilled_message, entry.med.title),
                actionLabel = context.getString(R.string.undo_action),
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) InventoryPrefs.undoRefill(prefs, entry.key)
        }
    }

    fun hide(entry: InventoryEntry) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        InventoryPrefs.setHidden(prefs, entry.key, true)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = context.getString(R.string.inventory_hidden_message, entry.med.title),
                actionLabel = context.getString(R.string.undo_action),
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) InventoryPrefs.setHidden(prefs, entry.key, false)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            !enabled -> InventoryDisabledState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                onEnable = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    prefs.edit().putBoolean(InventoryPrefs.KEY_ENABLED, true).apply()
                }
            )

            entries.isEmpty() -> InventoryEmptyState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                item { Spacer(modifier = Modifier.height(8.dp)) }

                item {
                    InventorySummary(
                        tracked = entries.size,
                        low = lowCount,
                        nextDays = nextRunOut
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                item {
                    val labels = listOf(
                        stringResource(R.string.inventory_filter_all),
                        stringResource(R.string.inventory_filter_low),
                        stringResource(R.string.inventory_filter_not_set)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InventoryFilterGroup(
                            labels = labels,
                            selectedIndex = filter.ordinal,
                            onSelected = { filterIndex = it },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        InventorySortMenu(
                            current = sort,
                            onSelected = { option ->
                                prefs.edit().putInt(InventoryPrefs.KEY_SORT, option.ordinal).apply()
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (visible.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.inventory_empty_filter),
                                fontFamily = GoogleSansFlex,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    itemsIndexed(visible, key = { _, entry -> entry.key }) { index, entry ->
                        InventoryItemCard(
                            entry = entry,
                            index = index,
                            count = visible.size,
                            onClick = { selectedKey = entry.key },
                            onRefill = { refill(entry) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(96.dp)) }
            }
        }

        MedSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = snackbarBottomPadding)
        )
    }

    if (selected != null) {
        InventoryDetailSheet(
            entry = selected,
            onDismiss = { selectedKey = null },
            onRefill = {
                selectedKey = null
                refill(selected)
            },
            onHide = {
                selectedKey = null
                hide(selected)
            }
        )
    }
}

@Composable
private fun InventorySummary(tracked: Int, low: Int, nextDays: Int?) {
    val alert = low > 0
    val container = if (alert) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val content = if (alert) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
        ) {
            InventoryStat(
                value = tracked.toString(),
                label = stringResource(R.string.inventory_summary_tracked),
                color = content,
                modifier = Modifier.weight(1f)
            )
            InventoryStat(
                value = low.toString(),
                label = stringResource(R.string.inventory_summary_low),
                color = content,
                modifier = Modifier.weight(1f)
            )
            InventoryStat(
                value = nextDays?.toString() ?: "–",
                label = stringResource(R.string.inventory_summary_next),
                color = content,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun InventoryStat(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = GoogleSansFlex,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.displaySmall,
            color = color
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontFamily = GoogleSansFlex,
            style = MaterialTheme.typography.labelLarge,
            color = color.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun InventoryFilterGroup(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        labels.forEachIndexed { index, label ->
            OutlinedToggleButton(
                checked = selectedIndex == index,
                onCheckedChange = { onSelected(index) },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    labels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = OutlinedToggleButtonDefaults.colors(
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = label,
                    fontFamily = GoogleSansFlex,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun InventorySortMenu(current: InventorySort, onSelected: (InventorySort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        SortOption(InventorySort.Urgency, R.string.inventory_sort_urgency, Icons.Rounded.PriorityHigh),
        SortOption(InventorySort.Name, R.string.inventory_sort_name, Icons.Rounded.SortByAlpha),
        SortOption(InventorySort.Remaining, R.string.inventory_sort_remaining, Icons.Rounded.BarChart)
    )

    Box {
        ExpressiveIconButton(
            onClick = { expanded = true },
            icon = Icons.AutoMirrored.Rounded.Sort,
            contentDescription = stringResource(R.string.inventory_sort_desc),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        )

        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
                options.forEachIndexed { index, option ->
                    DropdownMenuItem(
                        text = { Text(stringResource(option.labelRes), fontFamily = GoogleSansFlex) },
                        onClick = {
                            expanded = false
                            onSelected(option.sort)
                        },
                        shape = when (index) {
                            0 -> MenuDefaults.leadingItemShape
                            options.lastIndex -> MenuDefaults.trailingItemShape
                            else -> MenuDefaults.middleItemShape
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (current == option.sort) Icons.Rounded.Check else option.icon,
                                contentDescription = null
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun medIconFor(iconName: String?): ImageVector {
    val icSick = ImageVector.vectorResource(R.drawable.ic_sick)
    val icMind = ImageVector.vectorResource(R.drawable.ic_mind)
    val icMixture = ImageVector.vectorResource(R.drawable.ic_mixture)
    return when (iconName) {
        "MixtureMed" -> icSick
        "Bed" -> icMind
        "Mood" -> icMixture
        else -> iconName?.let { AVAILABLE_ICONS[it] } ?: Icons.Rounded.MedicalServices
    }
}

private fun formatAmount(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else String.format("%.1f", value)

private fun segmentShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) 20.dp else 4.dp
    val bottom = if (index == count - 1) 20.dp else 4.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun InventoryIconBadge(entry: InventoryEntry, size: Int) {
    val customColor = remember(entry.med.colorCode) {
        val code = entry.med.colorCode
        if (code != null && code != "dynamic") {
            try {
                Color(android.graphics.Color.parseColor(code))
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }
    val boxColor = customColor ?: MaterialTheme.colorScheme.tertiaryContainer
    val tint = if (customColor != null) Color.Black.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onTertiaryContainer

    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(boxColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = medIconFor(entry.med.iconName),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((size / 2).dp)
        )
    }
}

@Composable
private fun inventoryStatusText(entry: InventoryEntry): String {
    val days = entry.daysLeft
    return when {
        entry.status == StockStatus.Empty -> stringResource(R.string.inventory_out_of_stock)
        days == null -> ""
        days == 0 -> stringResource(R.string.inventory_runs_out_today)
        else -> pluralStringResource(R.plurals.inventory_days_left, days, days)
    }
}

@Composable
private fun InventoryItemCard(
    entry: InventoryEntry,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    onRefill: () -> Unit
) {
    val critical = entry.status == StockStatus.Low || entry.status == StockStatus.Empty
    val container = when {
        critical -> MaterialTheme.colorScheme.errorContainer
        entry.status == StockStatus.NotSet -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = if (critical) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
    val unitSuffix = if (entry.unit.isNotBlank()) " ${entry.unit}" else ""
    val statusText = inventoryStatusText(entry)

    SegmentedListItem(
        selected = false,
        onClick = onClick,
        modifier = if (count == 1) Modifier.clip(RoundedCornerShape(20.dp)) else Modifier,
        colors = ListItemDefaults.colors(containerColor = container, contentColor = content),
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        content = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InventoryIconBadge(entry = entry, size = 48)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.med.title,
                        fontFamily = GoogleSansFlex,
                        fontWeight = FontWeight.Normal,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                    val remaining = entry.remaining
                    if (remaining != null) {
                        Text(
                            text = stringResource(
                                R.string.inventory_remaining_format,
                                formatAmount(remaining),
                                unitSuffix
                            ),
                            fontFamily = GoogleSansFlex,
                            style = MaterialTheme.typography.bodyMedium,
                            color = content.copy(alpha = 0.8f)
                        )
                        if (statusText.isNotEmpty()) {
                            Text(
                                text = statusText,
                                fontFamily = GoogleSansFlex,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (critical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearWavyProgressIndicator(
                            progress = { entry.fraction },
                            modifier = Modifier.fillMaxWidth(),
                            color = if (critical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            trackColor = content.copy(alpha = 0.12f)
                        )
                    } else {
                        Text(
                            text = stringResource(
                                if (entry.needsQuantity) R.string.inventory_not_set else R.string.inventory_dose_not_set
                            ),
                            fontFamily = GoogleSansFlex,
                            style = MaterialTheme.typography.bodyMedium,
                            color = content.copy(alpha = 0.7f)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                if (critical) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                ExpressiveIconButton(
                    onClick = onRefill,
                    icon = ImageVector.vectorResource(R.drawable.ic_refill),
                    contentDescription = stringResource(R.string.inventory_refill_desc),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    )
}

@Composable
private fun InventoryDetailSheet(
    entry: InventoryEntry,
    onDismiss: () -> Unit,
    onRefill: () -> Unit,
    onHide: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val critical = entry.status == StockStatus.Low || entry.status == StockStatus.Empty
    val unitSuffix = if (entry.unit.isNotBlank()) " ${entry.unit}" else ""
    val statusText = inventoryStatusText(entry)

    val hideInteractionSource = remember { MutableInteractionSource() }
    val refillInteractionSource = remember { MutableInteractionSource() }
    val isHidePressed by hideInteractionSource.collectIsPressedAsState()
    val isRefillPressed by refillInteractionSource.collectIsPressedAsState()

    val hideCorner by animateIntAsState(
        targetValue = if (isHidePressed) 15 else 50,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "hideCorner"
    )
    val refillCorner by animateIntAsState(
        targetValue = if (isRefillPressed) 15 else 50,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "refillCorner"
    )

    val dateFormat = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val dateTimeFormat = remember { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT) }

    val rows = buildList {
        if (entry.dailyUsage > 0.0) {
            add(
                stringResource(R.string.inventory_detail_daily) to stringResource(
                    R.string.inventory_daily_use_format,
                    formatAmount(entry.dailyUsage),
                    unitSuffix
                )
            )
        }
        entry.runOutDate?.let {
            add(stringResource(R.string.inventory_detail_runout) to it.format(dateFormat))
        }
        add(
            stringResource(R.string.inventory_detail_last_refill) to
                    (entry.lastRefill?.format(dateTimeFormat) ?: stringResource(R.string.inventory_no_refill))
        )
        if (entry.remaining != null) {
            add(stringResource(R.string.inventory_detail_doses) to entry.dosesSinceRefill.toString())
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InventoryIconBadge(entry = entry, size = 64)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.med.title,
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (statusText.isNotEmpty()) {
                            Text(
                                text = statusText,
                                fontFamily = GoogleSansFlex,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (critical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                val remaining = entry.remaining
                if (remaining != null) {
                    Text(
                        text = stringResource(
                            R.string.inventory_remaining_format,
                            formatAmount(remaining),
                            unitSuffix
                        ),
                        fontFamily = GoogleSansFlex,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearWavyProgressIndicator(
                        progress = { entry.fraction },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (critical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                } else {
                    Text(
                        text = stringResource(
                            if (entry.needsQuantity) R.string.inventory_not_set else R.string.inventory_dose_not_set
                        ),
                        fontFamily = GoogleSansFlex,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    rows.forEachIndexed { index, (label, value) ->
                        ListItem(
                            modifier = Modifier.clip(segmentShape(index, rows.size)),
                            headlineContent = {
                                Text(text = label, fontFamily = GoogleSansFlex)
                            },
                            trailingContent = {
                                Text(
                                    text = value,
                                    fontFamily = GoogleSansFlex,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onHide,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(hideCorner),
                        interactionSource = hideInteractionSource
                    ) {
                        Text(
                            text = stringResource(R.string.inventory_hide_action),
                            fontFamily = GoogleSansFlex,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = onRefill,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(refillCorner),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        interactionSource = refillInteractionSource
                    ) {
                        Text(
                            text = stringResource(R.string.inventory_refill_action),
                            fontFamily = GoogleSansFlex,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryDisabledState(modifier: Modifier = Modifier, onEnable: () -> Unit) {
    Box(
        modifier = modifier.padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(id = R.drawable.header_inventory_off),
                contentDescription = null,
                modifier = Modifier.size(160.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.inventory_disabled_title),
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.inventory_disabled_desc),
                fontFamily = GoogleSansFlex,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onEnable,
                modifier = Modifier.height(56.dp)
            ) {
                Text(
                    text = stringResource(R.string.inventory_enable_action),
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun InventoryEmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_warning),
                contentDescription = null,
                modifier = Modifier.size(128.dp),
                tint = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.empty_inventory),
                fontFamily = GoogleSansFlex,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}