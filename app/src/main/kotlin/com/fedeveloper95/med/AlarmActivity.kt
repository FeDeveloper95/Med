@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalTextApi::class, ExperimentalMaterial3ExpressiveApi::class)

package com.fedeveloper95.med

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.fedeveloper95.med.services.AlarmService
import com.fedeveloper95.med.services.DataRepository
import com.fedeveloper95.med.ui.theme.GoogleSansFlex
import com.fedeveloper95.med.ui.theme.MedTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

class AlarmActivity : ComponentActivity() {

    private val closeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            finishAndRemoveTask()
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.insetsController?.setSystemBarsAppearance(
                WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND,
                WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )

        val filter = IntentFilter("ACTION_CLOSE_ALARM_ACTIVITY")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(closeReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(closeReceiver, filter)
        }

        val itemTitle =
            intent.getStringExtra("ITEM_TITLE") ?: getString(R.string.alarm_default_title)

        val itemIds = intent.getLongArrayExtra("ITEM_IDS") ?: run {
            val singleId = intent.getLongExtra("ITEM_ID", -1L)
            if (singleId != -1L) longArrayOf(singleId) else longArrayOf()
        }
        val notifId = intent.getIntExtra("NOTIF_ID", -1)

        val prefs = getSharedPreferences("med_settings", MODE_PRIVATE)
        val currentTheme = prefs.getInt(PREF_THEME, THEME_SYSTEM)
        val snoozeDuration = prefs.getInt(PREF_SNOOZE_DURATION, 10)
        val useSlider = prefs.getBoolean("pref_alarm_style_slider", true)

        val items = DataRepository.loadData(this)
        val currentItem = items.find { it.id == itemIds.firstOrNull() }

        val iconName = currentItem?.iconName
        val colorCodeStr = currentItem?.colorCode
        val isGrouped = itemIds.size > 1

        setContent {
            MedTheme(themeOverride = currentTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AlarmScreen(
                        title = itemTitle,
                        snoozeDuration = snoozeDuration,
                        useSlider = useSlider,
                        iconName = iconName,
                        colorCode = colorCodeStr,
                        isGrouped = isGrouped,
                        onTake = {
                            stopService(Intent(this@AlarmActivity, AlarmService::class.java))
                            val actionIntent = Intent(
                                this@AlarmActivity,
                                com.fedeveloper95.med.services.NotificationReceiver::class.java
                            ).apply {
                                action = "ACTION_TAKEN"
                                putExtra("ITEM_IDS", itemIds)
                                putExtra("NOTIF_ID", notifId)
                            }
                            sendBroadcast(actionIntent)
                            finishAndRemoveTask()
                        },
                        onSnooze = {
                            stopService(Intent(this@AlarmActivity, AlarmService::class.java))
                            val actionIntent = Intent(
                                this@AlarmActivity,
                                com.fedeveloper95.med.services.NotificationReceiver::class.java
                            ).apply {
                                action = "ACTION_SNOOZE"
                                putExtra("ITEM_IDS", itemIds)
                                putExtra("NOTIF_ID", notifId)
                            }
                            sendBroadcast(actionIntent)
                            finishAndRemoveTask()
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(closeReceiver)
    }
}

@Composable
fun AnimatedAlarmButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerPercent by animateIntAsState(
        targetValue = if (isPressed) 20 else 50,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "btnMorph"
    )

    val content: @Composable RowScope.() -> Unit = {
        Text(
            text = text,
            fontFamily = GoogleSansFlex,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }

    if (isPrimary) {
        Button(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(cornerPercent),
            interactionSource = interactionSource,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 16.dp),
            content = content
        )
    } else {
        FilledTonalButton(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(cornerPercent),
            interactionSource = interactionSource,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            contentPadding = PaddingValues(horizontal = 16.dp),
            content = content
        )
    }
}

@Composable
fun AlarmScreen(
    title: String,
    snoozeDuration: Int,
    useSlider: Boolean,
    iconName: String?,
    colorCode: String?,
    isGrouped: Boolean = false,
    onTake: () -> Unit,
    onSnooze: () -> Unit
) {
    val icSick = ImageVector.vectorResource(R.drawable.ic_sick)
    val icMind = ImageVector.vectorResource(R.drawable.ic_mind)
    val icMixture = ImageVector.vectorResource(R.drawable.ic_mixture)

    val icon = when (iconName) {
        "MixtureMed" -> icSick
        "Bed" -> icMind
        "Mood" -> icMixture
        else -> if (iconName != null && AVAILABLE_ICONS.containsKey(iconName)) AVAILABLE_ICONS[iconName]!!
        else Icons.Rounded.MedicalServices
    }

    val customColor = remember(colorCode) {
        if (colorCode != null && colorCode != "dynamic") try {
            Color(android.graphics.Color.parseColor(colorCode))
        } catch (e: Exception) {
            null
        } else null
    }

    val containerColor = customColor ?: MaterialTheme.colorScheme.tertiaryContainer
    val onContainerColor = when {
        customColor == null -> MaterialTheme.colorScheme.onTertiaryContainer
        customColor.luminance() > 0.5f -> Color.Black.copy(alpha = 0.7f)
        else -> Color.White
    }

    val cookieShape = MaterialShapes.Cookie12Sided.toShape()
    val haloShape = MaterialShapes.Cookie9Sided.toShape()

    val infiniteTransition = rememberInfiniteTransition(label = "alarmMotion")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    val haloRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(32000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "haloRotation"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        val compactHeight = maxHeight < 560.dp
        val heroSize = if (compactHeight) 128.dp else 192.dp
        val haloSize = heroSize * 1.45f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(haloSize),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(pulse)
                            .rotate(haloRotation)
                            .clip(haloShape)
                            .background(containerColor.copy(alpha = 0.22f))
                    )
                    Box(
                        modifier = Modifier
                            .size(heroSize)
                            .rotate(rotation)
                            .clip(cookieShape)
                            .background(containerColor)
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(heroSize * 0.4f),
                        tint = onContainerColor
                    )
                }

                Spacer(modifier = Modifier.height(if (compactHeight) 16.dp else 40.dp))

                Text(
                    text = if (isGrouped) title else stringResource(R.string.alarm_time_to_take, title),
                    fontFamily = GoogleSansFlex,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 560.dp)
                )
            }

            if (useSlider) {
                AlarmSlider(
                    onTake = { onTake() },
                    onSnooze = { onSnooze() },
                    modifier = Modifier.widthIn(max = 440.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.alarm_swipe_to_respond),
                    fontFamily = GoogleSansFlex,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .height(96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedAlarmButton(
                        text = stringResource(R.string.alarm_snooze_action, snoozeDuration),
                        onClick = { onSnooze() },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        isPrimary = false
                    )

                    AnimatedAlarmButton(
                        text = if (isGrouped) stringResource(R.string.notif_action_take_all) else stringResource(
                            R.string.alarm_taken_action
                        ),
                        onClick = { onTake() },
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight(),
                        isPrimary = true
                    )
                }
            }
        }
    }
}

