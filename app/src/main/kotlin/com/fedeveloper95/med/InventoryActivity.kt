@file:OptIn(ExperimentalTextApi::class)

package com.fedeveloper95.med

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fedeveloper95.med.elements.InventoryActivity.WelcomeBottomSheet
import com.fedeveloper95.med.elements.MainActivity.tabs.InventoryContent
import com.fedeveloper95.med.services.MedViewModel
import com.fedeveloper95.med.ui.theme.GoogleSansFlex
import com.fedeveloper95.med.ui.theme.MedTheme

class InventoryActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val activity = context as? android.app.Activity
            val prefs = remember { getSharedPreferences("med_settings", MODE_PRIVATE) }
            val currentTheme = prefs.getInt(PREF_THEME, THEME_SYSTEM)

            LaunchedEffect(activity) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    activity?.window?.insetsController?.setSystemBarsAppearance(
                        WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND,
                        WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND
                    )
                }
            }

            var showWelcomeSheet by remember {
                mutableStateOf(prefs.getBoolean("inventory_first_time", true))
            }

            val viewModel: MedViewModel = viewModel()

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

            MedTheme(themeOverride = currentTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (showWelcomeSheet) {
                        WelcomeBottomSheet(onDismiss = {
                            prefs.edit().putBoolean("inventory_first_time", false).apply()
                            showWelcomeSheet = false
                        })
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Scaffold(
                            modifier = Modifier
                                .widthIn(max = 700.dp)
                                .fillMaxSize()
                                .nestedScroll(scrollBehavior.nestedScrollConnection),
                            topBar = {
                                MaterialTheme(typography = appBarTypography) {
                                    LargeTopAppBar(
                                        title = {
                                            Text(
                                                text = stringResource(R.string.inventory_title),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        navigationIcon = {
                                            Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp)) {
                                                ExpressiveIconButton(
                                                    onClick = { finish() },
                                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                                    contentDescription = stringResource(R.string.back),
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    contentColor = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        },
                                        actions = {
                                            ExpressiveIconButton(
                                                onClick = {
                                                    startActivity(
                                                        Intent(this@InventoryActivity, InventorySettingsActivity::class.java)
                                                    )
                                                },
                                                icon = Icons.Rounded.Settings,
                                                contentDescription = stringResource(R.string.settings_desc),
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.width(16.dp))
                                        },
                                        colors = TopAppBarDefaults.largeTopAppBarColors(
                                            containerColor = MaterialTheme.colorScheme.background,
                                            scrolledContainerColor = MaterialTheme.colorScheme.background,
                                            titleContentColor = MaterialTheme.colorScheme.onBackground
                                        ),
                                        scrollBehavior = scrollBehavior
                                    )
                                }
                            },
                            containerColor = Color.Transparent
                        ) { paddingValues ->
                            InventoryContent(
                                viewModel = viewModel,
                                modifier = Modifier.padding(paddingValues)
                            )
                        }
                    }
                }
            }
        }
    }
}