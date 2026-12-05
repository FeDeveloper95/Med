package com.fedeveloper95.med.services

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.documentfile.provider.DocumentFile
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.fedeveloper95.med.ItemType
import com.fedeveloper95.med.PREF_PRESETS
import com.fedeveloper95.med.PREF_PRESETS_ORDERED
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.ObjectInputStream
import java.io.ObjectStreamClass
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class BackupCategory(val prefKey: String) {
    Settings("cat_settings"),
    Medicines("cat_medicines"),
    Events("cat_events"),
    QuickActions("cat_quick_actions")
}

enum class ImportMode { Merge, Replace, AddOnly }

class ImportResult(val itemsChanged: Int, val settingsChanged: Int)

class CsvImportException(message: String?) : Exception(message)

internal class Doc(
    val entries: Map<String, String>,
    val items: Map<Long, MedData>,
    val ts: Map<String, Long>,
    val at: Long
)

class PendingImport internal constructor(internal val doc: Doc, val isCsv: Boolean) {
    val itemCount: Int get() = doc.items.size
    val entryCount: Int get() = doc.entries.size
}

object BackupPrefs {
    const val NAME = "med_backup"
    const val KEY_ENABLED = "enabled"
    const val KEY_WEBDAV = "dest_webdav"
    const val KEY_LOCAL = "dest_local"
    const val KEY_WEBDAV_URL = "webdav_url"
    const val KEY_WEBDAV_USER = "webdav_user"
    const val KEY_WEBDAV_PASS = "webdav_pass"
    const val KEY_LOCAL_URI = "local_uri"
    const val KEY_LAST_SYNC = "last_sync"
    const val KEY_LAST_ERROR = "last_error"

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context) = prefs(context).getBoolean(KEY_ENABLED, false)

    fun category(context: Context, category: BackupCategory) =
        prefs(context).getBoolean(category.prefKey, true)

    fun selectedCategories(context: Context): Set<BackupCategory> =
        BackupCategory.values().filter { category(context, it) }.toSet()

    fun webDavUrl(context: Context) = prefs(context).getString(KEY_WEBDAV_URL, "") ?: ""

    fun webDavUser(context: Context) = prefs(context).getString(KEY_WEBDAV_USER, "") ?: ""

    fun webDavPassword(context: Context): String {
        val stored = prefs(context).getString(KEY_WEBDAV_PASS, null) ?: return ""
        return try {
            Secrets.decrypt(stored)
        } catch (e: Exception) {
            ""
        }
    }

    fun setWebDav(context: Context, url: String, user: String, password: String?) {
        val editor = prefs(context).edit()
            .putString(KEY_WEBDAV_URL, url.trim())
            .putString(KEY_WEBDAV_USER, user.trim())
        if (password != null) {
            editor.putString(KEY_WEBDAV_PASS, if (password.isEmpty()) "" else Secrets.encrypt(password))
        }
        editor.apply()
    }

    fun isWebDavConfigured(context: Context) = webDavUrl(context).isNotBlank()

    fun localUri(context: Context): Uri? =
        prefs(context).getString(KEY_LOCAL_URI, null)?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }

    fun localFolderName(context: Context): String? {
        val uri = localUri(context) ?: return null
        return try {
            DocumentFile.fromTreeUri(context, uri)?.name
        } catch (e: Exception) {
            null
        }
    }

    fun lastSync(context: Context) = prefs(context).getLong(KEY_LAST_SYNC, 0L)

    fun lastError(context: Context): String? = prefs(context).getString(KEY_LAST_ERROR, null)

    fun hasAnyDestination(context: Context): Boolean {
        val p = prefs(context)
        val webDav = p.getBoolean(KEY_WEBDAV, false) && isWebDavConfigured(context)
        val local = p.getBoolean(KEY_LOCAL, false) && localUri(context) != null
        return webDav || local
    }
}

private object Secrets {
    private const val ALIAS = "med_backup_key"
    private const val PROVIDER = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generator.generateKey()
    }

    fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    fun decrypt(stored: String): String {
        if (stored.isEmpty()) return ""
        val raw = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, raw, 0, 12))
        return String(cipher.doFinal(raw, 12, raw.size - 12), Charsets.UTF_8)
    }
}

private class LegacyObjectInputStream(inputStream: InputStream) : ObjectInputStream(inputStream) {
    override fun readClassDescriptor(): ObjectStreamClass {
        val desc = super.readClassDescriptor()
        return try {
            val clazz = Class.forName(desc.name)
            ObjectStreamClass.lookup(clazz) ?: desc
        } catch (e: Exception) {
            desc
        }
    }
}

private interface Remote {
    suspend fun read(): ByteArray?
    suspend fun write(bytes: ByteArray)
}

private class RemoteConflictException : Exception()

private class Target(val id: String, val name: String, val network: Boolean, val remote: Remote)

private class Rec<T>(val value: T, val ts: Long)

private enum class Strategy { Sync, Merge, AddOnly, Replace }

