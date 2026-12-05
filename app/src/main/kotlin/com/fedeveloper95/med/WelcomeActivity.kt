@file:OptIn(
    ExperimentalTextApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3WindowSizeClassApi::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class
)

package com.fedeveloper95.med

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowInsetsController
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedToggleButton
import androidx.compose.material3.OutlinedToggleButtonDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.fedeveloper95.med.elements.MainActivity.Tabs.You.AllergiesBottomSheet
import com.fedeveloper95.med.elements.MainActivity.Tabs.You.BloodTypeBottomSheet
import com.fedeveloper95.med.elements.MainActivity.Tabs.You.DateOfBirthBottomSheet
import com.fedeveloper95.med.elements.MainActivity.Tabs.You.HeightBottomSheet
import com.fedeveloper95.med.elements.MainActivity.Tabs.You.ProfileBottomSheet
import com.fedeveloper95.med.elements.MainActivity.Tabs.You.WeightBottomSheet
import com.fedeveloper95.med.services.Backup
import com.fedeveloper95.med.services.BackupPrefs
import com.fedeveloper95.med.services.CsvImportException
import com.fedeveloper95.med.services.ImportMode
import com.fedeveloper95.med.services.InventoryPrefs
import com.fedeveloper95.med.ui.theme.GoogleSansFlex
import com.fedeveloper95.med.ui.theme.MedTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class WelcomePageId { Welcome, Backup, Permissions, Profile, Preferences, Features, Done }

private class WelcomePageSpec(
    val id: WelcomePageId,
    val thin: String,
    val bold: String,
    val subtitle: String,
    val badgeIcon: ImageVector?,
    val badgeRes: Int
)

private enum class FoldPosture { None, Book, Tabletop }

private class FoldInfo(
    val posture: FoldPosture,
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

private val NoFold = FoldInfo(FoldPosture.None, 0, 0, 0, 0)

private sealed interface PaneMode {
    data object Single : PaneMode
    data class Split(val firstWidth: Dp?, val gap: Dp, val hinge: Boolean) : PaneMode
    data class Tabletop(val topHeight: Dp, val gap: Dp) : PaneMode
}

class WelcomeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("med_settings", MODE_PRIVATE)
        val isFirstRun = prefs.getBoolean("is_first_run", true)
        val forceShow = intent.getBooleanExtra("FORCE_SHOW", false)

        val currentVersionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }
        val lastWelcomeVersion = prefs.getString("last_welcome_version", null)
        val isUpdated = lastWelcomeVersion != currentVersionName

        if (!isFirstRun && !forceShow && !isUpdated) {
            finishOnboarding()
            return
        }

        enableEdgeToEdge()

        val fullFlowSeen = prefs.getBoolean("welcome_full_seen", false)
        val updateOnly = !isFirstRun && !forceShow && fullFlowSeen

        setContent {
            var theme by remember { mutableIntStateOf(prefs.getInt(PREF_THEME, THEME_SYSTEM)) }
            MedTheme(themeOverride = theme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WelcomeScreen(
                        updateOnly = updateOnly,
                        onThemeChanged = { theme = it },
                        onFinished = {
                            prefs.edit()
                                .putBoolean("is_first_run", false)
                                .putBoolean("welcome_full_seen", fullFlowSeen || !updateOnly)
                                .putString("last_welcome_version", currentVersionName)
                                .apply()
                            if (forceShow) {
                                finish()
                            } else {
                                finishOnboarding()
                            }
                        }
                    )
                }
            }
        }
    }

    private fun finishOnboarding() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}

