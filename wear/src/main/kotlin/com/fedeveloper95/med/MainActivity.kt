@file:OptIn(ExperimentalFoundationApi::class)

package com.fedeveloper95.med

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.LocalContentColor
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.fedeveloper95.med.elements.MainActivity.DeleteElement
import com.fedeveloper95.med.services.WearDataManager
import com.fedeveloper95.med.services.WearItem
import com.fedeveloper95.med.ui.theme.MedTheme

private val ITEM_SPACING = 4.dp
private val SETTINGS_SPACING = 8.dp

val AVAILABLE_ICONS: Map<String, ImageVector> = mapOf(
    "MedicalServices" to Icons.Rounded.MedicalServices,
    "Event" to Icons.Rounded.Event,
    "FitnessCenter" to Icons.Rounded.FitnessCenter,
    "Restaurant" to Icons.Rounded.Restaurant,
    "Thermometer" to Icons.Rounded.DeviceThermostat,
    "Mindfulness" to Icons.Rounded.SelfImprovement,
    "LocalHospital" to Icons.Rounded.LocalHospital,
    "Favorite" to Icons.Rounded.Favorite,
    "Star" to Icons.Rounded.Star,
    "Bolt" to Icons.Rounded.Bolt,
    "WaterDrop" to Icons.Rounded.WaterDrop,
    "DirectionsRun" to Icons.Rounded.DirectionsRun,
    "Healing" to Icons.Rounded.Healing
)

val AVAILABLE_COLORS = listOf(
    "dynamic",
    "#ffb3b6",
    "#ffb869",
    "#e8c349",
    "#a0d57b",
    "#97cbff",
    "#b6c6ed",
    "#cabeff",
    "#f7adfd"
)

data class ItemToDelete(
    val rawName: String,
    val displayName: String,
    val type: String
)

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WearDataManager.initialize(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MedApp {
                MainScreen(
                    medicines = WearDataManager.medicines,
                    events = WearDataManager.eventsList,
                    onOpenAddEvents = {
                        startActivity(Intent(this@MainActivity, AddEventActivity::class.java))
                    }
                )
            }
        }
    }
}

fun parseCustomColor(colorStr: String?): Color? {
    if (colorStr.isNullOrBlank() || colorStr.equals("dynamic", ignoreCase = true)) return null
    return try {
        Color(android.graphics.Color.parseColor(colorStr))
    } catch (e: Exception) {
        null
    }
}

fun getIconForName(iconName: String?): ImageVector? {
    if (iconName.isNullOrBlank()) return null
    return AVAILABLE_ICONS[iconName]
}

@Composable
fun MainScreen(
    medicines: List<WearItem>,
    events: List<WearItem>,
    onOpenAddEvents: () -> Unit
) {
    val context = LocalContext.current
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    var itemToDelete by remember { mutableStateOf<ItemToDelete?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        ScreenScaffold(
            scrollState = columnState,
            edgeButtonSpacing = SETTINGS_SPACING,
            edgeButton = {
                EdgeButton(
                    onClick = onOpenAddEvents,
                    buttonSize = EdgeButtonSize.Medium,
                    modifier = Modifier.scrollable(
                        columnState,
                        orientation = Orientation.Vertical,
                        reverseDirection = true,
                        overscrollEffect = rememberOverscrollEffect()
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.add_event)
                    )
                }
            }
        ) { contentPadding ->
            TransformingLazyColumn(
                state = columnState,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(ITEM_SPACING)
            ) {
                item {
                    ListHeader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec)
                    ) {
                        Text(text = stringResource(R.string.header_medicines))
                    }
                }

                if (medicines.isEmpty()) {
                    item {
                        EmptyStateCard(
                            text = stringResource(R.string.no_medicines),
                            modifier = Modifier
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec)
                        )
                    }
                } else {
                    items(
                        count = medicines.size,
                        key = { "med_${medicines[it].title}_${medicines[it].time}" }
                    ) { index ->
                        val med = medicines[index]
                        val isTaken = WearDataManager.itemStates[med.title] == true
                        ItemButton(
                            item = med,
                            trailing = {
                                Icon(
                                    imageVector = if (isTaken) Icons.Rounded.RadioButtonChecked
                                    else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .size(24.dp)
                                )
                            },
                            onClick = { WearDataManager.setItemTaken(med.title, !isTaken, "medicine") },
                            onLongClick = { itemToDelete = ItemToDelete(med.title, med.title, "medicine") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec)
                        )
                    }
                }

                item {
                    ListHeader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec)
                    ) {
                        Text(text = stringResource(R.string.header_events))
                    }
                }

                if (events.isEmpty()) {
                    item {
                        EmptyStateCard(
                            text = stringResource(R.string.no_events),
                            modifier = Modifier
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec)
                        )
                    }
                } else {
                    items(
                        count = events.size,
                        key = { "evt_${it}_${events[it].title}_${events[it].time}" }
                    ) { index ->
                        val ev = events[index]
                        ItemButton(
                            item = ev,
                            trailing = null,
                            onClick = { },
                            onLongClick = { itemToDelete = ItemToDelete(ev.title, ev.title, "event") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec)
                        )
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .padding(top = SETTINGS_SPACING - ITEM_SPACING),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = { context.startActivity(Intent(context, SettingsActivity::class.java)) },
                            shapes = IconButtonDefaults.animatedShapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.settings),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        itemToDelete?.let { pending ->
            DeleteElement(
                itemName = pending.displayName,
                onConfirm = {
                    WearDataManager.deleteItem(pending.rawName, pending.type)
                    itemToDelete = null
                },
                onDismiss = { itemToDelete = null }
            )
        }
    }
}

@Composable
fun ItemAvatar(
    name: String,
    iconName: String?,
    colorCode: String?,
    modifier: Modifier = Modifier
) {
    val itemIcon = getIconForName(iconName)
    val customColor = remember(colorCode) { parseCustomColor(colorCode) }
    val circleColor = customColor ?: MaterialTheme.colorScheme.primaryContainer
    val tint = if (customColor != null) Color.Black.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        modifier = modifier
            .size(36.dp)
            .background(circleColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (itemIcon != null) {
            Icon(
                imageVector = itemIcon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        } else if (name.isNotEmpty()) {
            Text(
                text = name.take(1).uppercase(),
                color = tint,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ItemButton(
    item: WearItem,
    trailing: (@Composable () -> Unit)?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation? = null
) {
    Button(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        transformation = transformation
    ) {
        ItemAvatar(name = item.title, iconName = item.iconName, colorCode = item.colorCode)
        Spacer(modifier = Modifier.size(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.time.isNotEmpty()) {
                Text(
                    text = item.time,
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalContentColor.current.copy(alpha = 0.72f)
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun EmptyStateCard(
    text: String,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation? = null,
    onClick: (() -> Unit)? = null
) {
    val container = MaterialTheme.colorScheme.surfaceContainer
    val content = MaterialTheme.colorScheme.onSurfaceVariant
    Button(
        onClick = onClick ?: { },
        enabled = onClick != null,
        modifier = modifier.fillMaxWidth(),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container,
            disabledContentColor = content
        ),
        transformation = transformation
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 36.dp)
                .padding(vertical = 8.dp)
        )
    }
}

const val USE_SYSTEM_STATUS_BAR = false

@Composable
fun MedApp(content: @Composable () -> Unit) {
    MedTheme {
        if (USE_SYSTEM_STATUS_BAR) {
            AppScaffold { content() }
        } else {
            AppScaffold(timeText = { TimeText() }) { content() }
        }
    }
}