private class WebDavRemote(
    private val baseUrl: String,
    private val user: String,
    private val password: String
) : Remote {
    private var etag: String? = null
    private var existed = false

    private fun open(method: String): HttpURLConnection {
        val connection = URL(baseUrl.trimEnd('/') + "/" + Backup.FILE_NAME).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 15000
        connection.readTimeout = 30000
        if (user.isNotEmpty() || password.isNotEmpty()) {
            val token = Base64.encodeToString("$user:$password".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            connection.setRequestProperty("Authorization", "Basic $token")
        }
        return connection
    }

    override suspend fun read(): ByteArray? = withContext(Dispatchers.IO) {
        val connection = open("GET")
        try {
            when (val code = connection.responseCode) {
                200 -> {
                    etag = connection.getHeaderField("ETag")
                    existed = true
                    val bytes = connection.inputStream.use { it.readBytes() }
                    if (!Backup.isValid(bytes)) throw IOException("Backup file is damaged")
                    bytes
                }

                404 -> {
                    etag = null
                    existed = false
                    null
                }

                else -> throw IOException("HTTP $code")
            }
        } finally {
            connection.disconnect()
        }
    }

    override suspend fun write(bytes: ByteArray) {
        withContext(Dispatchers.IO) {
            val connection = open("PUT")
            try {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                val tag = etag
                if (existed && tag != null && !tag.startsWith("W/")) {
                    connection.setRequestProperty("If-Match", tag)
                } else if (!existed) {
                    connection.setRequestProperty("If-None-Match", "*")
                }
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
                val code = connection.responseCode
                if (code == 412) throw RemoteConflictException()
                if (code !in 200..299) throw IOException("HTTP $code")
            } finally {
                connection.disconnect()
            }
        }
    }
}

private class LocalRemote(private val context: Context, private val treeUri: Uri) : Remote {
    private fun directory(): DocumentFile =
        DocumentFile.fromTreeUri(context, treeUri) ?: throw IOException("Folder unavailable")

    private fun readFile(file: DocumentFile): ByteArray? =
        context.contentResolver.openInputStream(file.uri)?.use { it.readBytes() }

    private fun historyFiles(folder: DocumentFile): List<DocumentFile> =
        folder.listFiles()
            .filter { it.isFile && (it.name ?: "").startsWith("med_backup_") && (it.name ?: "").endsWith(".json") }
            .sortedByDescending { it.name ?: "" }

    override suspend fun read(): ByteArray? = withContext(Dispatchers.IO) {
        val dir = directory()
        val main = dir.findFile(Backup.FILE_NAME)
        val mainBytes = main?.let { readFile(it) }
        if (mainBytes != null && Backup.isValid(mainBytes)) return@withContext mainBytes

        val folder = dir.findFile(Backup.HISTORY_DIR)
        if (folder != null) {
            for (file in historyFiles(folder)) {
                val bytes = readFile(file)
                if (bytes != null && Backup.isValid(bytes)) return@withContext bytes
            }
        }
        if (main != null) throw IOException("Backup file is damaged")
        null
    }

    override suspend fun write(bytes: ByteArray) {
        withContext(Dispatchers.IO) {
            val dir = directory()
            val file = dir.findFile(Backup.FILE_NAME)
                ?: dir.createFile("application/json", Backup.FILE_NAME)
                ?: throw IOException("Cannot create file")
            context.contentResolver.openOutputStream(file.uri, "wt")?.use {
                it.write(bytes)
                it.flush()
            } ?: throw IOException("Cannot write file")

            val check = readFile(file)
            if (check == null || !check.contentEquals(bytes)) throw IOException("Verification failed")

            try {
                writeHistory(dir, bytes)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun writeHistory(dir: DocumentFile, bytes: ByteArray) {
        val folder = dir.findFile(Backup.HISTORY_DIR) ?: dir.createDirectory(Backup.HISTORY_DIR) ?: return
        val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val name = "med_backup_$day.json"
        if (folder.findFile(name) == null) {
            val file = folder.createFile("application/json", name) ?: return
            context.contentResolver.openOutputStream(file.uri, "wt")?.use { it.write(bytes) }
        }
        historyFiles(folder).drop(Backup.HISTORY_KEEP).forEach { it.delete() }
    }
}

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val kind = inputData.getString("kind") ?: "all"
        val ok = Backup.syncAll(applicationContext, kind)
        return if (ok || runAttemptCount >= 2) Result.success() else Result.retry()
    }
}

object Backup {
    const val FILE_NAME = "med_backup.json"
    const val HISTORY_DIR = "history"
    const val HISTORY_KEEP = 7
    private const val DOC_VERSION = 2
    private const val SNAPSHOT_KEEP = 3
    private const val MAX_IMPORT_BYTES = 32 * 1024 * 1024
    private const val NS_SETTINGS = "s"
    private const val NS_PREFS = "p"
    private const val NS_TYPES = "c"

    private val NAMESPACES = mapOf(
        NS_SETTINGS to "med_settings",
        NS_PREFS to "med_prefs",
        NS_TYPES to "med_custom_types_prefs"
    )

    private val EXCLUDED_KEYS = setOf(
        "pref_app_lock",
        "pref_use_wearos",
        "pref_wear_ring_alarms",
        "pref_wear_enabled_events",
        "pref_auto_updates",
        "profile_photo_uri"
    )

    private val mutex = Mutex()
    private val metaLock = Any()
    private val metaExecutor = Executors.newSingleThreadExecutor()
    private val listeners = mutableListOf<SharedPreferences.OnSharedPreferenceChangeListener>()

    @Volatile
    private var attached = false

    @Volatile
    private var applying = false

    @Volatile
    private var applyingUntil = 0L

    @Volatile
    private var startedActivities = 0

    @Volatile
    private var lastForegroundSync = 0L

    fun attach(context: Context) {
        if (attached) return
        attached = true
        val app = context.applicationContext

        NAMESPACES.values.forEach { name ->
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key != null && key !in EXCLUDED_KEYS) onLocalChange(app)
            }
            listeners.add(listener)
            app.getSharedPreferences(name, Context.MODE_PRIVATE).registerOnSharedPreferenceChangeListener(listener)
        }

        (app as? Application)?.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                startedActivities++
                if (startedActivities == 1) onForeground(app)
            }

            override fun onActivityStopped(activity: Activity) {
                if (startedActivities > 0) startedActivities--
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })

        metaExecutor.execute {
            try {
                refreshMeta(app)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        BackupScheduler.reschedule(app)
        onForeground(app)
    }

    fun onLocalChange(context: Context) {
        val app = context.applicationContext
        if (applying || System.currentTimeMillis() < applyingUntil) return
        metaExecutor.execute {
            try {
                refreshMeta(app)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        if (!BackupPrefs.isEnabled(app)) return
        BackupScheduler.enqueueAll(app, 8)
    }

    fun onConfigChanged(context: Context) {
        val app = context.applicationContext
        BackupScheduler.reschedule(app)
        if (BackupPrefs.isEnabled(app)) BackupScheduler.enqueueAll(app, 1)
    }

    private fun onForeground(context: Context) {
        val now = System.currentTimeMillis()
        if (now - lastForegroundSync < 30_000L) return
        lastForegroundSync = now
        if (BackupPrefs.isEnabled(context)) BackupScheduler.enqueueAll(context, 1)
    }

    suspend fun syncAll(context: Context, kind: String = "all", force: Boolean = false): Boolean = mutex.withLock {
        val app = context.applicationContext
        if (!BackupPrefs.isEnabled(app)) return@withLock true

        val targets = buildTargets(app).filter {
            when (kind) {
                "net" -> it.network
                "local" -> !it.network
                else -> true
            }
        }
        if (targets.isEmpty()) return@withLock true

        val errors = mutableListOf<String>()
        for (target in targets) {
            var attempt = 0
            while (true) {
                try {
                    syncOne(app, target, force)
                    break
                } catch (e: RemoteConflictException) {
                    attempt++
                    if (attempt >= 3) {
                        errors.add("${target.name}: conflict")
                        break
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    errors.add("${target.name}: ${e.message ?: e.javaClass.simpleName}")
                    break
                }
            }
        }

        val editor = BackupPrefs.prefs(app).edit()
        if (errors.isEmpty()) {
            editor.putLong(BackupPrefs.KEY_LAST_SYNC, System.currentTimeMillis())
            editor.remove(BackupPrefs.KEY_LAST_ERROR)
        } else {
            editor.putString(BackupPrefs.KEY_LAST_ERROR, errors.joinToString("; "))
        }
        editor.apply()
        errors.isEmpty()
    }

    private fun buildTargets(context: Context): List<Target> {
        val p = BackupPrefs.prefs(context)
        val result = mutableListOf<Target>()
        if (p.getBoolean(BackupPrefs.KEY_WEBDAV, false) && BackupPrefs.isWebDavConfigured(context)) {
            result.add(
                Target(
                    "webdav",
                    "WebDAV",
                    true,
                    WebDavRemote(
                        BackupPrefs.webDavUrl(context),
                        BackupPrefs.webDavUser(context),
                        BackupPrefs.webDavPassword(context)
                    )
                )
            )
        }
        val localUri = BackupPrefs.localUri(context)
        if (p.getBoolean(BackupPrefs.KEY_LOCAL, false) && localUri != null) {
            result.add(Target("local", "Local", false, LocalRemote(context, localUri)))
        }
        return result
    }

    private suspend fun syncOne(context: Context, target: Target, force: Boolean) {
        val categories = BackupPrefs.selectedCategories(context)
        if (categories.isEmpty()) return

        val state = refreshMeta(context)
        val localEntries = state.entries.filterKeys { entryCategory(it) in categories }
        val localItems = state.items.filterValues { itemCategory(it) in categories }

        val remoteBytes = target.remote.read()
        val remoteDoc = remoteBytes?.let { parseDoc(it) }
        val remoteEntries = remoteDoc?.entries.orEmpty().filterKeys { entryCategory(it) in categories }
        val remoteItems = remoteDoc?.items.orEmpty().filterValues { itemCategory(it) in categories }
        val remoteTs = remoteDoc?.ts.orEmpty()

        val base = loadBase(context, target.id)
        val baseEntries = base?.entries.orEmpty().filterKeys { entryCategory(it) in categories }
        val baseItems = base?.items.orEmpty().filterValues { itemCategory(it) in categories }

        val mergedEntries = mergeEntries(Strategy.Sync, baseEntries, localEntries, remoteEntries, state.ts, remoteTs)
        val mergedItems = mergeItems(Strategy.Sync, baseItems, localItems, remoteItems, state.ts, remoteTs)

        if (!force && baseItems.size >= 5 && mergedItems.size * 2 < baseItems.size) {
            throw IOException("Too many items would be removed")
        }

        val localValuesChanged = mergedEntries.mapValues { it.value.value } != localEntries ||
                mergedItems.mapValues { it.value.value } != localItems
        if (localValuesChanged) {
            val latest = refreshMeta(context)
            val latestEntries = latest.entries.filterKeys { entryCategory(it) in categories }
            val latestItems = latest.items.filterValues { itemCategory(it) in categories }
            if (latestEntries != localEntries || latestItems != localItems) throw RemoteConflictException()
            applyState(context, categories, localEntries, mergedEntries, mergedItems, true)
        }

        val outEntries = LinkedHashMap<String, String>()
        val outItems = LinkedHashMap<Long, MedData>()
        val outTs = LinkedHashMap<String, Long>()
        remoteDoc?.entries?.forEach { (k, v) ->
            if (entryCategory(k) !in categories) {
                outEntries[k] = v
                remoteTs[k]?.let { outTs[k] = it }
            }
        }
        remoteDoc?.items?.forEach { (id, item) ->
            if (itemCategory(item) !in categories) {
                outItems[id] = item
                remoteTs["i:$id"]?.let { outTs["i:$id"] = it }
            }
        }
        mergedEntries.forEach { (k, r) ->
            outEntries[k] = r.value
            outTs[k] = r.ts
        }
        mergedItems.forEach { (id, r) ->
            outItems[id] = r.value
            outTs["i:$id"] = r.ts
        }

        val remoteChanged = remoteDoc == null ||
                outEntries != remoteDoc.entries ||
                outItems != remoteDoc.items ||
                outTs != remoteDoc.ts
        if (remoteChanged) {
            target.remote.write(buildDoc(outEntries, outItems.values, outTs, System.currentTimeMillis()))
        }

        saveBase(
            context,
            target.id,
            mergedEntries.mapValues { it.value.value },
            mergedItems.mapValues { it.value.value }
        )
    }

    suspend fun readImport(context: Context, uri: Uri): PendingImport = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IOException("Cannot read file")
        if (bytes.size > MAX_IMPORT_BYTES) throw IOException("File too large")
        val text = String(bytes, Charsets.UTF_8)
        if (text.trimStart().startsWith("{")) {
            PendingImport(parseDoc(bytes), false)
        } else {
            val items = try {
                CsvPortability.parseCsv(text)
            } catch (e: Exception) {
                throw CsvImportException(e.message)
            }
            PendingImport(Doc(emptyMap(), items.associateBy { it.id }, emptyMap(), 0L), true)
        }
    }

    suspend fun applyImport(
        context: Context,
        pending: PendingImport,
        mode: ImportMode,
        categories: Set<BackupCategory> = BackupPrefs.selectedCategories(context),
        takeSnapshot: Boolean = true
    ): ImportResult = mutex.withLock {
        withContext(Dispatchers.IO) {
            val app = context.applicationContext
            val doc = pending.doc
            if (pending.isCsv && doc.items.isEmpty()) return@withContext ImportResult(0, 0)

            val state = refreshMeta(app)
            val localEntries = state.entries.filterKeys { entryCategory(it) in categories }
            val localItems = state.items.filterValues { itemCategory(it) in categories }
            val docEntries = doc.entries.filterKeys { entryCategory(it) in categories && !isExcluded(it) }
            val docItems = doc.items.filterValues { itemCategory(it) in categories }

            val strategy = when (mode) {
                ImportMode.Merge -> Strategy.Merge
                ImportMode.Replace -> Strategy.Replace
                ImportMode.AddOnly -> Strategy.AddOnly
            }
            val touchEntries = !pending.isCsv && (mode != ImportMode.Replace || doc.entries.isNotEmpty())

            val mergedItems = mergeItems(strategy, emptyMap(), localItems, docItems, state.ts, doc.ts)
            val mergedEntries = if (touchEntries) {
                mergeEntries(strategy, emptyMap(), localEntries, docEntries, state.ts, doc.ts)
            } else {
                localEntries.mapValues { Rec(it.value, state.ts[it.key] ?: 0L) }
            }

            val itemsChanged = (localItems.keys + mergedItems.keys).count { localItems[it] != mergedItems[it]?.value }
            val settingsChanged = (localEntries.keys + mergedEntries.keys).count { localEntries[it] != mergedEntries[it]?.value }

            if (takeSnapshot) writeSnapshot(app, state)
            applyState(app, categories, localEntries, mergedEntries, mergedItems, touchEntries)
            ImportResult(itemsChanged, settingsChanged)
        }
    }

    fun hasUndo(context: Context): Boolean = snapshotFiles(context).isNotEmpty()

    suspend fun undoLastImport(context: Context): Boolean = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val file = snapshotFiles(app).firstOrNull() ?: return@withContext false
        val doc = try {
            parseDoc(file.readBytes())
        } catch (e: Exception) {
            return@withContext false
        }
        applyImport(app, PendingImport(doc, false), ImportMode.Replace, BackupCategory.values().toSet(), false)
        file.delete()
        true
    }

    suspend fun exportJson(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val app = context.applicationContext
            val categories = BackupPrefs.selectedCategories(app)
            val state = refreshMeta(app)
            val entries = state.entries.filterKeys { entryCategory(it) in categories }
            val items = state.items.filterValues { itemCategory(it) in categories }
            val ts = state.ts.filterKeys { key ->
                if (key.startsWith("i:")) {
                    val id = key.removePrefix("i:").toLongOrNull()
                    id != null && items.containsKey(id)
                } else {
                    entries.containsKey(key)
                }
            }
            val bytes = buildDoc(entries, items.values, ts, System.currentTimeMillis())
            app.contentResolver.openOutputStream(uri, "wt")?.use {
                it.write(bytes)
                it.flush()
            } ?: return@withContext false
            val check = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            check != null && check.contentEquals(bytes)
        } catch (e: Exception) {
            false
        }
    }

    suspend fun exportCsv(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val items = DataRepository.loadData(context)
            context.contentResolver.openOutputStream(uri, "wt")?.use {
                it.write(CsvPortability.toCsv(items).toByteArray(Charsets.UTF_8))
                it.flush()
            } ?: return@withContext false
            true
        } catch (e: Exception) {
            false
        }
    }

    internal fun isValid(bytes: ByteArray): Boolean = try {
        parseDoc(bytes)
        true
    } catch (e: Exception) {
        false
    }

    private fun isExcluded(entryKey: String): Boolean =
        entryKey.substringBefore(':') == NS_SETTINGS && entryKey.substringAfter(':') in EXCLUDED_KEYS

    private fun unionHistory(
        primary: HashMap<LocalDate, LocalTime>,
        secondary: HashMap<LocalDate, LocalTime>
    ): HashMap<LocalDate, LocalTime> {
        val result = HashMap(secondary)
        result.putAll(primary)
        return result
    }

    private fun mergeEntries(
        strategy: Strategy,
        base: Map<String, String>,
        local: Map<String, String>,
        remote: Map<String, String>,
        tsL: Map<String, Long>,
        tsR: Map<String, Long>
    ): Map<String, Rec<String>> {
        val out = LinkedHashMap<String, Rec<String>>()
        val keys = LinkedHashSet<String>()
        keys.addAll(local.keys)
        keys.addAll(remote.keys)
        if (strategy == Strategy.Sync) keys.addAll(base.keys)

        for (key in keys) {
            val l = local[key]
            val r = remote[key]
            val lts = tsL[key] ?: 0L
            val rts = tsR[key] ?: 0L
            when (strategy) {
                Strategy.Replace -> if (r != null) out[key] = Rec(r, rts)
                Strategy.AddOnly -> {
                    if (l != null) out[key] = Rec(l, lts) else if (r != null) out[key] = Rec(r, rts)
                }

                else -> {
                    val b = if (strategy == Strategy.Sync) base[key] else null
                    when {
                        l == r -> if (l != null) out[key] = Rec(l, maxOf(lts, rts))
                        l == b -> if (r != null) out[key] = Rec(r, rts)
                        r == b -> if (l != null) out[key] = Rec(l, lts)
                        l == null -> out[key] = Rec(r!!, rts)
                        r == null -> out[key] = Rec(l, lts)
                        else -> out[key] = if (rts > lts) Rec(r, rts) else Rec(l, lts)
                    }
                }
            }
        }
        return out
    }

    private fun mergeItems(
        strategy: Strategy,
        base: Map<Long, MedData>,
        local: Map<Long, MedData>,
        remote: Map<Long, MedData>,
        tsL: Map<String, Long>,
        tsR: Map<String, Long>
    ): Map<Long, Rec<MedData>> {
        val result = LinkedHashMap<Long, Rec<MedData>>()
        val orphans = mutableListOf<Rec<MedData>>()
        val ids = LinkedHashSet<Long>()
        ids.addAll(local.keys)
        ids.addAll(remote.keys)
        if (strategy == Strategy.Sync) ids.addAll(base.keys)

        for (id in ids) {
            val key = "i:$id"
            val l = local[id]
            val r = remote[id]
            val lts = tsL[key] ?: 0L
            val rts = tsR[key] ?: 0L
            when (strategy) {
                Strategy.Replace -> if (r != null) result[id] = Rec(r, rts)
                Strategy.AddOnly -> {
                    if (l != null && r != null) {
                        result[id] = Rec(l.copy(takenHistory = unionHistory(l.takenHistory, r.takenHistory)), lts)
                    } else if (l != null) {
                        result[id] = Rec(l, lts)
                    } else if (r != null) {
                        result[id] = Rec(r, rts)
                    }
                }

                else -> {
                    val b = if (strategy == Strategy.Sync) base[id] else null
                    when {
                        l == r -> if (l != null) result[id] = Rec(l, maxOf(lts, rts))
                        l == b -> if (r != null) result[id] = Rec(r, rts)
                        r == b -> if (l != null) result[id] = Rec(l, lts)
                        l == null -> orphans.add(Rec(r!!, rts))
                        r == null -> orphans.add(Rec(l, lts))
                        else -> {
                            val remoteWins = rts > lts
                            val winner = if (remoteWins) r else l
                            val loser = if (remoteWins) l else r
                            result[id] = Rec(
                                winner.copy(takenHistory = unionHistory(winner.takenHistory, loser.takenHistory)),
                                maxOf(lts, rts)
                            )
                        }
                    }
                }
            }
        }

        for (orphan in orphans) {
            val groupId = orphan.value.groupId ?: continue
            if (orphan.value.takenHistory.isEmpty()) continue
            val targets = result.values.filter { it.value.groupId == groupId && it.value.type == orphan.value.type }
            for (target in targets) {
                val history = HashMap(target.value.takenHistory)
                orphan.value.takenHistory.forEach { (date, time) ->
                    if (!history.containsKey(date)) history[date] = time
                }
                result[target.value.id] = Rec(target.value.copy(takenHistory = history), maxOf(target.ts, orphan.ts))
            }
        }
        return result
    }

    private fun applyState(
        context: Context,
        categories: Set<BackupCategory>,
        localEntries: Map<String, String>,
        mergedEntries: Map<String, Rec<String>>,
        mergedItems: Map<Long, Rec<MedData>>,
        touchEntries: Boolean
    ) {
        applying = true
        try {
            if (touchEntries) {
                applyEntries(context, localEntries, mergedEntries.mapValues { it.value.value })
            }

            val currentItems = DataRepository.loadData(context)
            val rebuilt = ArrayList<MedData>()
            val existingIds = HashSet<Long>()
            for (item in currentItems) {
                existingIds.add(item.id)
                if (itemCategory(item) !in categories) {
                    rebuilt.add(item)
                } else {
                    mergedItems[item.id]?.let { rebuilt.add(it.value) }
                }
            }
            for ((id, rec) in mergedItems) {
                if (id !in existingIds) rebuilt.add(rec.value)
            }

            val before = currentItems.associateBy { it.id }
            DataRepository.saveData(context, rebuilt)

            rebuilt.forEach { item ->
                if (item.type == ItemType.Medicine && before[item.id] != item) {
                    try {
                        NotificationReceiver.scheduleNotification(context, item)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }

            commitState(context, mergedEntries, mergedItems)
            context.sendBroadcast(Intent("com.fedeveloper95.med.RELOAD_DATA").setPackage(context.packageName))
        } finally {
            applyingUntil = System.currentTimeMillis() + 5000L
            applying = false
        }
    }

    private fun applyEntries(
        context: Context,
        localEntries: Map<String, String>,
        mergedEntries: Map<String, String>
    ) {
        for ((ns, name) in NAMESPACES) {
            val prefix = "$ns:"
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            var changed = false
            for (key in localEntries.keys) {
                if (key.startsWith(prefix) && key !in mergedEntries) {
                    editor.remove(key.removePrefix(prefix))
                    changed = true
                }
            }
            for ((key, value) in mergedEntries) {
                if (key.startsWith(prefix) && localEntries[key] != value && !isExcluded(key)) {
                    putEncoded(editor, key.removePrefix(prefix), value)
                    changed = true
                }
            }
            if (changed) editor.commit()
        }
    }

    private fun captureEntries(context: Context): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for ((ns, name) in NAMESPACES) {
            val all = context.getSharedPreferences(name, Context.MODE_PRIVATE).all
            for ((key, value) in all) {
                if (ns == NS_SETTINGS && key in EXCLUDED_KEYS) continue
                encode(value)?.let { out["$ns:$key"] = it }
            }
        }
        return out
    }

    private fun encode(value: Any?): String? = when (value) {
        is Boolean -> "b:$value"
        is Int -> "i:$value"
        is Long -> "l:$value"
        is Float -> "f:$value"
        is String -> "s:$value"
        is Set<*> -> "a:" + JSONArray(value.map { it.toString() }.sorted()).toString()
        else -> null
    }

    private fun putEncoded(editor: SharedPreferences.Editor, key: String, encoded: String) {
        val tag = encoded.substringBefore(':')
        val value = encoded.substringAfter(':')
        when (tag) {
            "b" -> editor.putBoolean(key, value.toBoolean())
            "i" -> editor.putInt(key, value.toInt())
            "l" -> editor.putLong(key, value.toLong())
            "f" -> editor.putFloat(key, value.toFloat())
            "a" -> {
                val array = JSONArray(value)
                val set = HashSet<String>()
                for (i in 0 until array.length()) set.add(array.getString(i))
                editor.putStringSet(key, set)
            }

            else -> editor.putString(key, value)
        }
    }

    private fun entryCategory(key: String): BackupCategory {
        val ns = key.substringBefore(':')
        val name = key.substringAfter(':')
        return when {
            ns == NS_TYPES -> BackupCategory.Medicines
            ns == NS_SETTINGS && (name == PREF_PRESETS || name == PREF_PRESETS_ORDERED) -> BackupCategory.QuickActions
            else -> BackupCategory.Settings
        }
    }

    private fun itemCategory(item: MedData): BackupCategory =
        if (item.type == ItemType.Medicine) BackupCategory.Medicines else BackupCategory.Events

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun buildDoc(
        entries: Map<String, String>,
        items: Collection<MedData>,
        ts: Map<String, Long>,
        at: Long
    ): ByteArray {
        val payload = JSONObject()
        payload.put("exportedAt", at)
        val entriesJson = JSONObject()
        entries.forEach { (k, v) -> entriesJson.put(k, v) }
        payload.put("entries", entriesJson)
        val itemsJson = JSONArray()
        items.forEach { itemsJson.put(it.toJson()) }
        payload.put("items", itemsJson)
        val tsJson = JSONObject()
        ts.forEach { (k, v) -> tsJson.put(k, v) }
        payload.put("ts", tsJson)

        val payloadText = payload.toString()
        val root = JSONObject()
        root.put("v", DOC_VERSION)
        root.put("app", "med")
        root.put("checksum", sha256(payloadText))
        root.put("payload", payloadText)
        return root.toString().toByteArray(Charsets.UTF_8)
    }

    internal fun parseDoc(bytes: ByteArray): Doc {
        val root = JSONObject(String(bytes, Charsets.UTF_8))
        if (root.has("payload")) {
            if (root.optInt("v", 0) != DOC_VERSION) throw IOException("Unsupported backup version")
            val payloadText = root.getString("payload")
            if (sha256(payloadText) != root.optString("checksum")) throw IOException("Checksum mismatch")
            return docFromPayload(JSONObject(payloadText))
        }
        if (root.has("med_data_v2") || root.has("med_prefs") || root.has("med_settings") || root.has("med_data_file")) {
            return parseLegacy(root)
        }
        throw IOException("Unrecognized backup")
    }

    private fun docFromPayload(payload: JSONObject): Doc {
        val entries = LinkedHashMap<String, String>()
        payload.optJSONObject("entries")?.let { json ->
            json.keys().forEach { key -> entries[key] = json.getString(key) }
        }
        val items = LinkedHashMap<Long, MedData>()
        val array = payload.optJSONArray("items") ?: JSONArray()
        for (i in 0 until array.length()) {
            val item = MedData.fromJson(array.getJSONObject(i))
            items[item.id] = item
        }
        val ts = LinkedHashMap<String, Long>()
        payload.optJSONObject("ts")?.let { json ->
            json.keys().forEach { key -> ts[key] = json.getLong(key) }
        }
        return Doc(entries, items, ts, payload.optLong("exportedAt", 0L))
    }

    private fun parseLegacy(root: JSONObject): Doc {
        val entries = LinkedHashMap<String, String>()
        fun readPrefs(name: String, ns: String) {
            val json = root.optJSONObject(name) ?: return
            json.keys().forEach { key ->
                if (ns == NS_SETTINGS && key in EXCLUDED_KEYS) return@forEach
                val encoded = when (val value = json.get(key)) {
                    is Boolean -> "b:$value"
                    is Int -> "i:$value"
                    is Long -> "l:$value"
                    is Double -> "f:${value.toFloat()}"
                    is String -> "s:$value"
                    is JSONArray -> {
                        val list = ArrayList<String>()
                        for (i in 0 until value.length()) list.add(value.getString(i))
                        "a:" + JSONArray(list.sorted()).toString()
                    }

                    else -> null
                }
                if (encoded != null) entries["$ns:$key"] = encoded
            }
        }
        readPrefs("med_prefs", NS_PREFS)
        readPrefs("med_settings", NS_SETTINGS)

        val items = LinkedHashMap<Long, MedData>()
        root.optJSONArray("med_data_v2")?.let { array ->
            for (i in 0 until array.length()) {
                try {
                    val item = MedData.fromJson(array.getJSONObject(i))
                    items[item.id] = item
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        if (root.has("med_data_file")) {
            try {
                val bytes = Base64.decode(root.getString("med_data_file"), Base64.DEFAULT)
                val stream = LegacyObjectInputStream(ByteArrayInputStream(bytes))
                val oldList = stream.readObject() as? java.util.ArrayList<*>
                stream.close()
                oldList?.forEach { old ->
                    if (old is j4.p1) {
                        try {
                            val migratedType = when (old.f.name) {
                                "Medicine", "b" -> ItemType.Medicine
                                else -> ItemType.Event
                            }
                            if (!items.containsKey(old.d)) {
                                items[old.d] = MedData(
                                    id = old.d,
                                    groupId = old.e,
                                    type = migratedType,
                                    title = old.g,
                                    iconName = old.h,
                                    colorCode = old.i,
                                    frequencyLabel = old.j,
                                    creationDate = old.k,
                                    creationTime = old.l,
                                    takenHistory = old.m,
                                    recurrenceDays = old.n,
                                    endDate = old.o,
                                    notes = null,
                                    displayOrder = 0,
                                    intervalGap = null,
                                    category = null
                                )
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return Doc(entries, items, emptyMap(), 0L)
    }

    private fun writeAtomic(file: File, bytes: ByteArray) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(file)) {
            file.writeBytes(bytes)
            tmp.delete()
        }
    }

    private fun stateFile(context: Context) = File(context.filesDir, "backup_state.json")

    private fun loadState(context: Context): Doc? {
        val file = stateFile(context)
        if (!file.exists()) return null
        return try {
            parseDoc(file.readBytes())
        } catch (e: Exception) {
            null
        }
    }

    private fun saveState(context: Context, doc: Doc) {
        try {
            writeAtomic(stateFile(context), buildDoc(doc.entries, doc.items.values, doc.ts, doc.at))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun refreshMeta(context: Context): Doc = synchronized(metaLock) {
        val entries = captureEntries(context)
        val items = DataRepository.loadData(context).associateBy { it.id }
        val previous = loadState(context)
        val now = System.currentTimeMillis()
        val ts = HashMap<String, Long>()
        if (previous != null) {
            ts.putAll(previous.ts)
            for ((key, value) in entries) {
                if (previous.entries[key] != value) ts[key] = now
            }
            for ((id, item) in items) {
                if (previous.items[id] != item) ts["i:$id"] = now
            }
        }
        val alive = HashSet<String>()
        alive.addAll(entries.keys)
        items.keys.forEach { alive.add("i:$it") }
        ts.keys.retainAll(alive)
        val state = Doc(entries, items, ts, now)
        saveState(context, state)
        state
    }

    private fun commitState(
        context: Context,
        mergedEntries: Map<String, Rec<String>>,
        mergedItems: Map<Long, Rec<MedData>>
    ) {
        synchronized(metaLock) {
            val previous = loadState(context)
            val entries = captureEntries(context)
            val items = DataRepository.loadData(context).associateBy { it.id }
            val ts = HashMap<String, Long>()
            previous?.let { ts.putAll(it.ts) }
            mergedEntries.forEach { (key, rec) -> ts[key] = rec.ts }
            mergedItems.forEach { (id, rec) -> ts["i:$id"] = rec.ts }
            val alive = HashSet<String>()
            alive.addAll(entries.keys)
            items.keys.forEach { alive.add("i:$it") }
            ts.keys.retainAll(alive)
            saveState(context, Doc(entries, items, ts, System.currentTimeMillis()))
        }
    }

    private fun baseFile(context: Context, id: String) = File(context.filesDir, "backup_base_$id.json")

    private fun loadBase(context: Context, id: String): Doc? {
        val file = baseFile(context, id)
        if (!file.exists()) return null
        return try {
            parseDoc(file.readBytes())
        } catch (e: Exception) {
            null
        }
    }

    private fun saveBase(
        context: Context,
        id: String,
        entries: Map<String, String>,
        items: Map<Long, MedData>
    ) {
        try {
            writeAtomic(baseFile(context, id), buildDoc(entries, items.values, emptyMap(), 0L))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun snapshotDir(context: Context): File {
        val dir = File(context.filesDir, "backup_snapshots")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun snapshotFiles(context: Context): List<File> =
        (snapshotDir(context).listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.startsWith("pre_import_") && it.name.endsWith(".json") }
            .sortedByDescending { it.name }

    private fun writeSnapshot(context: Context, state: Doc) {
        try {
            val name = "pre_import_" + System.currentTimeMillis() + ".json"
            writeAtomic(
                File(snapshotDir(context), name),
                buildDoc(state.entries, state.items.values, state.ts, System.currentTimeMillis())
            )
            snapshotFiles(context).drop(SNAPSHOT_KEEP).forEach { it.delete() }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

object BackupScheduler {
    private const val PERIODIC = "med_backup_periodic"

    fun enqueueAll(context: Context, delaySeconds: Long) {
        val p = BackupPrefs.prefs(context)
        if (p.getBoolean(BackupPrefs.KEY_WEBDAV, false)) enqueue(context, "net", delaySeconds, true)
        if (p.getBoolean(BackupPrefs.KEY_LOCAL, false)) enqueue(context, "local", delaySeconds, false)
    }

    private fun enqueue(context: Context, kind: String, delaySeconds: Long, needsNetwork: Boolean) {
        val builder = OneTimeWorkRequestBuilder<BackupWorker>()
            .setInputData(workDataOf("kind" to kind))
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
        if (needsNetwork) {
            builder.setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        }
        WorkManager.getInstance(context).enqueueUniqueWork("med_backup_$kind", ExistingWorkPolicy.REPLACE, builder.build())
    }

    fun reschedule(context: Context) {
        val manager = WorkManager.getInstance(context)
        val p = BackupPrefs.prefs(context)
        if (!BackupPrefs.isEnabled(context) || !BackupPrefs.hasAnyDestination(context)) {
            manager.cancelUniqueWork(PERIODIC)
            return
        }
        val builder = PeriodicWorkRequestBuilder<BackupWorker>(3, TimeUnit.HOURS)
            .setInputData(workDataOf("kind" to "all"))
        if (!p.getBoolean(BackupPrefs.KEY_LOCAL, false)) {
            builder.setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        }
        manager.enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, builder.build())
    }
}