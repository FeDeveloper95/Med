@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.ui.text.ExperimentalTextApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class
)

package com.fedeveloper95.med.elements.MainActivity.Tabs

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fedeveloper95.med.ExpressiveIconButton
import com.fedeveloper95.med.ItemType
import com.fedeveloper95.med.PREF_WEEK_START
import com.fedeveloper95.med.R
import com.fedeveloper95.med.services.MedData
import com.fedeveloper95.med.services.MedViewModel
import com.fedeveloper95.med.ui.theme.GoogleSansFlex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class DayStatus {
    ALL_TAKEN, PARTIAL, NONE_TAKEN, NO_MEDS, FUTURE
}

private class MonthStats(
    val streak: Int,
    val adherence: Int,
    val missedPerWeek: String
)

fun getScheduledMedsForDate(date: LocalDate, items: List<MedData>): List<MedData> {
    val scheduled = items.filter { item ->
        item.type == ItemType.Medicine &&
                !date.isBefore(item.creationDate) &&
                (item.endDate == null || !date.isAfter(item.endDate)) &&
                (item.recurrenceDays.isNullOrEmpty() || item.recurrenceDays.contains(date.dayOfWeek)) &&
                (item.intervalGap == null || ChronoUnit.DAYS.between(
                    item.creationDate,
                    date
                ) % item.intervalGap == 0L)
    }
    return scheduled.distinctBy { it.title to it.creationTime }
}

fun getStatusForDate(date: LocalDate, items: List<MedData>): DayStatus {
    if (date.isAfter(LocalDate.now())) return DayStatus.FUTURE

    val scheduledMeds = getScheduledMedsForDate(date, items)
    if (scheduledMeds.isEmpty()) return DayStatus.NO_MEDS

    val takenCount = scheduledMeds.count { it.takenHistory.containsKey(date) }

    return when {
        takenCount == 0 -> DayStatus.NONE_TAKEN
        takenCount == scheduledMeds.size -> DayStatus.ALL_TAKEN
        else -> DayStatus.PARTIAL
    }
}

private fun computeMonthStats(month: YearMonth, meds: List<MedData>, today: LocalDate): MonthStats {
    val empty = MonthStats(0, 0, "0.0")
    if (meds.isEmpty()) return empty

    val monthStart = month.atDay(1)
    val monthEnd = month.atEndOfMonth()
    if (monthStart.isAfter(today)) return empty

    val evalEnd = if (monthEnd.isAfter(today)) today else monthEnd

    var totalScheduled = 0
    var totalTaken = 0
    var totalMissed = 0
    var currentStreak = 0
    var maxStreak = 0

    var dateCursor = monthStart
    while (!dateCursor.isAfter(evalEnd)) {
        val scheduled = getScheduledMedsForDate(dateCursor, meds)
        if (scheduled.isNotEmpty()) {
            val takenCount = scheduled.count { it.takenHistory.containsKey(dateCursor) }
            val scheduledCount = scheduled.size

            val countForStats = !dateCursor.isEqual(today) || takenCount > 0

            if (countForStats) {
                totalScheduled += scheduledCount
                totalTaken += takenCount
                totalMissed += (scheduledCount - takenCount)
            }

            if (takenCount == scheduledCount && scheduledCount > 0) {
                currentStreak++
                if (currentStreak > maxStreak) maxStreak = currentStreak
            } else if (countForStats) {
                currentStreak = 0
            }
        }
        dateCursor = dateCursor.plusDays(1)
    }

    val adherence = if (totalScheduled > 0) (totalTaken * 100f / totalScheduled).toInt() else 0
    val totalDays = maxOf(1L, ChronoUnit.DAYS.between(monthStart, evalEnd.plusDays(1)))
    val weeks = maxOf(1f, totalDays / 7f)
    val missedPerWeek = String.format(Locale.US, "%.1f", totalMissed / weeks)

    return MonthStats(maxStreak, adherence, missedPerWeek)
}

