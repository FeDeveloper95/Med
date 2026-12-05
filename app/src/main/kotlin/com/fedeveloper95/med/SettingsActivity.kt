@file:OptIn(
    androidx.compose.ui.text.ExperimentalTextApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.fedeveloper95.med

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fedeveloper95.med.BuildConfig
import com.fedeveloper95.med.elements.SettingsActivity.OrderPopup
import com.fedeveloper95.med.elements.SettingsActivity.StartWeekPopup
import com.fedeveloper95.med.services.AppLockManager
import com.fedeveloper95.med.services.InventoryPrefs
import com.fedeveloper95.med.ui.theme.GoogleSansFlex
import com.fedeveloper95.med.ui.theme.MedTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLockManager.init(application)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("med_settings", MODE_PRIVATE) }
            val savedTheme = prefs.getInt(PREF_THEME, THEME_SYSTEM)
            var currentThemeOverride by remember { mutableIntStateOf(savedTheme) }

            Crossfade(
                targetState = currentThemeOverride,
                animationSpec = tween(durationMillis = 350),
                label = "theme_fade"
            ) { animatedTheme ->
                MedTheme(themeOverride = animatedTheme) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        SettingsScreen(
                            onBack = { finish() },
                            currentTheme = animatedTheme,
                            onThemeChanged = { newTheme -> currentThemeOverride = newTheme }
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("LocalContextGetResourceValueCall", "ContextCastToActivity")
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    currentTheme: Int,
    onThemeChanged: (Int) -> Unit
) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val haptic = LocalHapticFeedback.current
    val prefs = remember { context.getSharedPreferences("med_settings", Context.MODE_PRIVATE) }

    LaunchedEffect(activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            activity.window?.insetsController?.setSystemBarsAppearance(
                WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND,
                WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND
            )
        }
    }

    var weekStart by remember {
        mutableStateOf(prefs.getString(PREF_WEEK_START, "monday") ?: "monday")
    }

    var sortOrder by remember { mutableStateOf(prefs.getString(PREF_SORT_ORDER, "time") ?: "time") }
    var appLockEnabled by remember {
        mutableStateOf(prefs.getBoolean("pref_app_lock", false))
    }
    var showInventoryTab by remember {
        mutableStateOf(InventoryPrefs.showTab(prefs))
    }

    var showWeekStartDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }

    val appInfo = remember {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val version = pInfo.versionName ?: "1.0"
            val build =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pInfo.longVersionCode else pInfo.versionCode.toLong()
            context.getString(R.string.version_format, version, build)
        } catch (e: Exception) {
            context.getString(R.string.unknown)
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val appBarTypography = MaterialTheme.typography.copy(
        headlineMedium = MaterialTheme.typography.displaySmall.copy(
            fontFamily = GoogleSansFlex,
            fontWeight = FontWeight.Normal
        ),
        titleLarge = MaterialTheme.typography.titleLarge.copy(
            fontFamily = GoogleSansFlex,
            fontWeight = FontWeight.Normal
        )
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Scaffold(
            topBar = {
                MaterialTheme(typography = appBarTypography) {
                    LargeTopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.settings_title),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp)) {
                                ExpressiveIconButton(
                                    onClick = onBack,
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.discard),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        },
                        scrollBehavior = scrollBehavior,
                        colors = TopAppBarDefaults.largeTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
            },
            containerColor = Color.Transparent,
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) { padding ->
            LazyColumn(
                contentPadding = padding,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }

                item {
                    Text(
                        text = stringResource(R.string.backup_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        WearSegmentedItem(
                            icon = Icons.Rounded.CloudSync,
                            title = stringResource(R.string.backup_title),
                            subtitle = stringResource(R.string.backup_settings_desc),
                            containerColor = Color(0xFFA1C9FF),
                            iconColor = Color(0xFF0641A0),
                            index = 0,
                            count = 1,
                            onClick = {
                                val intent = Intent(context, BackupSettingsActivity::class.java)
                                context.startActivity(intent)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                item {
                    Text(
                        text = stringResource(R.string.settings_header_customization),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        SegmentedListItem(
                            selected = false,
                            onClick = {},
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 4),
                            content = {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFfcbd00)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Palette,
                                            contentDescription = null,
                                            tint = Color(0xFF6d3a01),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 8.dp)
                                    ) {
                                        ToggleButton(
                                            checked = currentTheme == THEME_SYSTEM,
                                            onCheckedChange = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onThemeChanged(THEME_SYSTEM)
                                                prefs.edit().putInt(PREF_THEME, THEME_SYSTEM).apply()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(40.dp),
                                            shapes = ToggleButtonShapes(
                                                shape = RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 15, bottomEndPercent = 15),
                                                pressedShape = RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 15, bottomEndPercent = 15),
                                                checkedShape = RoundedCornerShape(50)
                                            ),
                                            colors = ToggleButtonDefaults.colors(
                                                containerColor = Color.Transparent,
                                                checkedContainerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            border = if (currentTheme == THEME_SYSTEM) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Smartphone, contentDescription = null, modifier = Modifier.size(20.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(stringResource(R.string.settings_theme_system), fontFamily = GoogleSansFlex)
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            ToggleButton(
                                                checked = currentTheme == THEME_DARK,
                                                onCheckedChange = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onThemeChanged(THEME_DARK)
                                                    prefs.edit().putInt(PREF_THEME, THEME_DARK).apply()
                                                },
                                                shapes = ToggleButtonShapes(
                                                    shape = RoundedCornerShape(topStartPercent = 15, bottomStartPercent = 50, topEndPercent = 15, bottomEndPercent = 15),
                                                    pressedShape = RoundedCornerShape(topStartPercent = 15, bottomStartPercent = 50, topEndPercent = 15, bottomEndPercent = 15),
                                                    checkedShape = RoundedCornerShape(50)
                                                ),
                                                colors = ToggleButtonDefaults.colors(
                                                    containerColor = Color.Transparent,
                                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                border = if (currentTheme == THEME_DARK) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.weight(1f).height(40.dp)
                                            ) {
                                                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(20.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(stringResource(R.string.settings_theme_dark), fontFamily = GoogleSansFlex)
                                                }
                                            }

                                            ToggleButton(
                                                checked = currentTheme == THEME_LIGHT,
                                                onCheckedChange = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onThemeChanged(THEME_LIGHT)
                                                    prefs.edit().putInt(PREF_THEME, THEME_LIGHT).apply()
                                                },
                                                shapes = ToggleButtonShapes(
                                                    shape = RoundedCornerShape(topStartPercent = 15, bottomStartPercent = 15, topEndPercent = 15, bottomEndPercent = 50),
                                                    pressedShape = RoundedCornerShape(topStartPercent = 15, bottomStartPercent = 15, topEndPercent = 15, bottomEndPercent = 50),
                                                    checkedShape = RoundedCornerShape(50)
                                                ),
                                                colors = ToggleButtonDefaults.colors(
                                                    containerColor = Color.Transparent,
                                                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                border = if (currentTheme == THEME_LIGHT) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.weight(1f).height(40.dp)
                                            ) {
                                                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Rounded.LightMode, contentDescription = null, modifier = Modifier.size(20.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(stringResource(R.string.settings_theme_light), fontFamily = GoogleSansFlex)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        )

                        SettingsSegmentedItem(
                            icon = Icons.Rounded.Event,
                            title = stringResource(R.string.settings_week_start_title),
                            subtitle = if (weekStart == "monday") stringResource(R.string.monday) else stringResource(R.string.sunday),
                            containerColor = Color(0xFFffb683),
                            iconColor = Color(0xFF753403),
                            index = 1,
                            count = 4,
                            onClick = { showWeekStartDialog = true }
                        )

                        SettingsSegmentedItem(
                            icon = Icons.Rounded.Sort,
                            title = stringResource(R.string.settings_sort_order_title),
                            subtitle = if (sortOrder == "time") stringResource(R.string.settings_sort_order_time) else stringResource(R.string.settings_sort_order_custom),
                            containerColor = Color(0xFF40C4FF),
                            iconColor = Color(0xFF003B5C),
                            index = 2,
                            count = 4,
                            onClick = { showSortDialog = true }
                        )

                        val handleInventoryTabToggle = { isChecked: Boolean ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showInventoryTab = isChecked
                            prefs.edit().putBoolean(InventoryPrefs.KEY_SHOW_TAB, isChecked).apply()
                        }

                        SettingsSegmentedItem(
                            icon = ImageVector.vectorResource(R.drawable.ic_inventory),
                            title = stringResource(R.string.inventory_master_toggle_tab_title),
                            subtitle = stringResource(R.string.inventory_master_toggle_desc),
                            containerColor = Color(0xFF80DA88),
                            iconColor = Color(0xFF00522C),
                            index = 3,
                            count = 4,
                            onClick = { handleInventoryTabToggle(!showInventoryTab) },
                            trailingContent = {
                                Switch(
                                    checked = showInventoryTab,
                                    onCheckedChange = handleInventoryTabToggle,
                                    thumbContent = {
                                        if (showInventoryTab) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(SwitchDefaults.IconSize),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(SwitchDefaults.IconSize),
                                            )
                                        }
                                    }
                                )
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                item {
                    Text(
                        text = stringResource(R.string.settings_header_preferences),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        SettingsSegmentedItem(
                            icon = Icons.Rounded.NotificationsActive,
                            title = stringResource(R.string.settings_notifications_title),
                            subtitle = stringResource(R.string.settings_notifications_desc),
                            containerColor = Color(0xFFffb4ab),
                            iconColor = Color(0xFF690005),
                            index = 0,
                            count = 5,
                            onClick = {
                                val intent = Intent(context, NotificationsSettingsActivity::class.java)
                                context.startActivity(intent)
                            }
                        )

                        SettingsSegmentedItem(
                            icon = ImageVector.vectorResource(R.drawable.ic_quick_actions),
                            title = stringResource(R.string.settings_presets_title),
                            subtitle = stringResource(R.string.settings_presets_desc),
                            containerColor = Color(0xFF80da88),
                            iconColor = Color(0xFF00522c),
                            index = 1,
                            count = 5,
                            onClick = {
                                val intent = Intent(context, QuickActionsSettingsActivity::class.java)
                                context.startActivity(intent)
                            }
                        )

                        SettingsSegmentedItem(
                            icon = ImageVector.vectorResource(R.drawable.ic_inventory),
                            title = stringResource(R.string.settings_inventory_title),
                            subtitle = stringResource(R.string.inventory_manage_stock_header),
                            containerColor = Color(0xFF40C4FF),
                            iconColor = Color(0xFF003B5C),
                            index = 2,
                            count = 5,
                            onClick = {
                                val intent = Intent(context, InventorySettingsActivity::class.java)
                                context.startActivity(intent)
                            }
                        )

                        val handleAppLockToggle = { isChecked: Boolean ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isChecked) {
                                AppLockManager.authenticate(
                                    activity,
                                    activity.getString(R.string.unlock_to_enable)
                                ) {
                                    appLockEnabled = true
                                    prefs.edit().putBoolean("pref_app_lock", true).apply()
                                }
                            } else {
                                appLockEnabled = false
                                prefs.edit().putBoolean("pref_app_lock", false).apply()
                            }
                        }

                        SettingsSegmentedItem(
                            icon = Icons.Rounded.Lock,
                            title = stringResource(R.string.settings_app_lock_title),
                            subtitle = stringResource(R.string.settings_app_lock_desc),
                            containerColor = Color(0xFFFCBD00),
                            iconColor = Color(0xFF6D3A01),
                            index = 3,
                            count = 5,
                            onClick = { handleAppLockToggle(!appLockEnabled) },
                            trailingContent = {
                                Switch(
                                    checked = appLockEnabled,
                                    onCheckedChange = handleAppLockToggle,
                                    thumbContent = {
                                        if (appLockEnabled) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(SwitchDefaults.IconSize),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(SwitchDefaults.IconSize),
                                            )
                                        }
                                    }
                                )
                            }
                        )

                        SettingsSegmentedItem(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.settings_advanced_title),
                            subtitle = stringResource(R.string.settings_advanced_desc),
                            containerColor = Color(0xFFC7C7C7),
                            iconColor = Color(0xFF2C2C2C),
                            index = 4,
                            count = 5,
                            onClick = {
                                val intent = Intent(context, AdvancedSettingsActivity::class.java)
                                context.startActivity(intent)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                item {
                    val showLanguage = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    val showWearOS = BuildConfig.FLAVOR != "foss"
                    val moreCount = (if (showLanguage) 1 else 0) + (if (showWearOS) 1 else 0)
                    var moreIndex = 0

                    if (moreCount > 0) {
                        Text(
                            text = stringResource(R.string.settings_header_more),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = GoogleSansFlex,
                                fontWeight = FontWeight.Normal
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                            if (showLanguage) {
                                SettingsSegmentedItem(
                                    icon = Icons.Rounded.Language,
                                    title = stringResource(R.string.settings_language_title),
                                    subtitle = stringResource(R.string.settings_language_desc),
                                    containerColor = Color(0xFFD9BAFD),
                                    iconColor = Color(0xFF5629A4),
                                    index = moreIndex++,
                                    count = moreCount,
                                    onClick = {
                                        try {
                                            val intent = Intent(
                                                Settings.ACTION_APP_LOCALE_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            )
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    }
                                )
                            }

                            if (showWearOS) {
                                SettingsSegmentedItem(
                                    icon = Icons.Rounded.Watch,
                                    title = stringResource(R.string.settings_wearos_title),
                                    subtitle = stringResource(R.string.settings_wearos_desc),
                                    containerColor = Color(0xFF67D4FF),
                                    iconColor = Color(0xFF004E5D),
                                    index = moreIndex++,
                                    count = moreCount,
                                    onClick = {
                                        val intent = Intent(context, WearSettingsActivity::class.java)
                                        context.startActivity(intent)
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.settings_header_info),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        SettingsSegmentedItem(
                            icon = Icons.Rounded.Info,
                            title = stringResource(R.string.settings_version_title),
                            subtitle = appInfo,
                            containerColor = Color(0xFFa1c9ff),
                            iconColor = Color(0xFF0641a0),
                            index = 0,
                            count = 4,
                            onClick = {
                                try {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                                    ).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        )

                        SettingsSegmentedItem(
                            icon = Icons.Rounded.Code,
                            title = stringResource(R.string.settings_developer_title),
                            subtitle = stringResource(R.string.settings_developer_name),
                            containerColor = Color(0xFFc7c7c7),
                            iconColor = Color(0xFF474747),
                            index = 1,
                            count = 4,
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/FeDeveloper95")
                                )
                                context.startActivity(intent)
                            }
                        )

                        SettingsSegmentedItem(
                            icon = Icons.Rounded.BugReport,
                            title = stringResource(R.string.settings_report_title),
                            subtitle = stringResource(R.string.settings_report_desc),
                            containerColor = Color(0xFFffb3ae),
                            iconColor = Color(0xFF8a1a16),
                            index = 2,
                            count = 4,
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/fedeveloper95"))
                                context.startActivity(intent)
                            }
                        )

                        SettingsSegmentedItem(
                            icon = ImageVector.vectorResource(R.drawable.ic_phone_update),
                            title = stringResource(R.string.settings_check_updates_title),
                            subtitle = stringResource(R.string.settings_check_updates_desc),
                            containerColor = Color(0xFF67d4ff),
                            iconColor = Color(0xFF004e5d),
                            index = 3,
                            count = 4,
                            onClick = {
                                context.startActivity(Intent(context, UpdaterActivity::class.java))
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }
        }
    }

    if (showWeekStartDialog) {
        StartWeekPopup(
            selectedIndex = if (weekStart == "monday") 0 else 1,
            onOptionSelected = { index ->
                weekStart = if (index == 0) "monday" else "sunday"
                prefs.edit().putString(PREF_WEEK_START, weekStart).apply()
                showWeekStartDialog = false
            },
            onDismiss = { showWeekStartDialog = false }
        )
    }

    if (showSortDialog) {
        OrderPopup(
            selectedIndex = if (sortOrder == "time") 0 else 1,
            onOptionSelected = { index ->
                sortOrder = if (index == 0) "time" else "custom"
                prefs.edit().putString(PREF_SORT_ORDER, sortOrder).apply()
                showSortDialog = false
            },
            onDismiss = { showSortDialog = false }
        )
    }
}

@Composable
fun SettingsSegmentedItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    containerColor: Color,
    iconColor: Color,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    trailingContent: @Composable (() -> Unit)? = null
) {
    SegmentedListItem(
        selected = false,
        onClick = onClick,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        content = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = GoogleSansFlex,
                        fontWeight = FontWeight.Normal,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Normal,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (trailingContent != null) {
                    Spacer(modifier = Modifier.width(16.dp))
                    trailingContent()
                }
            }
        }
    )
}