@file:OptIn(ExperimentalTextApi::class, ExperimentalMaterial3ExpressiveApi::class)

package com.fedeveloper95.med.elements.MainActivity

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color.parseColor
import android.os.Build
import android.view.WindowInsetsController
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.fedeveloper95.med.AVAILABLE_ICONS
import com.fedeveloper95.med.EditModeActivity
import com.fedeveloper95.med.ExpressiveIconButton
import com.fedeveloper95.med.InventoryActivity
import com.fedeveloper95.med.ItemType
import com.fedeveloper95.med.R
import com.fedeveloper95.med.SettingsActivity
import com.fedeveloper95.med.services.InventoryPrefs
import com.fedeveloper95.med.services.MedData
import com.fedeveloper95.med.ui.theme.GoogleSansFlex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

private enum class TopBarActions { FULL, MENU, SETTINGS_ONLY }

@Composable
fun MedTopAppBar(
    selectedTab: Int,
    selectedDate: LocalDate,
    onShowDatePicker: () -> Unit,
    showCalendarAction: Boolean = true
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val prefs = remember { context.getSharedPreferences("med_settings", Context.MODE_PRIVATE) }
    var showInventoryTab by remember { mutableStateOf(InventoryPrefs.showTab(prefs)) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            activity?.window?.insetsController?.setSystemBarsAppearance(
                WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND,
                WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND
            )
        }
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
            if (key == InventoryPrefs.KEY_SHOW_TAB) {
                showInventoryTab = sharedPreferences.getBoolean(key, InventoryPrefs.DEFAULT_SHOW_TAB)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    Row(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.captionBar)
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        val actionsState = when {
            selectedTab != 0 -> TopBarActions.SETTINGS_ONLY
            showInventoryTab -> TopBarActions.FULL
            else -> TopBarActions.MENU
        }

        AnimatedContent(
            targetState = actionsState,
            transitionSpec = {
                fadeIn(tween(180, delayMillis = 60)) togetherWith fadeOut(tween(120)) using
                        SizeTransform(clip = false) { _, _ -> tween(250, easing = FastOutSlowInEasing) }
            },
            contentAlignment = Alignment.CenterEnd,
            label = "top_bar_actions_transition"
        ) { state ->
            if (state != TopBarActions.SETTINGS_ONLY) {
                if (state == TopBarActions.FULL) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpressiveIconButton(
                            onClick = {
                                val intent = Intent(context, EditModeActivity::class.java).apply {
                                    putExtra("SELECTED_DATE", selectedDate.toEpochDay())
                                }
                                context.startActivity(intent)
                            },
                            icon = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.edit_mode_title),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                        if (showCalendarAction) {
                            ExpressiveIconButton(
                                onClick = onShowDatePicker,
                                icon = Icons.Rounded.CalendarMonth,
                                contentDescription = stringResource(R.string.calendar_title),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        ExpressiveIconButton(
                            onClick = {
                                context.startActivity(Intent(context, SettingsActivity::class.java))
                            },
                            icon = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Box {
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val cornerPercent by animateIntAsState(
                            targetValue = if (isPressed) 25 else 50,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "corner"
                        )

                        Surface(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .width(32.dp)
                                .height(44.dp),
                            shape = RoundedCornerShape(cornerPercent),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            interactionSource = interactionSource
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.settings_desc)
                                )
                            }
                        }

                        DropdownMenuPopup(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 2)) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.edit_mode_title), fontFamily = GoogleSansFlex) },
                                    onClick = {
                                        menuExpanded = false
                                        val intent = Intent(context, EditModeActivity::class.java).apply {
                                            putExtra("SELECTED_DATE", selectedDate.toEpochDay())
                                        }
                                        context.startActivity(intent)
                                    },
                                    shape = MenuDefaults.leadingItemShape,
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) }
                                )
                                if (showCalendarAction) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.calendar_title), fontFamily = GoogleSansFlex) },
                                        onClick = {
                                            menuExpanded = false
                                            onShowDatePicker()
                                        },
                                        shape = MenuDefaults.middleItemShape,
                                        leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.inventory_title), fontFamily = GoogleSansFlex) },
                                    onClick = {
                                        menuExpanded = false
                                        context.startActivity(Intent(context, InventoryActivity::class.java))
                                    },
                                    shape = MenuDefaults.trailingItemShape,
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_inventory),
                                            contentDescription = null,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))
                            DropdownMenuGroup(shapes = MenuDefaults.groupShape(1, 2)) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.settings_title), fontFamily = GoogleSansFlex) },
                                    onClick = {
                                        menuExpanded = false
                                        context.startActivity(Intent(context, SettingsActivity::class.java))
                                    },
                                    shape = MenuDefaults.standaloneItemShape,
                                    leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) }
                                )
                            }
                        }
                    }
                }
            } else {
                ExpressiveIconButton(
                    onClick = {
                        context.startActivity(Intent(context, SettingsActivity::class.java))
                    },
                    icon = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MedDataCard(
    item: MedData,
    currentViewDate: LocalDate,
    shape: Shape,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRightClick: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val isExpandedScreen = LocalConfiguration.current.screenWidthDp >= 600
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "anim_shape"
    )

    val animatedShape = remember(shape, pressProgress) {
        if (shape is RoundedCornerShape) {
            object : Shape {
                override fun createOutline(
                    size: Size,
                    layoutDirection: LayoutDirection,
                    density: Density
                ): Outline {
                    val targetPx = with(density) { 20.dp.toPx() }
                    fun lerp(start: Float, stop: Float, fraction: Float) =
                        (1 - fraction) * start + fraction * stop

                    val ts = lerp(shape.topStart.toPx(size, density), targetPx, pressProgress)
                    val te = lerp(shape.topEnd.toPx(size, density), targetPx, pressProgress)
                    val bs = lerp(shape.bottomStart.toPx(size, density), targetPx, pressProgress)
                    val be = lerp(shape.bottomEnd.toPx(size, density), targetPx, pressProgress)

                    return Outline.Rounded(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = androidx.compose.ui.geometry.Rect(
                                0f,
                                0f,
                                size.width,
                                size.height
                            ),
                            topLeft = androidx.compose.ui.geometry.CornerRadius(ts),
                            topRight = androidx.compose.ui.geometry.CornerRadius(te),
                            bottomRight = androidx.compose.ui.geometry.CornerRadius(be),
                            bottomLeft = androidx.compose.ui.geometry.CornerRadius(bs)
                        )
                    )
                }
            }
        } else shape
    }

    val isMedicine = item.type == ItemType.Medicine
    val isTakenToday = if (isMedicine) item.takenHistory.containsKey(currentViewDate) else false
    val timestamp = if (isMedicine) item.takenHistory[currentViewDate] else item.creationTime
    val isToday = LocalDate.now() == currentViewDate

    val toggleEnabled = isMedicine && !currentViewDate.isAfter(LocalDate.now())

    val icSick = ImageVector.vectorResource(R.drawable.ic_sick)
    val icMind = ImageVector.vectorResource(R.drawable.ic_mind)
    val icMixture = ImageVector.vectorResource(R.drawable.ic_mixture)

    val icon = when (item.iconName) {
        "MixtureMed" -> icSick
        "Bed" -> icMind
        "Mood" -> icMixture
        else -> if (item.iconName != null && AVAILABLE_ICONS.containsKey(item.iconName)) AVAILABLE_ICONS[item.iconName]!!
        else if (isMedicine) Icons.Rounded.MedicalServices
        else Icons.Rounded.Event
    }

    val customColor = remember(item.colorCode) {
        if (item.colorCode != null && item.colorCode != "dynamic") try {
            Color(parseColor(item.colorCode))
        } catch (e: Exception) {
            null
        } else null
    }

    val cardContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val cardContentColor = MaterialTheme.colorScheme.onSurface
    val iconBoxColor = customColor
        ?: if (isMedicine) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val iconBoxTintColor =
        if (customColor != null) Color.Black.copy(alpha = 0.7f) else if (isMedicine) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer

    val scale = remember { Animatable(0f) }
    val rotation = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    var currentShape by remember { mutableIntStateOf(R.drawable.ic_ten_sided_cookie) }

    LaunchedEffect(isTakenToday) {
        if (isTakenToday) {
            val shapes = listOf(
                R.drawable.ic_ten_sided_cookie,
                R.drawable.ic_twelve_sided_cookie,
                R.drawable.ic_triangle,
                R.drawable.ic_gem,
                R.drawable.ic_ghost,
                R.drawable.ic_pentagon
            )
            currentShape = shapes.random()

            launch {
                alpha.animateTo(1f, animationSpec = tween(200))
            }
            launch {
                scale.snapTo(0f)
                scale.animateTo(
                    1.1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                )
            }
            launch {
                rotation.snapTo(0f)
                rotation.animateTo(180f, animationSpec = tween(900, easing = FastOutSlowInEasing))
                launch {
                    scale.animateTo(0f, animationSpec = tween(300, easing = FastOutSlowInEasing))
                }
                launch {
                    alpha.animateTo(0f, animationSpec = tween(300, easing = FastOutSlowInEasing))
                }
            }
        } else {
            launch {
                scale.animateTo(0f, animationSpec = tween(300, easing = FastOutSlowInEasing))
            }
            launch {
                rotation.animateTo(0f, animationSpec = tween(300, easing = FastOutSlowInEasing))
            }
            launch {
                alpha.animateTo(0f, animationSpec = tween(300, easing = FastOutSlowInEasing))
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(animatedShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .then(
                if (isExpandedScreen) {
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                    event.changes.forEach { it.consume() }
                                    onRightClick()
                                }
                            }
                        }
                    }
                } else Modifier
            ),
        shape = animatedShape,
        colors = CardDefaults.cardColors(
            containerColor = cardContainerColor,
            contentColor = cardContentColor
        ),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        ListItem(
            headlineContent = {
                Text(
                    item.title,
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Normal,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false
                )
            },
            supportingContent = {
                Column {
                    if (isMedicine && !item.frequencyLabel.isNullOrBlank()) {
                        val labelText =
                            if (item.frequencyLabel.equals("Specific days", ignoreCase = true)) {
                                stringResource(R.string.frequency_specific_days)
                            } else {
                                item.frequencyLabel
                            }

                        Text(
                            text = labelText,
                            fontFamily = GoogleSansFlex,
                            style = MaterialTheme.typography.bodySmall,
                            color = cardContentColor.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isMedicine) {
                            val scheduledTime =
                                item.creationTime.format(DateTimeFormatter.ofPattern("HH:mm"))
                            if (isTakenToday && timestamp != null) {
                                val takenTime =
                                    timestamp.format(DateTimeFormatter.ofPattern("HH:mm"))
                                val datePart = if (isToday) "" else "${
                                    currentViewDate.format(
                                        DateTimeFormatter.ofPattern("dd/MM")
                                    )
                                } "

                                Icon(
                                    Icons.Rounded.Schedule,
                                    null,
                                    modifier = Modifier.size(12.dp),
                                    tint = cardContentColor.copy(alpha = 0.7f)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    stringResource(
                                        R.string.status_taken_format,
                                        datePart,
                                        takenTime
                                    ),
                                    fontFamily = GoogleSansFlex,
                                    fontWeight = FontWeight.Normal,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cardContentColor.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false
                                )
                            } else {
                                Text(
                                    stringResource(
                                        R.string.status_scheduled_format,
                                        scheduledTime
                                    ),
                                    fontFamily = GoogleSansFlex,
                                    fontWeight = FontWeight.Normal,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cardContentColor.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false
                                )
                            }
                        } else if (timestamp != null) {
                            Icon(
                                Icons.Rounded.Schedule,
                                null,
                                modifier = Modifier.size(12.dp),
                                tint = cardContentColor.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                timestamp.format(DateTimeFormatter.ofPattern("HH:mm")),
                                fontFamily = GoogleSansFlex,
                                fontWeight = FontWeight.Normal,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cardContentColor.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false
                            )
                        }
                    }
                }
            },
            leadingContent = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(iconBoxColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = iconBoxTintColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            trailingContent = if (isMedicine) {
                {
                    Box(contentAlignment = Alignment.Center) {
                        if (alpha.value > 0f) {
                            Icon(
                                painter = painterResource(id = currentShape),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = alpha.value),
                                modifier = Modifier
                                    .size(32.dp)
                                    .scale(scale.value)
                                    .rotate(rotation.value)
                            )
                        }
                        RadioButton(
                            selected = isTakenToday,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggle()
                            },
                            enabled = toggleEnabled
                        )
                    }
                }
            } else null,
            modifier = Modifier.padding(vertical = 4.dp),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}