@Composable
private fun rememberFoldInfo(): FoldInfo {
    val context = LocalContext.current
    val activity = context as? Activity
    var info by remember { mutableStateOf(NoFold) }

    LaunchedEffect(activity) {
        if (activity != null) {
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { layoutInfo ->
                val fold = layoutInfo.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                info = when {
                    fold == null -> NoFold

                    fold.orientation == FoldingFeature.Orientation.HORIZONTAL &&
                            fold.state == FoldingFeature.State.HALF_OPENED ->
                        FoldInfo(
                            FoldPosture.Tabletop,
                            fold.bounds.left,
                            fold.bounds.top,
                            fold.bounds.width(),
                            fold.bounds.height()
                        )

                    fold.orientation == FoldingFeature.Orientation.VERTICAL && fold.isSeparating ->
                        FoldInfo(
                            FoldPosture.Book,
                            fold.bounds.left,
                            fold.bounds.top,
                            fold.bounds.width(),
                            fold.bounds.height()
                        )

                    else -> NoFold
                }
            }
        }
    }
    return info
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

private fun canUseFullScreen(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
    } else {
        true
    }

private fun canUseExactAlarms(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    } else {
        true
    }

private fun canInstallPackages(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

private fun openSettingsSafely(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        e.printStackTrace()
    }
}

private fun segmentShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) 20.dp else 4.dp
    val bottom = if (index == count - 1) 20.dp else 4.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun WelcomeScreen(
    updateOnly: Boolean,
    onThemeChanged: (Int) -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    LaunchedEffect(activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            activity.window?.insetsController?.setSystemBarsAppearance(
                WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND,
                WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND
            )
        }
    }

    val sizeClass = calculateWindowSizeClass(activity)
    val fold = rememberFoldInfo()
    val compactHeight = sizeClass.heightSizeClass == WindowHeightSizeClass.Compact
    val wide = sizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    val ids = remember(updateOnly) {
        if (updateOnly) {
            listOf(WelcomePageId.Welcome, WelcomePageId.Features, WelcomePageId.Done)
        } else {
            listOf(
                WelcomePageId.Welcome,
                WelcomePageId.Backup,
                WelcomePageId.Permissions,
                WelcomePageId.Profile,
                WelcomePageId.Preferences,
                WelcomePageId.Features,
                WelcomePageId.Done
            )
        }
    }

    val thinFamily = remember {
        FontFamily(
            Font(
                resId = R.font.sans_flex,
                variationSettings = FontVariation.Settings(
                    FontVariation.slant(-9f),
                    FontVariation.width(111f),
                    FontVariation.weight(333),
                    FontVariation.Setting("GRAD", 100f),
                    FontVariation.Setting("ROND", 100f)
                )
            )
        )
    }

    val specs = ids.map { id ->
        when (id) {
            WelcomePageId.Welcome -> WelcomePageSpec(
                id,
                stringResource(R.string.welcome_to),
                stringResource(R.string.app_name),
                stringResource(R.string.welcome_preparing_subtitle),
                null,
                R.drawable.ic_ten_sided_cookie
            )

            WelcomePageId.Backup -> WelcomePageSpec(
                id,
                stringResource(R.string.welcome_backup_thin),
                stringResource(R.string.welcome_backup_bold),
                stringResource(R.string.welcome_backup_intro),
                Icons.Rounded.CloudSync,
                R.drawable.ic_twelve_sided_cookie
            )

            WelcomePageId.Permissions -> WelcomePageSpec(
                id,
                stringResource(R.string.perm_required),
                stringResource(R.string.perm_permissions),
                stringResource(R.string.perm_intro_text),
                Icons.Rounded.Notifications,
                R.drawable.ic_pentagon
            )

            WelcomePageId.Profile -> WelcomePageSpec(
                id,
                stringResource(R.string.personal_data_title),
                stringResource(R.string.personal_data_header),
                stringResource(R.string.personal_data_intro),
                Icons.Rounded.Person,
                R.drawable.ic_ghost
            )

            WelcomePageId.Preferences -> WelcomePageSpec(
                id,
                stringResource(R.string.welcome_prefs_thin),
                stringResource(R.string.welcome_prefs_bold),
                stringResource(R.string.welcome_prefs_intro),
                Icons.Rounded.Palette,
                R.drawable.ic_nine_sided_cookie
            )

            WelcomePageId.Features -> WelcomePageSpec(
                id,
                stringResource(R.string.feat_discover),
                stringResource(R.string.feat_features),
                stringResource(R.string.feat_intro),
                ImageVector.vectorResource(R.drawable.ic_quick_actions),
                R.drawable.ic_ten_sided_cookie
            )

            WelcomePageId.Done -> WelcomePageSpec(
                id,
                stringResource(R.string.welcome_done_thin),
                stringResource(R.string.welcome_done_bold),
                stringResource(R.string.welcome_done_intro),
                Icons.Rounded.CheckCircle,
                R.drawable.ic_pentagon
            )
        }
    }

    val pagerState = rememberPagerState(pageCount = { ids.size })
    val current = pagerState.currentPage
    val isFirstPage = current == 0
    val isLastPage = current == ids.size - 1

    val goTo: (Int) -> Unit = { target ->
        scope.launch { pagerState.animateScrollToPage(target.coerceIn(0, ids.size - 1)) }
    }
    val goNext: () -> Unit = {
        if (isLastPage) onFinished() else goTo(current + 1)
    }
    val goBack: () -> Unit = {
        if (!isFirstPage) goTo(current - 1)
    }

    BackHandler(enabled = !isFirstPage) { goBack() }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    val mode: PaneMode = when {
        fold.posture == FoldPosture.Tabletop -> PaneMode.Tabletop(
            topHeight = with(density) { fold.top.toDp() },
            gap = with(density) { fold.height.toDp() }
        )

        fold.posture == FoldPosture.Book -> PaneMode.Split(
            firstWidth = with(density) { fold.left.toDp() },
            gap = with(density) { fold.width.toDp() },
            hinge = true
        )

        wide || compactHeight -> PaneMode.Split(firstWidth = null, gap = 24.dp, hinge = false)

        else -> PaneMode.Single
    }

    val titleSize = if (compactHeight || mode is PaneMode.Tabletop) 34.sp else 48.sp
    val rootInsets = when (mode) {
        is PaneMode.Tabletop -> Modifier
        is PaneMode.Split -> if (mode.hinge) {
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
        } else {
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
        }

        PaneMode.Single -> Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
    }
    val foldMode = mode is PaneMode.Tabletop || (mode is PaneMode.Split && mode.hinge)
    val contentWidth = if (foldMode) Modifier else Modifier.widthIn(max = 1200.dp)

    val header: @Composable () -> Unit = {
        WelcomeHeader(
            specs = specs,
            index = current,
            thinFamily = thinFamily,
            titleSize = titleSize,
            badgeSize = when {
                compactHeight -> 64.dp
                mode == PaneMode.Single -> 96.dp
                else -> 160.dp
            },
            centered = mode is PaneMode.Tabletop
        )
    }

    val body: @Composable () -> Unit = {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            pageSpacing = 16.dp,
            verticalAlignment = Alignment.Top
        ) { page ->
            WelcomePageBody(
                id = ids[page],
                refreshKey = current,
                heroSize = if (compactHeight) 160.dp else if (mode == PaneMode.Single) 240.dp else 320.dp,
                onThemeChanged = onThemeChanged,
                onGoToPage = { target ->
                    val index = ids.indexOf(target)
                    if (index >= 0) goTo(index)
                }
            )
        }
    }

    val footer: @Composable () -> Unit = {
        WelcomeFooter(
            count = ids.size,
            current = current,
            isFirstPage = isFirstPage,
            isLastPage = isLastPage,
            buttonHeight = if (compactHeight) 56.dp else 64.dp,
            onBack = goBack,
            onNext = goNext,
            onSkip = { goTo(ids.size - 1) }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp) {
                    when {
                        event.key == Key.PageDown || (event.isAltPressed && event.key == Key.DirectionRight) -> {
                            goNext()
                            true
                        }

                        event.key == Key.PageUp || (event.isAltPressed && event.key == Key.DirectionLeft) -> {
                            goBack()
                            true
                        }

                        else -> false
                    }
                } else {
                    false
                }
            }
            .then(rootInsets),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(modifier = contentWidth.fillMaxSize()) {
            when (mode) {
                PaneMode.Single -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp)
                    ) {
                        Spacer(modifier = Modifier.height(24.dp))
                        header()
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(modifier = Modifier.weight(1f)) { body() }
                        Spacer(modifier = Modifier.height(8.dp))
                        footer()
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                is PaneMode.Split -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (mode.firstWidth != null) Modifier.width(mode.firstWidth)
                                    else Modifier.weight(1f)
                                )
                                .fillMaxHeight()
                                .padding(24.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            header()
                        }
                        if (mode.gap > 0.dp) Spacer(modifier = Modifier.width(mode.gap))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(24.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) { body() }
                            Spacer(modifier = Modifier.height(8.dp))
                            footer()
                        }
                    }
                }

                is PaneMode.Tabletop -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(mode.topHeight)
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                                )
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            header()
                        }
                        Spacer(modifier = Modifier.height(mode.gap))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                                )
                                .padding(24.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) { body() }
                            Spacer(modifier = Modifier.height(8.dp))
                            footer()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeHeader(
    specs: List<WelcomePageSpec>,
    index: Int,
    thinFamily: FontFamily,
    titleSize: TextUnit,
    badgeSize: Dp,
    centered: Boolean
) {
    val thinStyle = TextStyle(fontFamily = thinFamily, fontSize = titleSize)
    val align = if (centered) TextAlign.Center else TextAlign.Start
    val horizontal = if (centered) Alignment.CenterHorizontally else Alignment.Start

    Crossfade(
        targetState = index,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "welcomeHeader"
    ) { page ->
        val spec = specs[page]
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = horizontal
        ) {
            if (spec.badgeIcon != null) {
                RotatingBadge(
                    badgeRes = spec.badgeRes,
                    icon = spec.badgeIcon,
                    size = badgeSize
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            Text(
                text = spec.thin,
                style = thinStyle,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = align,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = spec.bold,
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.Bold,
                fontSize = titleSize,
                lineHeight = titleSize * 1.17f,
                color = MaterialTheme.colorScheme.primary,
                textAlign = align,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = GoogleSansFlex),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = align,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RotatingBadge(badgeRes: Int, icon: ImageVector, size: Dp) {
    val transition = rememberInfiniteTransition(label = "badgeRotation")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(30000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "badgeAngle"
    )
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = badgeRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .fillMaxSize()
                .rotate(rotation)
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(size / 2)
        )
    }
}

@Composable
private fun WelcomeFooter(
    count: Int,
    current: Int,
    isFirstPage: Boolean,
    isLastPage: Boolean,
    buttonHeight: Dp,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val commonAnimSpec = tween<Float>(durationMillis = 200, easing = FastOutSlowInEasing)
    val backInteractionSource = remember { MutableInteractionSource() }
    val nextInteractionSource = remember { MutableInteractionSource() }

    val backWeight by animateFloatAsState(
        targetValue = if (isFirstPage) 0.0001f else 1f,
        animationSpec = commonAnimSpec,
        label = "backWeight"
    )
    val spacerWeight by animateFloatAsState(
        targetValue = if (isFirstPage) 0.0001f else 0.05f,
        animationSpec = commonAnimSpec,
        label = "spacerWeight"
    )
    val backAlpha by animateFloatAsState(
        targetValue = if (isFirstPage) 0f else 1f,
        animationSpec = commonAnimSpec,
        label = "backAlpha"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepIndicator(count = count, current = current, modifier = Modifier.weight(1f))
            if (!isLastPage) {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)
                ) {
                    Text(
                        text = stringResource(R.string.welcome_skip),
                        fontFamily = GoogleSansFlex,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(buttonHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(backWeight)
                    .fillMaxHeight()
                    .alpha(backAlpha)
            ) {
                WelcomeExpressiveButton(
                    text = stringResource(R.string.back),
                    onClick = onBack,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxSize(),
                    isOutlined = true,
                    interactionSource = backInteractionSource
                )
            }
            Spacer(modifier = Modifier.weight(spacerWeight))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                WelcomeExpressiveButton(
                    text = if (isLastPage) stringResource(R.string.get_started) else stringResource(R.string.next),
                    onClick = onNext,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.fillMaxSize(),
                    interactionSource = nextInteractionSource
                )
            }
        }
    }
}

@Composable
private fun StepIndicator(count: Int, current: Int, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.welcome_step_format, current + 1, count)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            val selected = index == current
            val width by animateDpAsState(
                targetValue = if (selected) 28.dp else 8.dp,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "dotWidth"
            )
            val color by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "dotColor"
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width.coerceAtLeast(0.dp))
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun WelcomePageBody(
    id: WelcomePageId,
    refreshKey: Int,
    heroSize: Dp,
    onThemeChanged: (Int) -> Unit,
    onGoToPage: (WelcomePageId) -> Unit
) {
    when (id) {
        WelcomePageId.Welcome -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            RotatingShapeContainer(modifier = Modifier.size(heroSize))
        }

        WelcomePageId.Backup -> BackupPageBody(onThemeChanged = onThemeChanged)
        WelcomePageId.Permissions -> PermissionsPageBody()
        WelcomePageId.Profile -> ProfilePageBody()
        WelcomePageId.Preferences -> PreferencesPageBody(onThemeChanged = onThemeChanged)
        WelcomePageId.Features -> FeaturesPageBody()
        WelcomePageId.Done -> DonePageBody(refreshKey = refreshKey, onGoToPage = onGoToPage)
    }
}

