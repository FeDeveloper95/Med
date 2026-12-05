package com.fedeveloper95.med

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.fedeveloper95.med.services.WearDataManager

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WearDataManager.initialize(this)

        setContent {
            MedApp {
                SettingsScreen()
            }
        }
    }
}

@Composable
fun SettingsScreen() {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding
        ) {
            item {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec)
                ) {
                    Text(text = stringResource(R.string.settings))
                }
            }

            item {
                SwitchButton(
                    checked = WearDataManager.alarmsEnabled,
                    onCheckedChange = {
                        WearDataManager.alarmsEnabled = it
                        WearDataManager.syncSettings()
                    },
                    label = { Text(stringResource(R.string.alarms_title)) },
                    secondaryLabel = { Text(stringResource(R.string.alarms_desc)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec)
                )
            }

            item {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec)
                ) {
                    Text(text = stringResource(R.string.quick_actions_title))
                }
            }

            val available = WearDataManager.availableEvents
            items(
                count = available.size,
                key = { "setting_${it}_${available[it]}" }
            ) { index ->
                val action = available[index]
                SwitchButton(
                    checked = WearDataManager.enabledEvents.contains(action),
                    onCheckedChange = { checked ->
                        if (checked) WearDataManager.enabledEvents.add(action)
                        else WearDataManager.enabledEvents.remove(action)
                        WearDataManager.syncSettings()
                    },
                    label = { Text(action) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec)
                )
            }
        }
    }
}