@Composable
fun WeeklyCalendarPager(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    locale: Locale
) {
    val pagerState = rememberPagerState(initialPage = 1000, pageCount = { 2000 })
    val today = remember { LocalDate.now() }
    val currentWeekStart =
        remember(locale, today) { today.with(WeekFields.of(locale).dayOfWeek(), 1L) }
    val coroutineScope = rememberCoroutineScope()
    val isExpandedScreen = LocalConfiguration.current.screenWidthDp >= 600

    LaunchedEffect(selectedDate, locale) {
        val weeksDiff = ChronoUnit.WEEKS.between(
            currentWeekStart,
            selectedDate.with(WeekFields.of(locale).dayOfWeek(), 1L)
        )
        val targetPage = 1000 + weeksDiff.toInt()
        if (pagerState.currentPage != targetPage) pagerState.animateScrollToPage(targetPage)
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Scroll) {
                            val deltaY = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                            if (deltaY != 0f) {
                                coroutineScope.launch {
                                    val targetPage = pagerState.currentPage + if (deltaY > 0) 1 else -1
                                    pagerState.animateScrollToPage(targetPage.coerceIn(0, 1999))
                                }
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
            },
        contentPadding = PaddingValues(horizontal = 16.dp),
        pageSpacing = 16.dp
    ) { page ->
        val weekStart = currentWeekStart.plusWeeks((page - 1000).toLong())
        val monthName = when (weekStart.month) {
            java.time.Month.JANUARY -> R.string.month_january
            java.time.Month.FEBRUARY -> R.string.month_february
            java.time.Month.MARCH -> R.string.month_march
            java.time.Month.APRIL -> R.string.month_april
            java.time.Month.MAY -> R.string.month_may
            java.time.Month.JUNE -> R.string.month_june
            java.time.Month.JULY -> R.string.month_july
            java.time.Month.AUGUST -> R.string.month_august
            java.time.Month.SEPTEMBER -> R.string.month_september
            java.time.Month.OCTOBER -> R.string.month_october
            java.time.Month.NOVEMBER -> R.string.month_november
            java.time.Month.DECEMBER -> R.string.month_december
            else -> R.string.unknown
        }

        val interactionSources = remember { List(7) { MutableInteractionSource() } }
        val interactionPressedIndex =
            interactionSources.indexOfFirst { it.collectIsPressedAsState().value }

        var simulatedPressIndex by remember { mutableIntStateOf(-1) }
        var isInitialLoad by remember { mutableStateOf(true) }

        LaunchedEffect(selectedDate) {
            if (isInitialLoad) {
                isInitialLoad = false
            } else {
                val offset = ChronoUnit.DAYS.between(weekStart, selectedDate).toInt()
                if (offset in 0..6) {
                    simulatedPressIndex = offset
                    delay(200)
                    simulatedPressIndex = -1
                }
            }
        }

        val activeIndex =
            if (interactionPressedIndex != -1) interactionPressedIndex else simulatedPressIndex

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(monthName),
                style = if (isExpandedScreen) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
            )

            if (isExpandedScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    for (dayOffset in 0..6) {
                        val date = weekStart.plusDays(dayOffset.toLong())
                        val isSelected = date == selectedDate
                        val shape = when (dayOffset) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            6 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }

                        val dayNameRes = when (date.dayOfWeek) {
                            DayOfWeek.MONDAY -> R.string.monday
                            DayOfWeek.TUESDAY -> R.string.tuesday
                            DayOfWeek.WEDNESDAY -> R.string.wednesday
                            DayOfWeek.THURSDAY -> R.string.thursday
                            DayOfWeek.FRIDAY -> R.string.friday
                            DayOfWeek.SATURDAY -> R.string.saturday
                            DayOfWeek.SUNDAY -> R.string.sunday
                        }

                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = { onDateSelected(date) },
                            shapes = shape,
                            colors = ToggleButtonDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            border = null,
                            modifier = Modifier
                                .weight(1f)
                                .height(45.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(dayNameRes),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (dayOffset in 0..6) {
                        val date = weekStart.plusDays(dayOffset.toLong())

                        val targetWeight = when {
                            activeIndex == -1 -> 1f
                            activeIndex == dayOffset -> 1.25f
                            activeIndex == 0 && dayOffset == 1 -> 0.75f
                            activeIndex == 6 && dayOffset == 5 -> 0.75f
                            activeIndex == dayOffset - 1 || activeIndex == dayOffset + 1 -> 0.875f
                            else -> 1f
                        }

                        val animatedWeight by animateFloatAsState(
                            targetValue = targetWeight,
                            animationSpec = tween(durationMillis = 200),
                            label = "weightAnim"
                        )

                        Box(
                            modifier = Modifier.weight(animatedWeight),
                            contentAlignment = Alignment.Center
                        ) {
                            CalendarDayItem(
                                date = date,
                                isSelected = date == selectedDate,
                                isSimulatedPress = simulatedPressIndex == dayOffset,
                                interactionSource = interactionSources[dayOffset],
                                onClick = { onDateSelected(date) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarDayItem(
    date: LocalDate,
    isSelected: Boolean,
    isSimulatedPress: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onClick: () -> Unit
) {
    val isInteractionPressed by interactionSource.collectIsPressedAsState()
    val isPressed = isInteractionPressed || isSimulatedPress

    val backgroundColor by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "bgColor"
    )
    val contentColor by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        label = "contentColor"
    )
    val cornerRadius by animateIntAsState(
        targetValue = if (isPressed) 12 else 32,
        animationSpec = tween(durationMillis = 200),
        label = "corner"
    )

    val isToday = date == LocalDate.now()
    val dayInitial = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> R.string.day_short_mon
        DayOfWeek.TUESDAY -> R.string.day_short_tue
        DayOfWeek.WEDNESDAY -> R.string.day_short_wed
        DayOfWeek.THURSDAY -> R.string.day_short_thu
        DayOfWeek.FRIDAY -> R.string.day_short_fri
        DayOfWeek.SATURDAY -> R.string.day_short_sat
        DayOfWeek.SUNDAY -> R.string.day_short_sun
        else -> R.string.unknown
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(cornerRadius.dp))
            .background(backgroundColor)
            .then(
                if (isToday) Modifier.border(
                    1.dp,
                    MaterialTheme.colorScheme.primary,
                    RoundedCornerShape(cornerRadius.dp)
                )
                else Modifier
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(dayInitial),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = contentColor
        )
    }
}