@file:OptIn(
    ExperimentalTextApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.fedeveloper95.med

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowInsetsController
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fedeveloper95.med.elements.AdvancedSettingsActivity.RestorePopup
import com.fedeveloper95.med.services.Backup
import com.fedeveloper95.med.services.BackupCategory
import com.fedeveloper95.med.services.BackupPrefs
import com.fedeveloper95.med.services.CsvImportException
import com.fedeveloper95.med.services.ImportMode
import com.fedeveloper95.med.services.PendingImport
import com.fedeveloper95.med.ui.theme.GoogleSansFlex
import com.fedeveloper95.med.ui.theme.MedTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

class BackupSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("med_settings", MODE_PRIVATE) }
            val savedTheme = prefs.getInt(PREF_THEME, THEME_SYSTEM)
            MedTheme(themeOverride = savedTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BackupSettingsScreen(onBack = { finish() })
                }
            }
        }
    }
}

@SuppressLint("ContextCastToActivity")
@Composable
fun BackupSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as ComponentActivity
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val prefs = remember { BackupPrefs.prefs(context) }

    var enabled by remember { mutableStateOf(BackupPrefs.isEnabled(context)) }
    var webDavOn by remember { mutableStateOf(prefs.getBoolean(BackupPrefs.KEY_WEBDAV, false)) }
    var localOn by remember { mutableStateOf(prefs.getBoolean(BackupPrefs.KEY_LOCAL, false)) }
    var webDavUrl by remember { mutableStateOf(BackupPrefs.webDavUrl(context)) }
    var webDavUser by remember { mutableStateOf(BackupPrefs.webDavUser(context)) }
    var localUriSet by remember { mutableStateOf(BackupPrefs.localUri(context) != null) }
    var folderName by remember { mutableStateOf(BackupPrefs.localFolderName(context)) }
    var lastSync by remember { mutableLongStateOf(BackupPrefs.lastSync(context)) }
    var lastError by remember { mutableStateOf(BackupPrefs.lastError(context)) }
    var syncing by remember { mutableStateOf(false) }
    var showWebDavDialog by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<PendingImport?>(null) }
    var importMode by remember { mutableStateOf(ImportMode.Merge) }
    var importing by remember { mutableStateOf(false) }
    var showRestart by remember { mutableStateOf(false) }
    var canUndo by remember { mutableStateOf(Backup.hasUndo(context)) }
    val categories = remember {
        mutableStateMapOf<BackupCategory, Boolean>().apply {
            BackupCategory.values().forEach { put(it, BackupPrefs.category(context, it)) }
        }
    }

    fun setFlag(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
        Backup.onConfigChanged(context)
    }

    fun refreshStatus() {
        lastSync = BackupPrefs.lastSync(context)
        lastError = BackupPrefs.lastError(context)
    }

    fun runSync() {
        if (syncing) return
        syncing = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) { Backup.syncAll(context, "all", true) }
            syncing = false
            refreshStatus()
            Toast.makeText(
                context,
                if (ok) R.string.backup_sync_done else R.string.backup_sync_failed,
                Toast.LENGTH_SHORT
            ).show()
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
            prefs.edit()
                .putString(BackupPrefs.KEY_LOCAL_URI, uri.toString())
                .putBoolean(BackupPrefs.KEY_LOCAL, true)
                .apply()
            localUriSet = true
            localOn = true
            folderName = BackupPrefs.localFolderName(context)
            Backup.onConfigChanged(context)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = Backup.exportJson(context, uri)
                Toast.makeText(
                    context,
                    if (ok) R.string.export_success else R.string.export_error,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = Backup.exportCsv(context, uri)
                Toast.makeText(
                    context,
                    if (ok) R.string.export_success else R.string.export_error,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    importMode = ImportMode.Merge
                    pendingImport = Backup.readImport(context, uri)
                } catch (e: CsvImportException) {
                    Toast.makeText(
                        context,
                        e.message ?: context.getString(R.string.import_error),
                        Toast.LENGTH_LONG
                    ).show()
                } catch (e: Exception) {
                    Toast.makeText(context, R.string.backup_import_invalid, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val hasDestination = (webDavOn && webDavUrl.isNotBlank()) || (localOn && localUriSet)

    LaunchedEffect(activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            activity.window?.insetsController?.setSystemBarsAppearance(
                WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND,
                WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND
            )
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

    if (showWebDavDialog) {
        var url by remember { mutableStateOf(webDavUrl) }
        var user by remember { mutableStateOf(webDavUser) }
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
                        webDavUrl = url.trim()
                        webDavUser = user.trim()
                        webDavOn = true
                        prefs.edit().putBoolean(BackupPrefs.KEY_WEBDAV, true).apply()
                        Backup.onConfigChanged(context)
                        showWebDavDialog = false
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

    val pending = pendingImport
    if (pending != null) {
        val modes = listOf(
            Triple(ImportMode.Merge, R.string.backup_mode_merge_title, R.string.backup_mode_merge_desc),
            Triple(ImportMode.AddOnly, R.string.backup_mode_add_title, R.string.backup_mode_add_desc),
            Triple(ImportMode.Replace, R.string.backup_mode_replace_title, R.string.backup_mode_replace_desc)
        )
        AlertDialog(
            onDismissRequest = { if (!importing) pendingImport = null },
            title = { Text(text = stringResource(R.string.backup_import_title), fontFamily = GoogleSansFlex) },
            text = {
                Column(modifier = Modifier.selectableGroup()) {
                    modes.forEach { (mode, titleRes, descRes) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = importMode == mode,
                                    enabled = !importing,
                                    onClick = { importMode = mode },
                                    role = Role.RadioButton
                                )
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = importMode == mode, onClick = null)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(titleRes),
                                    fontFamily = GoogleSansFlex,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(descRes),
                                    fontFamily = GoogleSansFlex,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !importing,
                    onClick = {
                        importing = true
                        scope.launch {
                            try {
                                val result = Backup.applyImport(context, pending, importMode)
                                canUndo = Backup.hasUndo(context)
                                val message = if (pending.isCsv) {
                                    if (pending.itemCount > 0) {
                                        context.getString(R.string.import_csv_summary, pending.itemCount)
                                    } else {
                                        context.getString(R.string.import_csv_zero)
                                    }
                                } else {
                                    context.getString(R.string.backup_import_success)
                                }
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                if (result.settingsChanged > 0) showRestart = true
                            } catch (e: Exception) {
                                Toast.makeText(context, R.string.import_error, Toast.LENGTH_SHORT).show()
                            }
                            importing = false
                            pendingImport = null
                        }
                    }
                ) {
                    Text(stringResource(R.string.backup_import_confirm))
                }
            },
            dismissButton = {
                TextButton(enabled = !importing, onClick = { pendingImport = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showRestart) {
        RestorePopup(
            onDismiss = { showRestart = false },
            onRestart = {
                val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                val mainIntent = Intent.makeRestartActivityTask(intent?.component)
                context.startActivity(mainIntent)
                Runtime.getRuntime().exit(0)
            }
        )
    }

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
                                text = stringResource(R.string.backup_title),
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
                item { Spacer(modifier = Modifier.height(20.dp)) }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.header_backup),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(200.dp)
                        )
                    }
                }

                item {
                    val interactionSource = remember { MutableInteractionSource() }
                    val shape = RoundedCornerShape(64.dp)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = LocalIndication.current
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                enabled = !enabled
                                setFlag(BackupPrefs.KEY_ENABLED, enabled)
                            },
                        shape = shape,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        elevation = CardDefaults.cardElevation(0.dp)
                    ) {
                        ListItem(
                            modifier = Modifier.padding(vertical = 4.dp),
                            headlineContent = {
                                Text(
                                    text = stringResource(R.string.backup_master_title),
                                    fontFamily = GoogleSansFlex,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            },
                            trailingContent = {
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        enabled = it
                                        setFlag(BackupPrefs.KEY_ENABLED, it)
                                    },
                                    thumbContent = {
                                        Icon(
                                            imageVector = if (enabled) Icons.Rounded.Check else Icons.Rounded.Close,
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize)
                                        )
                                    }
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                item {
                    Text(
                        text = stringResource(R.string.backup_destinations_header),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )

                    val rowCount = 1 + (if (webDavOn) 1 else 0) + 1 + (if (localOn) 1 else 0)
                    var rowIndex = 0

                    Column(
                        modifier = Modifier.animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        WearSegmentedSwitchItem(
                            icon = Icons.Rounded.Dns,
                            title = stringResource(R.string.backup_webdav_title),
                            subtitle = if (webDavUrl.isNotBlank()) webDavUrl else stringResource(R.string.backup_webdav_desc),
                            containerColor = Color(0xFFD9BAFD),
                            iconColor = Color(0xFF5629A4),
                            index = rowIndex++,
                            count = rowCount,
                            checked = webDavOn,
                            enabled = enabled,
                            onCheckedChange = { checked ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (checked) {
                                    if (webDavUrl.isBlank()) {
                                        showWebDavDialog = true
                                    } else {
                                        webDavOn = true
                                        setFlag(BackupPrefs.KEY_WEBDAV, true)
                                    }
                                } else {
                                    webDavOn = false
                                    setFlag(BackupPrefs.KEY_WEBDAV, false)
                                }
                            }
                        )
                        if (webDavOn) {
                            WearSegmentedItem(
                                icon = Icons.Rounded.Edit,
                                title = stringResource(R.string.backup_webdav_configure),
                                subtitle = webDavUser,
                                containerColor = Color(0xFFC7C7C7),
                                iconColor = Color(0xFF2C2C2C),
                                index = rowIndex++,
                                count = rowCount,
                                enabled = enabled,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showWebDavDialog = true
                                }
                            )
                        }

                        WearSegmentedSwitchItem(
                            icon = Icons.Rounded.Folder,
                            title = stringResource(R.string.backup_local_title),
                            subtitle = folderName ?: stringResource(R.string.backup_local_desc),
                            containerColor = Color(0xFFFFB683),
                            iconColor = Color(0xFF753403),
                            index = rowIndex++,
                            count = rowCount,
                            checked = localOn,
                            enabled = enabled,
                            onCheckedChange = { checked ->
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (checked) {
                                    if (localUriSet) {
                                        localOn = true
                                        setFlag(BackupPrefs.KEY_LOCAL, true)
                                    } else {
                                        folderLauncher.launch(null)
                                    }
                                } else {
                                    localOn = false
                                    setFlag(BackupPrefs.KEY_LOCAL, false)
                                }
                            }
                        )
                        if (localOn) {
                            WearSegmentedItem(
                                icon = Icons.Rounded.Folder,
                                title = stringResource(R.string.backup_local_choose),
                                subtitle = "",
                                containerColor = Color(0xFFC7C7C7),
                                iconColor = Color(0xFF2C2C2C),
                                index = rowIndex++,
                                count = rowCount,
                                enabled = enabled,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    folderLauncher.launch(null)
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                item {
                    Text(
                        text = stringResource(R.string.backup_what_header),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )

                    val quickActionsIcon = ImageVector.vectorResource(R.drawable.ic_quick_actions)
                    val rows = listOf(
                        Triple(BackupCategory.Settings, Icons.Rounded.Settings, R.string.backup_cat_settings),
                        Triple(BackupCategory.Medicines, Icons.Rounded.Medication, R.string.backup_cat_medicines),
                        Triple(BackupCategory.Events, Icons.Rounded.Event, R.string.backup_cat_events),
                        Triple(BackupCategory.QuickActions, quickActionsIcon, R.string.settings_presets_title)
                    )
                    val palette = listOf(
                        Color(0xFFFCBD00) to Color(0xFF6D3A01),
                        Color(0xFF40C4FF) to Color(0xFF003B5C),
                        Color(0xFFFFB683) to Color(0xFF753403),
                        Color(0xFF80DA88) to Color(0xFF00522C)
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        rows.forEachIndexed { index, (category, icon, titleRes) ->
                            val checked = categories[category] ?: true
                            WearSegmentedSwitchItem(
                                icon = icon,
                                title = stringResource(titleRes),
                                subtitle = "",
                                containerColor = palette[index].first,
                                iconColor = palette[index].second,
                                index = index,
                                count = rows.size,
                                checked = checked,
                                enabled = enabled,
                                isCompact = true,
                                onCheckedChange = { value ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    categories[category] = value
                                    setFlag(category.prefKey, value)
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                item {
                    val dateText = if (lastSync > 0L) {
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(lastSync))
                    } else {
                        ""
                    }
                    val errorText = lastError
                    val statusText = when {
                        syncing -> stringResource(R.string.backup_syncing)
                        errorText != null -> stringResource(R.string.backup_last_error, errorText)
                        lastSync > 0L -> stringResource(R.string.backup_last_sync, dateText)
                        else -> stringResource(R.string.backup_never)
                    }

                    Text(
                        text = stringResource(R.string.backup_status_header),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )
                    WearSegmentedItem(
                        icon = Icons.Rounded.Sync,
                        title = stringResource(R.string.backup_sync_now),
                        subtitle = statusText,
                        containerColor = Color(0xFF67D4FF),
                        iconColor = Color(0xFF004E5D),
                        index = 0,
                        count = 1,
                        enabled = enabled && hasDestination && !syncing,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            runSync()
                        }
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                }

                item {
                    Text(
                        text = stringResource(R.string.settings_backup_header),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
                    )

                    val transferCount = 3 + (if (canUndo) 1 else 0)
                    Column(
                        modifier = Modifier.animateContentSize(),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        WearSegmentedItem(
                            icon = Icons.Rounded.CloudUpload,
                            title = stringResource(R.string.settings_export_title),
                            subtitle = stringResource(R.string.settings_export_desc),
                            containerColor = Color(0xFF80DA88),
                            iconColor = Color(0xFF00522C),
                            index = 0,
                            count = transferCount,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val timestamp = Calendar.getInstance().timeInMillis
                                exportLauncher.launch("med_backup_$timestamp.json")
                            }
                        )
                        WearSegmentedItem(
                            icon = Icons.Rounded.CloudDownload,
                            title = stringResource(R.string.settings_import_title),
                            subtitle = stringResource(R.string.settings_import_desc),
                            containerColor = Color(0xFF67D4FF),
                            iconColor = Color(0xFF004E5D),
                            index = 1,
                            count = transferCount,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                importLauncher.launch(
                                    arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain")
                                )
                            }
                        )
                        WearSegmentedItem(
                            icon = Icons.Rounded.TableChart,
                            title = stringResource(R.string.settings_export_csv_title),
                            subtitle = stringResource(R.string.settings_export_csv_desc),
                            containerColor = Color(0xFFB5CCFF),
                            iconColor = Color(0xFF1C2F5C),
                            index = 2,
                            count = transferCount,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val timestamp = Calendar.getInstance().timeInMillis
                                exportCsvLauncher.launch("med_data_$timestamp.csv")
                            }
                        )
                        if (canUndo) {
                            WearSegmentedItem(
                                icon = Icons.Rounded.Restore,
                                title = stringResource(R.string.backup_undo_title),
                                subtitle = stringResource(R.string.backup_undo_desc),
                                containerColor = Color(0xFFFFB4AB),
                                iconColor = Color(0xFF690005),
                                index = 3,
                                count = transferCount,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch {
                                        val ok = Backup.undoLastImport(context)
                                        canUndo = Backup.hasUndo(context)
                                        if (ok) {
                                            Toast.makeText(context, R.string.backup_undo_done, Toast.LENGTH_SHORT).show()
                                            showRestart = true
                                        }
                                    }
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }
        }
    }
}