@Composable
fun StatsTab(
    viewModel: MedViewModel,
    onNavigateToHome: (LocalDate) -> Unit
) {
    val initialPage = 1200
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { 2400 })
    val currentMonth = remember(pagerState.currentPage) {
        YearMonth.now().plusMonths((pagerState.currentPage - initialPage).toLong())
    }

    val today = LocalDate.now()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isExpanded =
        configuration.screenWidthDp > 600 || configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val prefs = remember { context.getSharedPreferences("med_settings", Context.MODE_PRIVATE) }
    var weekStart by remember { mutableStateOf(prefs.getString(PREF_WEEK_START, "monday") ?: "monday") }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
            if (key == PREF_WEEK_START) {
                weekStart = sharedPreferences.getString(PREF_WEEK_START, "monday") ?: "monday"
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val firstDayOfWeek = if (weekStart == "sunday") DayOfWeek.SUNDAY else DayOfWeek.MONDAY

    val itemsSnapshot = viewModel.items.toList()
    val allMeds = remember(itemsSnapshot) { itemsSnapshot.filter { it.type == ItemType.Medicine } }
    val stats = remember(currentMonth, allMeds, today) { computeMonthStats(currentMonth, allMeds, today) }

    var isRefreshing by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullToRefreshState()

    val onRefresh: () -> Unit = {
        isRefreshing = true
        scope.launch {
            delay(1000)
            viewModel.reloadData()
            isRefreshing = false
        }
    }

    PullToRefreshBox(
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullRefreshState,
                    isRefreshing = isRefreshing
                )
            }
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier.widthIn(max = 840.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (isExpanded) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                StatsSummary(stats = stats, isVertical = true)
                            }
                            Box(modifier = Modifier.weight(1.5f)) {
                                CalendarCard(
                                    currentMonth = currentMonth,
                                    pagerState = pagerState,
                                    today = today,
                                    items = itemsSnapshot,
                                    firstDayOfWeek = firstDayOfWeek,
                                    onNavigateToHome = onNavigateToHome,
                                    initialPage = initialPage
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            StatsSummary(stats = stats, isVertical = false)
                            Spacer(modifier = Modifier.height(16.dp))
                            CalendarCard(
                                currentMonth = currentMonth,
                                pagerState = pagerState,
                                today = today,
                                items = itemsSnapshot,
                                firstDayOfWeek = firstDayOfWeek,
                                onNavigateToHome = onNavigateToHome,
                                initialPage = initialPage
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(100.dp))
            }
        }
    }
}

@Composable
private fun StatsSummary(stats: MonthStats, isVertical: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        if (isVertical) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StatItems(stats = stats)
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatItems(stats = stats)
            }
        }
    }
}

@Composable
private fun StatItems(stats: MonthStats) {
    StatItem(
        icon = Icons.Rounded.LocalFireDepartment,
        value = stats.streak.toString(),
        label = stringResource(R.string.stats_streak_label),
        iconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        backgroundRes = R.drawable.ic_ghost
    )
    StatItem(
        icon = Icons.Rounded.CheckCircle,
        value = "${stats.adherence}%",
        label = stringResource(R.string.stats_on_time_label),
        iconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        backgroundRes = R.drawable.ic_twelve_sided_cookie
    )
    StatItem(
        icon = Icons.Rounded.Warning,
        value = stats.missedPerWeek,
        label = stringResource(R.string.stats_missed_label),
        iconColor = MaterialTheme.colorScheme.onErrorContainer,
        containerColor = MaterialTheme.colorScheme.errorContainer,
        backgroundRes = R.drawable.ic_pentagon
    )
}