@Composable
fun AlarmSlider(
    onTake: () -> Unit,
    onSnooze: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val offsetX = remember { Animatable(0f) }
    var containerWidth by remember { mutableIntStateOf(0) }

    val density = LocalDensity.current
    val thumbWidth = 104.dp
    val thumbWidthPx = with(density) { thumbWidth.toPx() }
    val sidePaddingPx = with(density) { 6.dp.toPx() }
    val maxDrag = ((containerWidth - thumbWidthPx) / 2f - sidePaddingPx).coerceAtLeast(1f)
    val fraction = (offsetX.value / maxDrag).coerceIn(-1f, 1f)
    val progress = abs(fraction)
    val isArmed = progress >= 0.6f

    LaunchedEffect(isArmed) {
        if (isArmed) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val colorScheme = MaterialTheme.colorScheme
    val trackTarget = if (fraction >= 0f) colorScheme.primaryContainer else colorScheme.secondaryContainer
    val trackColor = lerp(colorScheme.surfaceContainerHigh, trackTarget, progress)
    val thumbColor = if (fraction >= 0f) colorScheme.primary else colorScheme.secondary
    val onThumbColor = if (fraction >= 0f) colorScheme.onPrimary else colorScheme.onSecondary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .onSizeChanged { containerWidth = it.width },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Snooze,
                contentDescription = stringResource(R.string.alarm_snooze_desc),
                tint = colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .size(32.dp)
                    .alpha(1f - (if (fraction > 0f) progress else 0f))
            )
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.alarm_taken_desc),
                tint = colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .size(32.dp)
                    .alpha(1f - (if (fraction < 0f) progress else 0f))
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .width(thumbWidth)
                .height(80.dp)
                .clip(RoundedCornerShape(50))
                .background(thumbColor)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val limit = (containerWidth - thumbWidthPx) / 2f - sidePaddingPx
                            val threshold = limit * 0.6f
                            scope.launch {
                                if (offsetX.value > threshold) {
                                    offsetX.animateTo(limit, tween(200))
                                    onTake()
                                } else if (offsetX.value < -threshold) {
                                    offsetX.animateTo(-limit, tween(200))
                                    onSnooze()
                                } else {
                                    offsetX.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(0f, tween(200))
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val limit = (containerWidth - thumbWidthPx) / 2f - sidePaddingPx
                            scope.launch {
                                offsetX.snapTo(
                                    (offsetX.value + dragAmount).coerceIn(-limit, limit)
                                )
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                fraction > 0.15f -> Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = onThumbColor,
                    modifier = Modifier.size(32.dp)
                )

                fraction < -0.15f -> Icon(
                    imageVector = Icons.Rounded.Snooze,
                    contentDescription = null,
                    tint = onThumbColor,
                    modifier = Modifier.size(32.dp)
                )

                else -> Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = onThumbColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = onThumbColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}