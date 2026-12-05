@file:OptIn(ExperimentalTextApi::class)

package com.fedeveloper95.med.elements.MainActivity.NavBar

import androidx.compose.animation.AnimatedVisibility
import android.graphics.Color.parseColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.fedeveloper95.med.ItemType
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.fedeveloper95.med.R
import com.fedeveloper95.med.ui.theme.GoogleSansFlex

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MedNavigationRail(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    showInventoryTab: Boolean,
    isLargeWindow: Boolean,
    showAddAction: Boolean,
    menuItems: List<Triple<ItemType, ImageVector, Triple<String, String?, String?>>>,
    onMenuItemClick: (ItemType, String, String?, String?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val railState = rememberWideNavigationRailState(
        initialValue = if (isLargeWindow) WideNavigationRailValue.Expanded else WideNavigationRailValue.Collapsed
    )
    LaunchedEffect(isLargeWindow) {
        if (isLargeWindow) railState.expand() else railState.collapse()
    }
    val isRailExpanded = railState.targetValue == WideNavigationRailValue.Expanded
    val toggleDescription = stringResource(
        if (isRailExpanded) R.string.collapse_navigation_desc else R.string.expand_navigation_desc
    )

    WideNavigationRail(
        state = railState,
        header = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(
                    modifier = Modifier.padding(start = 24.dp),
                    onClick = { scope.launch { railState.toggle() } }
                ) {
                    Icon(
                        imageVector = if (isRailExpanded) Icons.AutoMirrored.Rounded.MenuOpen else Icons.Rounded.Menu,
                        contentDescription = toggleDescription
                    )
                }
                if (showAddAction) {
                    Box(modifier = Modifier.padding(start = 20.dp)) {
                        RailAddAction(
                            expanded = isRailExpanded,
                            menuItems = menuItems,
                            onMenuItemClick = onMenuItemClick
                        )
                    }
                }
            }
        }
    ) {
        WideNavigationRailItem(
            railExpanded = isRailExpanded,
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
            label = {
                Text(
                    stringResource(R.string.home_tab_title),
                    fontFamily = GoogleSansFlex
                )
            }
        )
        WideNavigationRailItem(
            railExpanded = isRailExpanded,
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
            label = {
                Text(
                    stringResource(R.string.stats_tab_title),
                    fontFamily = GoogleSansFlex
                )
            }
        )

        if (showInventoryTab) {
            WideNavigationRailItem(
                railExpanded = isRailExpanded,
                selected = selectedTab == 3,
                onClick = { onTabSelected(3) },
                icon = { Icon(ImageVector.vectorResource(R.drawable.ic_inventory), contentDescription = null) },
                label = {
                    Text(
                        stringResource(R.string.inventory_title),
                        fontFamily = GoogleSansFlex
                    )
                }
            )
        }

        WideNavigationRailItem(
            railExpanded = isRailExpanded,
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            label = {
                Text(
                    stringResource(R.string.you_tab_title),
                    fontFamily = GoogleSansFlex
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RailAddAction(
    expanded: Boolean,
    menuItems: List<Triple<ItemType, ImageVector, Triple<String, String?, String?>>>,
    onMenuItemClick: (ItemType, String, String?, String?) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val actionDescription = stringResource(R.string.menu_action_desc)

    Box {
        ExtendedFloatingActionButton(
            onClick = { menuOpen = true },
            expanded = expanded,
            modifier = Modifier.semantics { contentDescription = actionDescription },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = {
                Text(
                    text = stringResource(R.string.new_prefix),
                    fontFamily = GoogleSansFlex,
                    maxLines = 1
                )
            }
        )
        DropdownMenuPopup(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false }
        ) {
            DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
                menuItems.forEachIndexed { index, item ->
                    val (name, _, colorCode) = item.third
                    val itemShape = when {
                        menuItems.size == 1 -> MenuDefaults.standaloneItemShape
                        index == 0 -> MenuDefaults.leadingItemShape
                        index == menuItems.lastIndex -> MenuDefaults.trailingItemShape
                        else -> MenuDefaults.middleItemShape
                    }
                    val iconTint = if (colorCode != null && colorCode != "dynamic") {
                        try {
                            Color(parseColor(colorCode))
                        } catch (e: Exception) {
                            MaterialTheme.colorScheme.primary
                        }
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    DropdownMenuItem(
                        text = { Text(name, fontFamily = GoogleSansFlex) },
                        onClick = {
                            menuOpen = false
                            onMenuItemClick(item.first, name, item.third.second, colorCode)
                        },
                        shape = itemShape,
                        leadingIcon = { Icon(item.second, contentDescription = null, tint = iconTint) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MedBottomNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    showInventoryTab: Boolean
) {
    ShortNavigationBar {
        ShortNavigationBarItem(
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
            label = {
                Text(
                    stringResource(R.string.home_tab_title),
                    fontFamily = GoogleSansFlex
                )
            }
        )
        ShortNavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
            label = {
                Text(
                    stringResource(R.string.stats_tab_title),
                    fontFamily = GoogleSansFlex
                )
            }
        )

        if (showInventoryTab) {
            ShortNavigationBarItem(
                selected = selectedTab == 3,
                onClick = { onTabSelected(3) },
                icon = { Icon(ImageVector.vectorResource(R.drawable.ic_inventory), contentDescription = null) },
                label = {
                    Text(
                        stringResource(R.string.inventory_title),
                        fontFamily = GoogleSansFlex
                    )
                }
            )
        }

        ShortNavigationBarItem(
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            label = {
                Text(
                    stringResource(R.string.you_tab_title),
                    fontFamily = GoogleSansFlex
                )
            }
        )
    }
}

private class NavDestination(val index: Int, val icon: ImageVector, val labelRes: Int)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MedFloatingNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    showInventoryTab: Boolean,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val inventoryIcon = ImageVector.vectorResource(R.drawable.ic_inventory)
    val destinations = buildList {
        add(NavDestination(0, Icons.Rounded.Home, R.string.home_tab_title))
        add(NavDestination(1, Icons.Rounded.BarChart, R.string.stats_tab_title))
        if (showInventoryTab) add(NavDestination(3, inventoryIcon, R.string.inventory_title))
        add(NavDestination(2, Icons.Rounded.Person, R.string.you_tab_title))
    }

    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
        contentPadding = PaddingValues(8.dp)
    ) {
        destinations.forEach { destination ->
            FloatingNavItem(
                selected = selectedTab == destination.index,
                icon = destination.icon,
                label = stringResource(destination.labelRes),
                onClick = {
                    if (selectedTab != destination.index) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTabSelected(destination.index)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingNavItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    ToggleButton(
        checked = selected,
        onCheckedChange = { onClick() },
        modifier = Modifier
            .height(48.dp)
            .semantics { contentDescription = label },
        shapes = ToggleButtonShapes(
            shape = CircleShape,
            pressedShape = CircleShape,
            checkedShape = CircleShape
        ),
        colors = ToggleButtonDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Icon(imageVector = icon, contentDescription = null)
        AnimatedVisibility(
            visible = selected,
            enter = expandHorizontally(animationSpec = spatial) + fadeIn(animationSpec = effects),
            exit = shrinkHorizontally(animationSpec = spatial) + fadeOut(animationSpec = effects)
        ) {
            Row {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    fontFamily = GoogleSansFlex,
                    maxLines = 1
                )
            }
        }
    }
}