@Composable
private fun BackupPageBody(onThemeChanged: (Int) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val backupPrefs = remember { BackupPrefs.prefs(context) }
    val settingsPrefs = remember { context.getSharedPreferences("med_settings", Context.MODE_PRIVATE) }

    var folderName by remember {
        mutableStateOf(
            if (backupPrefs.getBoolean(BackupPrefs.KEY_LOCAL, false) && BackupPrefs.localUri(context) != null) {
                BackupPrefs.localFolderName(context)
            } else {
                null
            }
        )
    }
    var webDavUrl by remember {
        mutableStateOf(
            if (backupPrefs.getBoolean(BackupPrefs.KEY_WEBDAV, false)) BackupPrefs.webDavUrl(context) else ""
        )
    }
    var restored by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var showWebDavDialog by remember { mutableStateOf(false) }

    fun syncNow() {
        scope.launch {
            busy = true
            val ok = withContext(Dispatchers.IO) { Backup.syncAll(context, "all", true) }
            busy = false
            if (ok) {
                onThemeChanged(settingsPrefs.getInt(PREF_THEME, THEME_SYSTEM))
                Toast.makeText(context, R.string.backup_sync_done, Toast.LENGTH_SHORT).show()
            } else {
                val error = BackupPrefs.lastError(context)
                Toast.makeText(
                    context,
                    if (error != null) context.getString(R.string.backup_last_error, error)
                    else context.getString(R.string.backup_sync_failed),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                try {
                    val pending = Backup.readImport(context, uri)
                    Backup.applyImport(context, pending, ImportMode.Merge)
                    restored = true
                    onThemeChanged(settingsPrefs.getInt(PREF_THEME, THEME_SYSTEM))
                    Toast.makeText(context, R.string.backup_import_success, Toast.LENGTH_SHORT).show()
                } catch (e: CsvImportException) {
                    Toast.makeText(
                        context,
                        e.message ?: context.getString(R.string.import_error),
                        Toast.LENGTH_LONG
                    ).show()
                } catch (e: Exception) {
                    Toast.makeText(context, R.string.backup_import_invalid, Toast.LENGTH_LONG).show()
                }
                busy = false
            }
        }
    }

    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
            backupPrefs.edit()
                .putString(BackupPrefs.KEY_LOCAL_URI, uri.toString())
                .putBoolean(BackupPrefs.KEY_LOCAL, true)
                .putBoolean(BackupPrefs.KEY_ENABLED, true)
                .apply()
            folderName = BackupPrefs.localFolderName(context)
            Backup.onConfigChanged(context)
            syncNow()
        }
    }

    if (showWebDavDialog) {
        var url by remember { mutableStateOf(BackupPrefs.webDavUrl(context)) }
        var user by remember { mutableStateOf(BackupPrefs.webDavUser(context)) }
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWebDavDialog = false },
            title = { Text(text = stringResource(R.string.backup_webdav_title), fontFamily = GoogleSansFlex) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text(stringResource(R.string.backup_webdav_url)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = user,
                        onValueChange = { user = it },
                        label = { Text(stringResource(R.string.backup_webdav_user)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text(stringResource(R.string.backup_webdav_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = url.isNotBlank(),
                    onClick = {
                        BackupPrefs.setWebDav(context, url, user, if (pass.isEmpty()) null else pass)
                        backupPrefs.edit()
                            .putBoolean(BackupPrefs.KEY_WEBDAV, true)
                            .putBoolean(BackupPrefs.KEY_ENABLED, true)
                            .apply()
                        webDavUrl = url.trim()
                        showWebDavDialog = false
                        Backup.onConfigChanged(context)
                        syncNow()
                    }
                ) {
                    Text(stringResource(R.string.save_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showWebDavDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val loading: @Composable () -> Unit = {
        LoadingIndicator(modifier = Modifier.size(40.dp))
    }
    val check: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
    }
    val chevron: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        WelcomeSegmentedItem(
            icon = Icons.Rounded.CloudDownload,
            iconColor = Color(0xFF67D4FF),
            iconTint = Color(0xFF004E5D),
            title = stringResource(R.string.welcome_restore_file_title),
            description = if (restored) stringResource(R.string.backup_import_success)
            else stringResource(R.string.welcome_restore_file_desc),
            index = 0,
            count = 3,
            onClick = {
                if (!busy) {
                    restoreLauncher.launch(
                        arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain")
                    )
                }
            },
            trailingContent = if (busy) loading else if (restored) check else chevron
        )
        WelcomeSegmentedItem(
            icon = Icons.Rounded.Folder,
            iconColor = Color(0xFFFFB683),
            iconTint = Color(0xFF753403),
            title = stringResource(R.string.welcome_backup_folder_title),
            description = folderName ?: stringResource(R.string.welcome_backup_folder_desc),
            index = 1,
            count = 3,
            onClick = {
                if (!busy) folderLauncher.launch(null)
            },
            trailingContent = if (folderName != null) check else chevron
        )
        WelcomeSegmentedItem(
            icon = Icons.Rounded.Dns,
            iconColor = Color(0xFFD9BAFD),
            iconTint = Color(0xFF5629A4),
            title = stringResource(R.string.backup_webdav_title),
            description = webDavUrl.ifBlank { stringResource(R.string.backup_webdav_desc) },
            index = 2,
            count = 3,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (!busy) showWebDavDialog = true
            },
            trailingContent = if (webDavUrl.isNotBlank()) check else chevron
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.welcome_backup_hint),
            fontFamily = GoogleSansFlex,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PermissionsPageBody() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var tick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) tick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifications = remember(tick) { hasNotificationPermission(context) }
    val fullScreen = remember(tick) { canUseFullScreen(context) }
    val exactAlarms = remember(tick) { canUseExactAlarms(context) }
    val install = remember(tick) { canInstallPackages(context) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { tick++ }
    )
    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { tick++ }
    )
    val launchSettings: (Intent) -> Unit = { intent ->
        try {
            settingsLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            e.printStackTrace()
        }
    }

    val packageUri = Uri.parse("package:${context.packageName}")
    val showFullScreen = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    val showExact = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAlarms
    val showInstall = BuildConfig.FLAVOR != "foss" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
    val count = 1 + (if (showFullScreen) 1 else 0) + (if (showExact) 1 else 0) + (if (showInstall) 1 else 0)
    var index = 0

    val statusIcon: @Composable (Boolean) -> Unit = { granted ->
        Icon(
            imageVector = if (granted) Icons.Rounded.Check else Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    val toggleNotifications: () -> Unit = {
        if (notifications) {
            openSettingsSafely(
                context,
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        WelcomeSegmentedItem(
            icon = Icons.Rounded.Notifications,
            iconColor = Color(0xFFffaee4),
            iconTint = Color(0xFF8d0053),
            title = stringResource(R.string.perm_notif_title),
            description = stringResource(R.string.perm_notif_desc),
            index = index++,
            count = count,
            onClick = toggleNotifications,
            trailingContent = {
                Switch(
                    checked = notifications,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        toggleNotifications()
                    },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    thumbContent = {
                        Icon(
                            imageVector = if (notifications) Icons.Rounded.Check else Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        )

        if (showFullScreen) {
            WelcomeSegmentedItem(
                icon = Icons.Rounded.Alarm,
                iconColor = Color(0xFF80da88),
                iconTint = Color(0xFF00522c),
                title = stringResource(R.string.perm_fullscreen_title),
                description = stringResource(R.string.perm_fullscreen_desc),
                index = index++,
                count = count,
                onClick = {
                    launchSettings(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, packageUri))
                },
                trailingContent = { statusIcon(fullScreen) }
            )
        }

        if (showExact) {
            WelcomeSegmentedItem(
                icon = Icons.Rounded.Schedule,
                iconColor = Color(0xFFfcbd00),
                iconTint = Color(0xFF6d3a01),
                title = stringResource(R.string.perm_alarm_title),
                description = stringResource(R.string.perm_alarm_desc),
                index = index++,
                count = count,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        launchSettings(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri))
                    }
                },
                trailingContent = { statusIcon(exactAlarms) }
            )
        }

        if (showInstall) {
            WelcomeSegmentedItem(
                icon = Icons.Rounded.SystemUpdate,
                iconColor = Color(0xFFffb683),
                iconTint = Color(0xFF753403),
                title = stringResource(R.string.perm_install_title),
                description = stringResource(R.string.perm_install_desc),
                index = index++,
                count = count,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        launchSettings(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri))
                    }
                },
                trailingContent = { statusIcon(install) }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

private class ProfileRow(
    val icon: ImageVector,
    val iconColor: Color,
    val iconTint: Color,
    val title: String,
    val description: String,
    val onClick: () -> Unit
)

@Composable
private fun ProfilePageBody() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("med_settings", Context.MODE_PRIVATE) }

    var dob by remember { mutableStateOf(prefs.getString("profile_dob", "") ?: "") }
    var height by remember { mutableStateOf(prefs.getString("profile_height", "") ?: "") }
    var weight by remember { mutableStateOf(prefs.getString("profile_weight", "") ?: "") }
    var bloodType by remember { mutableStateOf(prefs.getString("profile_blood_type", "") ?: "") }
    var allergies by remember { mutableStateOf(prefs.getString("profile_allergies", "") ?: "") }
    var imageUriStr by remember { mutableStateOf(prefs.getString("profile_image_uri", "") ?: "") }
    val currentPhotoUri = if (imageUriStr.isNotEmpty()) Uri.parse(imageUriStr) else null

    var showProfileSheet by remember { mutableStateOf(false) }
    var showDobSheet by remember { mutableStateOf(false) }
    var showHeightSheet by remember { mutableStateOf(false) }
    var showWeightSheet by remember { mutableStateOf(false) }
    var showBloodTypeSheet by remember { mutableStateOf(false) }
    var showAllergiesSheet by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                imageUriStr = uri.toString()
                prefs.edit().putString("profile_image_uri", imageUriStr).apply()
            }
        }
    )

    val tapToSet = stringResource(R.string.tap_to_set)
    val rows = listOf(
        ProfileRow(
            Icons.Rounded.Person,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            stringResource(R.string.profile_picture),
            if (imageUriStr.isNotEmpty()) stringResource(R.string.image_set) else tapToSet
        ) { showProfileSheet = true },
        ProfileRow(
            Icons.Rounded.CalendarMonth,
            Color(0xFFffb683),
            Color(0xFF753403),
            stringResource(R.string.dob_title),
            dob.ifEmpty { tapToSet }
        ) { showDobSheet = true },
        ProfileRow(
            Icons.Rounded.Height,
            Color(0xFF83C5FF),
            Color(0xFF034B75),
            stringResource(R.string.height_title),
            height.ifEmpty { tapToSet }
        ) { showHeightSheet = true },
        ProfileRow(
            Icons.Rounded.FitnessCenter,
            Color(0xFFA5FF83),
            Color(0xFF1E7503),
            stringResource(R.string.weight_title),
            weight.ifEmpty { tapToSet }
        ) { showWeightSheet = true },
        ProfileRow(
            Icons.Rounded.WaterDrop,
            Color(0xFFffb4ab),
            Color(0xFF690005),
            stringResource(R.string.blood_type_title),
            bloodType.ifEmpty { tapToSet }
        ) { showBloodTypeSheet = true },
        ProfileRow(
            Icons.Rounded.Warning,
            Color(0xFFfcbd00),
            Color(0xFF6d3a01),
            stringResource(R.string.allergies_title),
            allergies.ifEmpty { tapToSet }
        ) { showAllergiesSheet = true }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        rows.forEachIndexed { index, row ->
            WelcomeSegmentedItem(
                icon = row.icon,
                iconColor = row.iconColor,
                iconTint = row.iconTint,
                title = row.title,
                description = row.description,
                index = index,
                count = rows.size,
                onClick = row.onClick,
                trailingContent = {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showProfileSheet) {
        ProfileBottomSheet(
            onDismiss = { showProfileSheet = false },
            onRemove = {
                imageUriStr = ""
                prefs.edit().putString("profile_image_uri", "").apply()
            },
            onChange = {
                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            currentPhotoUri = currentPhotoUri
        )
    }

    if (showDobSheet) {
        DateOfBirthBottomSheet(
            onDismiss = { showDobSheet = false },
            onSave = { newValue ->
                dob = newValue
                prefs.edit().putString("profile_dob", newValue).apply()
            },
            currentValue = dob
        )
    }

    if (showHeightSheet) {
        HeightBottomSheet(
            onDismiss = { showHeightSheet = false },
            onSave = { newValue ->
                height = newValue
                prefs.edit().putString("profile_height", newValue).apply()
            },
            currentValue = height
        )
    }

    if (showWeightSheet) {
        WeightBottomSheet(
            onDismiss = { showWeightSheet = false },
            onSave = { newValue ->
                weight = newValue
                prefs.edit().putString("profile_weight", newValue).apply()
            },
            currentValue = weight
        )
    }

    if (showBloodTypeSheet) {
        BloodTypeBottomSheet(
            onDismiss = { showBloodTypeSheet = false },
            onSave = { newValue ->
                bloodType = newValue
                prefs.edit().putString("profile_blood_type", newValue).apply()
            },
            currentValue = bloodType
        )
    }

    if (showAllergiesSheet) {
        AllergiesBottomSheet(
            onDismiss = { showAllergiesSheet = false },
            onSave = { newValue ->
                allergies = newValue
                prefs.edit().putString("profile_allergies", newValue).apply()
            },
            currentValue = allergies
        )
    }
}

@Composable
private fun PreferencesPageBody(onThemeChanged: (Int) -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val prefs = remember { context.getSharedPreferences("med_settings", Context.MODE_PRIVATE) }

    var theme by remember { mutableIntStateOf(prefs.getInt(PREF_THEME, THEME_SYSTEM)) }
    var weekStart by remember { mutableStateOf(prefs.getString(PREF_WEEK_START, "monday") ?: "monday") }
    var inventoryEnabled by remember { mutableStateOf(InventoryPrefs.isEnabled(prefs)) }
    var inventoryTab by remember { mutableStateOf(InventoryPrefs.showTab(prefs)) }

    val themeLabels = listOf(
        stringResource(R.string.settings_theme_system),
        stringResource(R.string.settings_theme_light),
        stringResource(R.string.settings_theme_dark)
    )
    val weekLabels = listOf(stringResource(R.string.monday), stringResource(R.string.sunday))

    val switchThumb: @Composable (Boolean) -> Unit = { on ->
        Icon(
            imageVector = if (on) Icons.Rounded.Check else Icons.Rounded.Close,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        WelcomeChoiceCard(
            title = stringResource(R.string.welcome_pref_theme_title),
            labels = themeLabels,
            selectedIndex = theme.coerceIn(0, 2),
            index = 0,
            count = 4,
            onSelected = { selected ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                theme = selected
                prefs.edit().putInt(PREF_THEME, selected).apply()
                onThemeChanged(selected)
            }
        )
        WelcomeChoiceCard(
            title = stringResource(R.string.settings_week_start_title),
            labels = weekLabels,
            selectedIndex = if (weekStart == "sunday") 1 else 0,
            index = 1,
            count = 4,
            onSelected = { selected ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                weekStart = if (selected == 1) "sunday" else "monday"
                prefs.edit().putString(PREF_WEEK_START, weekStart).apply()
            }
        )
        WelcomeSegmentedItem(
            icon = Icons.Rounded.Inventory2,
            iconColor = Color(0xFF40C4FF),
            iconTint = Color(0xFF003B5C),
            title = stringResource(R.string.inventory_master_toggle_title),
            description = stringResource(R.string.welcome_inventory_desc),
            index = 2,
            count = 4,
            onClick = {
                inventoryEnabled = !inventoryEnabled
                prefs.edit().putBoolean(InventoryPrefs.KEY_ENABLED, inventoryEnabled).apply()
            },
            trailingContent = {
                Switch(
                    checked = inventoryEnabled,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        inventoryEnabled = it
                        prefs.edit().putBoolean(InventoryPrefs.KEY_ENABLED, it).apply()
                    },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    thumbContent = { switchThumb(inventoryEnabled) }
                )
            }
        )
        WelcomeSegmentedItem(
            icon = ImageVector.vectorResource(R.drawable.ic_inventory),
            iconColor = Color(0xFF67D4FF),
            iconTint = Color(0xFF004E5D),
            title = stringResource(R.string.inventory_master_toggle_tab_title),
            description = stringResource(R.string.welcome_inventory_tab_desc),
            index = 3,
            count = 4,
            onClick = {
                inventoryTab = !inventoryTab
                prefs.edit().putBoolean(InventoryPrefs.KEY_SHOW_TAB, inventoryTab).apply()
            },
            trailingContent = {
                Switch(
                    checked = inventoryTab,
                    onCheckedChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        inventoryTab = it
                        prefs.edit().putBoolean(InventoryPrefs.KEY_SHOW_TAB, it).apply()
                    },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    thumbContent = { switchThumb(inventoryTab) }
                )
            }
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun WelcomeChoiceCard(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    index: Int,
    count: Int,
    onSelected: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = segmentShape(index, count),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
            Text(
                text = title,
                fontFamily = GoogleSansFlex,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                labels.forEachIndexed { i, label ->
                    OutlinedToggleButton(
                        checked = selectedIndex == i,
                        onCheckedChange = { onSelected(i) },
                        modifier = Modifier
                            .weight(1f)
                            .pointerHoverIcon(PointerIcon.Hand),
                        shapes = when (i) {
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
    }
}

private class FeatureRow(
    val icon: ImageVector,
    val iconColor: Color,
    val iconTint: Color,
    val title: String,
    val description: String
)

@Composable
private fun FeaturesPageBody() {
    val rows = buildList {
        add(
            FeatureRow(
                ImageVector.vectorResource(R.drawable.ic_quick_actions),
                Color(0xFFffaee4), Color(0xFF8d0053),
                stringResource(R.string.feat_presets_title), stringResource(R.string.feat_presets_desc)
            )
        )
        add(
            FeatureRow(
                Icons.Rounded.Alarm,
                Color(0xFF80da88), Color(0xFF00522c),
                stringResource(R.string.feat_reminders_title), stringResource(R.string.feat_reminders_desc)
            )
        )
        add(
            FeatureRow(
                Icons.Rounded.CheckCircle,
                Color(0xFFffb683), Color(0xFF753403),
                stringResource(R.string.feat_tracking_title), stringResource(R.string.feat_tracking_desc)
            )
        )
        add(
            FeatureRow(
                ImageVector.vectorResource(R.drawable.ic_inventory),
                Color(0xFF40C4FF), Color(0xFF003B5C),
                stringResource(R.string.feat_inventory_title), stringResource(R.string.feat_inventory_desc)
            )
        )
        add(
            FeatureRow(
                Icons.Rounded.CloudSync,
                Color(0xFFD9BAFD), Color(0xFF5629A4),
                stringResource(R.string.feat_backup_title), stringResource(R.string.feat_backup_desc)
            )
        )
        if (BuildConfig.FLAVOR != "foss") {
            add(
                FeatureRow(
                    Icons.Rounded.Watch,
                    Color(0xFF67D4FF), Color(0xFF004E5D),
                    stringResource(R.string.feat_wearos_title), stringResource(R.string.feat_wearos_desc)
                )
            )
        }
        add(
            FeatureRow(
                Icons.Rounded.BarChart,
                Color(0xFFfcbd00), Color(0xFF6d3a01),
                stringResource(R.string.feat_tabs_title), stringResource(R.string.feat_tabs_desc)
            )
        )
        add(
            FeatureRow(
                Icons.Rounded.SystemUpdate,
                Color(0xFFC7C7C7), Color(0xFF2C2C2C),
                stringResource(R.string.feat_update_title), stringResource(R.string.feat_update_desc)
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        rows.forEachIndexed { index, row ->
            WelcomeSegmentedItem(
                icon = row.icon,
                iconColor = row.iconColor,
                iconTint = row.iconTint,
                title = row.title,
                description = row.description,
                index = index,
                count = rows.size
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun DonePageBody(refreshKey: Int, onGoToPage: (WelcomePageId) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("med_settings", Context.MODE_PRIVATE) }

    val notifications = remember(refreshKey) { hasNotificationPermission(context) }
    val backupOn = remember(refreshKey) {
        BackupPrefs.isEnabled(context) && BackupPrefs.hasAnyDestination(context)
    }
    val profileCount = remember(refreshKey) {
        listOf("profile_dob", "profile_height", "profile_weight", "profile_blood_type", "profile_allergies", "profile_image_uri")
            .count { !prefs.getString(it, "").isNullOrEmpty() }
    }

    val ok: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
    }
    val attention: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
    ) {
        WelcomeSegmentedItem(
            icon = Icons.Rounded.Notifications,
            iconColor = Color(0xFFffaee4),
            iconTint = Color(0xFF8d0053),
            title = stringResource(R.string.perm_notif_title),
            description = stringResource(
                if (notifications) R.string.welcome_status_on else R.string.welcome_status_attention
            ),
            index = 0,
            count = 3,
            onClick = { onGoToPage(WelcomePageId.Permissions) },
            trailingContent = if (notifications) ok else attention
        )
        WelcomeSegmentedItem(
            icon = Icons.Rounded.CloudSync,
            iconColor = Color(0xFFD9BAFD),
            iconTint = Color(0xFF5629A4),
            title = stringResource(R.string.backup_title),
            description = stringResource(
                if (backupOn) R.string.welcome_status_backup_on else R.string.welcome_status_not_set
            ),
            index = 1,
            count = 3,
            onClick = { onGoToPage(WelcomePageId.Backup) },
            trailingContent = if (backupOn) ok else attention
        )
        WelcomeSegmentedItem(
            icon = Icons.Rounded.Person,
            iconColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            title = stringResource(R.string.personal_data_title) + " " + stringResource(R.string.personal_data_header),
            description = stringResource(R.string.welcome_status_profile_format, profileCount),
            index = 2,
            count = 3,
            onClick = { onGoToPage(WelcomePageId.Profile) },
            trailingContent = if (profileCount > 0) ok else attention
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun WelcomeSegmentedItem(
    icon: ImageVector,
    iconColor: Color,
    iconTint: Color,
    title: String,
    description: String,
    index: Int,
    count: Int,
    onClick: (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    SegmentedListItem(
        selected = false,
        onClick = {
            if (onClick != null) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
        },
        modifier = Modifier.pointerHoverIcon(if (onClick != null) PointerIcon.Hand else PointerIcon.Default),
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
                        .background(iconColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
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
                    if (description.isNotEmpty()) {
                        Text(
                            text = description,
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

@Composable
fun RotatingShapeContainer(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "shapeRotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_ten_sided_cookie),
            contentDescription = null,
            tint = primaryColor,
            modifier = Modifier
                .fillMaxSize()
                .rotate(rotation)
        )
        Icon(
            painter = painterResource(R.drawable.ic_launcher_monochrome),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(0.89f),
            tint = backgroundColor
        )
    }
}

@Composable
private fun WelcomeExpressiveButton(
    text: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    isOutlined: Boolean = false,
    interactionSource: MutableInteractionSource
) {
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val cornerPercent by animateIntAsState(
        targetValue = when {
            isPressed -> 15
            isHovered -> 25
            else -> 50
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "btnMorph"
    )

    if (isOutlined) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.pointerHoverIcon(PointerIcon.Hand),
            shape = RoundedCornerShape(cornerPercent.coerceIn(0, 100)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = contentColor
            ),
            border = BorderStroke(1.dp, contentColor.copy(alpha = 0.5f)),
            interactionSource = interactionSource,
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )
            }
        }
    } else {
        Button(
            onClick = onClick,
            modifier = modifier.pointerHoverIcon(PointerIcon.Hand),
            shape = RoundedCornerShape(cornerPercent.coerceIn(0, 100)),
            colors = ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor
            ),
            interactionSource = interactionSource,
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )
            }
        }
    }
}