@Composable
private fun StatItem(
    icon: ImageVector,
    value: String,
    label: String,
    iconColor: Color,
    containerColor: Color,
    backgroundRes: Int
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = backgroundRes),
                contentDescription = null,
                tint = containerColor,
                modifier = Modifier.fillMaxSize()
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = GoogleSansFlex,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = GoogleSansFlex,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CalendarCard(
    currentMonth: YearMonth,
    pagerState: PagerState,
    today: LocalDate,
    items: List<MedData>,
    firstDayOfWeek: DayOfWeek,
    onNavigateToHome: (LocalDate) -> Unit,
    initialPage: Int
) {
    val scope = rememberCoroutineScope()
    val isCurrentMonth = pagerState.currentPage == initialPage

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            CalendarHeader(
                currentMonth = currentMonth,
                onPreviousMonth = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                onNextMonth = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } }
            )

            AnimatedVisibility(
                visible = !isCurrentMonth,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                AssistChip(
                    onClick = { scope.launch { pagerState.animateScrollToPage(initialPage) } },
                    label = {
                        Text(
                            text = stringResource(R.string.stats_today_action),
                            fontFamily = GoogleSansFlex
                        )
                    },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val pageMonth = YearMonth.now().plusMonths((page - initialPage).toLong())
                CalendarGrid(
                    currentMonth = pageMonth,
                    today = today,
                    firstDayOfWeek = firstDayOfWeek,
                    onDateClick = onNavigateToHome,
                    getStatusForDate = { date -> getStatusForDate(date, items) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            CalendarLegend()
        }
    }
}

@Composable
private fun CalendarHeader(
    currentMonth: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val monthName = currentMonth.month.getDisplayName(TextStyle.FULL, locale)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    val title = "$monthName ${currentMonth.year}"
    val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExpressiveIconButton(
            onClick = onPreviousMonth,
            icon = Icons.Rounded.ChevronLeft,
            contentDescription = stringResource(R.string.stats_previous_month),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
        AnimatedContent(
            targetState = title,
            transitionSpec = {
                fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
            },
            label = "month_title"
        ) { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        ExpressiveIconButton(
            onClick = onNextMonth,
            icon = Icons.Rounded.ChevronRight,
            contentDescription = stringResource(R.string.stats_next_month),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CalendarGrid(
    currentMonth: YearMonth,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    onDateClick: (LocalDate) -> Unit,
    getStatusForDate: (LocalDate) -> DayStatus
) {
    val locale = LocalLocale.current.platformLocale
    val daysOfWeek = List(7) { firstDayOfWeek.plus(it.toLong()) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            daysOfWeek.forEach { dayOfWeek ->
                Text(
                    text = dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = GoogleSansFlex,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val firstDayOfMonth = currentMonth.atDay(1)
        val daysInMonth = currentMonth.lengthOfMonth()
        val offset = (firstDayOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val rows = (offset + daysInMonth + 6) / 7

        for (week in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (column in 0..6) {
                    val dayNumber = week * 7 + column - offset + 1
                    if (dayNumber < 1 || dayNumber > daysInMonth) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        )
                    } else {
                        val date = currentMonth.atDay(dayNumber)
                        CalendarDayCell(
                            date = date,
                            status = getStatusForDate(date),
                            isToday = date == today,
                            modifier = Modifier.weight(1f),
                            onClick = { onDateClick(date) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    status: DayStatus,
    isToday: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = when (status) {
            DayStatus.ALL_TAKEN -> MaterialTheme.colorScheme.primary
            DayStatus.PARTIAL -> MaterialTheme.colorScheme.secondary
            DayStatus.NONE_TAKEN -> MaterialTheme.colorScheme.error
            DayStatus.NO_MEDS -> Color.Transparent
            DayStatus.FUTURE -> Color.Transparent
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "cell_color"
    )

    val textColor = when (status) {
        DayStatus.ALL_TAKEN -> MaterialTheme.colorScheme.onPrimary
        DayStatus.PARTIAL -> MaterialTheme.colorScheme.onSecondary
        DayStatus.NONE_TAKEN -> MaterialTheme.colorScheme.onError
        DayStatus.FUTURE -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        else -> MaterialTheme.colorScheme.onSurface
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerPercent by animateIntAsState(
        targetValue = if (isPressed) 15 else 50,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "corner"
    )
    val shape = RoundedCornerShape(cornerPercent.coerceIn(0, 100))

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(4.dp)
            .clip(shape)
            .background(containerColor)
            .then(
                if (isToday) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape)
                else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyLarge,
            fontFamily = GoogleSansFlex,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = textColor
        )
    }
}

@Composable
private fun CalendarLegend() {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LegendItem(
            color = MaterialTheme.colorScheme.primary,
            label = stringResource(R.string.stats_legend_all_taken)
        )
        LegendItem(
            color = MaterialTheme.colorScheme.secondary,
            label = stringResource(R.string.stats_legend_partial)
        )
        LegendItem(
            color = MaterialTheme.colorScheme.error,
            label = stringResource(R.string.stats_legend_missed)
        )
        LegendItem(
            color = Color.Transparent,
            label = stringResource(R.string.stats_today_action),
            outlined = true
        )
    }
}

@Composable
private fun LegendItem(color: Color, label: String, outlined: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(color)
                .then(
                    if (outlined) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    else Modifier
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = GoogleSansFlex,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}