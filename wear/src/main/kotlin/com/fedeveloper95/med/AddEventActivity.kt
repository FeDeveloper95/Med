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
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.fedeveloper95.med.services.WearDataManager
import com.fedeveloper95.med.services.WearItem

class AddEventActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WearDataManager.initialize(this)
        setContent {
            MedApp {
                AddEventsScreen(
                    enabledEvents = WearDataManager.enabledEvents,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
fun AddEventsScreen(enabledEvents: List<String>, onBack: () -> Unit) {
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
                    Text(text = stringResource(R.string.add_event))
                }
            }

            if (enabledEvents.isEmpty()) {
                item {
                    EmptyStateCard(
                        text = stringResource(R.string.no_events_enabled),
                        modifier = Modifier
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        onClick = onBack
                    )
                }
            } else {
                items(
                    count = enabledEvents.size,
                    key = { "add_${it}_${enabledEvents[it]}" }
                ) { index ->
                    val event = enabledEvents[index]
                    val (icon, color) = WearDataManager.styleFor(event)

                    ItemButton(
                        item = WearItem(
                            title = event,
                            time = "",
                            isTaken = false,
                            iconName = icon,
                            colorCode = color
                        ),
                        trailing = null,
                        onClick = {
                            WearDataManager.sendEventToPhone(event)
                            onBack()
                        },
                        onLongClick = null,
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
}