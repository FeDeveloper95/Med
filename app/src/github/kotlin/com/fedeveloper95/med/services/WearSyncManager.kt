package com.fedeveloper95.med.services

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.util.Log
import com.fedeveloper95.med.ItemType
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@SuppressLint("StaticFieldLeak")
object WearSyncManager {
    private var dataClient: DataClient? = null
    private var appContext: Context? = null

    private fun routeOf(path: String): String = "/" + path.trim('/').substringBefore('/')

    private val ACTION_PATHS = setOf(
        "/request_sync", "/new_event", "/item_taken", "/delete_item", "/settings_update"
    )

    private val actionLock = Any()
    private val handledActions = LinkedHashSet<String>()

    fun initialize(context: Context) {
        if (dataClient == null) {
            appContext = context.applicationContext
            dataClient = Wearable.getDataClient(appContext!!)
        }
    }


    @SuppressLint("VisibleForTests")
    fun processPendingWearActions(context: Context) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val buffer = Tasks.await(Wearable.getDataClient(appCtx).dataItems)
                val pending = ArrayList<Pair<Uri, DataMap>>()
                try {
                    for (item in buffer) {
                        val path = item.uri.path ?: continue
                        if (routeOf(path) in ACTION_PATHS) {
                            pending.add(item.uri to DataMapItem.fromDataItem(item).dataMap)
                        }
                    }
                } finally {
                    buffer.release()
                }
                pending.sortedBy { it.second.getLong("timestamp") }
                    .forEach { (uri, map) -> handleWearAction(appCtx, uri, map) }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    @SuppressLint("VisibleForTests")
    fun handleWearAction(context: Context, uri: Uri, dataMap: DataMap) {
        val path = uri.path ?: return
        val route = routeOf(path)
        if (route !in ACTION_PATHS) return

        synchronized(actionLock) {
            val key = uri.toString() + "#" + dataMap.getLong("timestamp")
            if (!handledActions.add(key)) return
            if (handledActions.size > 64) handledActions.remove(handledActions.first())

            Log.d("WearSync", "handle $path")
            initialize(context)

            when (route) {
                "/request_sync" -> pushAllThrottled(context)
                "/settings_update" -> {
                    val alarms = dataMap.getBoolean("alarms_enabled", true)
                    val events = dataMap.getStringArray("enabled_events") ?: emptyArray()
                    context.getSharedPreferences("med_settings", Context.MODE_PRIVATE).edit()
                        .putBoolean("pref_wear_ring_alarms", alarms)
                        .putStringSet("pref_wear_enabled_events", events.toSet())
                        .apply()
                    pushSettings(context)
                }
                else -> {
                    if (applyWearActionToStorage(context, route, dataMap)) {
                        notifyAppDataChanged(context)
                        pushMedData(context)
                    }
                }
            }

            try {
                Tasks.await(Wearable.getDataClient(context.applicationContext).deleteDataItems(uri))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun notifyAppDataChanged(context: Context) {
        context.sendBroadcast(Intent("com.fedeveloper95.med.RELOAD_DATA").setPackage(context.packageName))
        context.sendBroadcast(Intent("com.fedeveloper95.med.REFRESH_DATA").setPackage(context.packageName))
    }

    private fun matchesItem(itemTitle: String, itemName: String, cleanItemName: String): Boolean {
        val title = itemTitle.trim()
        return title.equals(cleanItemName, ignoreCase = true) ||
                itemName.contains(title, ignoreCase = true) ||
                cleanItemName.contains(title, ignoreCase = true)
    }

    private fun applyWearActionToStorage(context: Context, path: String, dataMap: DataMap): Boolean {
        val items = DataRepository.loadData(context).toMutableList()
        val today = LocalDate.now()
        var updated = false

        when (path) {
            "/item_taken" -> {
                val itemName = dataMap.getString("item_name") ?: return false
                val isTaken = dataMap.getBoolean("is_taken")
                val cleanItemName = if (itemName.contains("-")) itemName.substringAfter("-").trim() else itemName.trim()

                for (i in items.indices) {
                    val item = items[i]
                    if (matchesItem(item.title, itemName, cleanItemName)) {
                        val history = HashMap(item.takenHistory)
                        if (isTaken) history[today] = LocalTime.now() else history.remove(today)
                        items[i] = item.copy(takenHistory = history)
                        updated = true
                    }
                }
            }
            "/delete_item" -> {
                val itemName = dataMap.getString("item_name") ?: return false
                val cleanItemName = if (itemName.contains("-")) itemName.substringAfter("-").trim() else itemName.trim()

                val iterator = items.iterator()
                while (iterator.hasNext()) {
                    if (matchesItem(iterator.next().title, itemName, cleanItemName)) {
                        iterator.remove()
                        updated = true
                    }
                }
            }
            "/new_event" -> {
                val eventName = dataMap.getString("event_name") ?: return false
                val prefs = context.getSharedPreferences("med_settings", Context.MODE_PRIVATE)
                val preset = loadPresetParts(prefs).firstOrNull {
                    (it.getOrNull(1) ?: "").equals(eventName, ignoreCase = true)
                }
                val foundIcon = preset?.getOrNull(2) ?: "Event"
                val foundColor = preset?.getOrNull(3) ?: "dynamic"

                items.add(
                    MedData(
                        id = System.nanoTime(),
                        groupId = System.currentTimeMillis(),
                        type = ItemType.Event,
                        title = eventName,
                        iconName = foundIcon,
                        colorCode = foundColor,
                        frequencyLabel = "",
                        creationDate = LocalDate.now(),
                        creationTime = LocalTime.now(),
                        takenHistory = hashMapOf(),
                        recurrenceDays = null,
                        endDate = null,
                        notes = null,
                        displayOrder = 0,
                        intervalGap = null,
                        category = null,
                        notificationType = 0,
                        medicineType = 0,
                        dose = 0.0,
                        unit = "",
                        totalQuantity = 0.0
                    )
                )
                updated = true
            }
        }

        if (updated) DataRepository.saveData(context, items)
        return updated
    }

    private fun loadPresetParts(prefs: SharedPreferences): List<List<String>> {
        val result = ArrayList<List<String>>()
        val json = prefs.getString("pref_presets_ordered", null)
        if (json != null) {
            try {
                val arr = JSONArray(json)
                for (i in 0 until arr.length()) result.add(arr.getString(i).split("|"))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else {
            prefs.getStringSet("pref_presets", null)?.forEach { result.add(it.split("|")) }
        }
        return result
    }


    fun pushMedData(context: Context) {
        initialize(context)
        val items = DataRepository.loadData(context)
            .sortedWith(compareBy({ it.displayOrder }, { it.creationTime }))
        val today = LocalDate.now()
        val medicinesList = ArrayList<DataMap>()
        val eventsList = ArrayList<DataMap>()

        items.forEach { item ->
            if (item.iconName == "DIVIDER" || item.title.isBlank()) return@forEach

            val itemData = DataMap().apply {
                putString("title", item.title)
                putString("time", item.creationTime.format(DateTimeFormatter.ofPattern("HH:mm")))
                putBoolean("isTaken", item.takenHistory.containsKey(today))
                putString("iconName", item.iconName ?: "")
                putString("colorCode", item.colorCode ?: "")
            }

            when (item.type) {
                ItemType.Medicine -> {
                    val isAfterStart = !today.isBefore(item.creationDate)
                    val isBeforeEnd = item.endDate == null || !today.isAfter(item.endDate)
                    val isCorrectDay =
                        item.recurrenceDays.isNullOrEmpty() || item.recurrenceDays.contains(today.dayOfWeek)
                    val isCorrectGap =
                        item.intervalGap == null ||
                                ChronoUnit.DAYS.between(item.creationDate, today) % item.intervalGap == 0L
                    if (isAfterStart && isBeforeEnd && isCorrectDay && isCorrectGap) medicinesList.add(itemData)
                }
                ItemType.Event -> if (item.creationDate == today) eventsList.add(itemData)
                ItemType.Illness -> {
                    val isAfterStart = !today.isBefore(item.creationDate)
                    val isBeforeEnd = item.endDate == null || !today.isAfter(item.endDate)
                    if (isAfterStart && isBeforeEnd) eventsList.add(itemData)
                }
                else -> {}
            }
        }
        syncData(medicinesList, eventsList)
    }

    fun pushSettings(context: Context) {
        initialize(context)
        val prefs = context.getSharedPreferences("med_settings", Context.MODE_PRIVATE)
        val ringOnWatch = prefs.getBoolean("pref_wear_ring_alarms", true)

        val allNames = LinkedHashSet<String>()
        val presetDetails = ArrayList<String>()
        loadPresetParts(prefs).forEach { parts ->
            val name = parts.getOrNull(1)
            if (!name.isNullOrBlank()) {
                allNames.add(name)
                presetDetails.add(name + "|" + (parts.getOrNull(2) ?: "Event") + "|" + (parts.getOrNull(3) ?: "dynamic"))
            }
        }

        val saved = prefs.getStringSet("pref_wear_enabled_events", null)
        val enabled = saved?.filter { allNames.contains(it) }?.toSet() ?: allNames
        syncSettings(ringOnWatch, enabled, allNames, presetDetails)
    }

    private val pushLock = Any()
    private var lastPushAt = 0L

    fun pushAll(context: Context) {
        pushMedData(context)
        pushSettings(context)
    }

    fun pushAllThrottled(context: Context) {
        synchronized(pushLock) {
            val now = System.currentTimeMillis()
            if (now - lastPushAt < 3000) return
            lastPushAt = now
        }
        pushAll(context)
    }

    fun scheduleDailySync(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val trigger = LocalDate.now().plusDays(1).atTime(0, 1)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pending = PendingIntent.getBroadcast(
            context,
            7311,
            Intent(context, WearDailySyncReceiver::class.java)
                .setAction("com.fedeveloper95.med.WEAR_DAILY_SYNC"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    }

    private fun putAndAwait(request: PutDataRequest) {
        val task = dataClient?.putDataItem(request) ?: return
        try {
            Tasks.await(task)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @SuppressLint("VisibleForTests")
    fun syncData(medicines: ArrayList<DataMap>, events: ArrayList<DataMap>) {
        val request = PutDataMapRequest.create("/med_data").apply {
            dataMap.putDataMapArrayList("medicines", medicines)
            dataMap.putDataMapArrayList("events", events)
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        putAndAwait(request)
        Log.d("WearSync", "pushed med_data meds=${medicines.size} events=${events.size}")
        appContext?.let { scheduleDailySync(it) }
    }

    @SuppressLint("VisibleForTests")
    fun syncSettings(
        alarmsEnabled: Boolean,
        enabledEvents: Set<String>,
        availableEvents: Set<String>,
        presetDetails: List<String> = emptyList()
    ) {
        val request = PutDataMapRequest.create("/settings").apply {
            dataMap.putBoolean("alarms_enabled", alarmsEnabled)
            dataMap.putStringArray("enabled_events", enabledEvents.toTypedArray())
            dataMap.putStringArray("available_events", availableEvents.toTypedArray())
            dataMap.putStringArray("preset_details", presetDetails.toTypedArray())
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        putAndAwait(request)
    }

    fun triggerWatchAlarm(itemIds: LongArray, title: String, notifId: Int) {
        val request = PutDataMapRequest.create("/trigger_alarm").apply {
            dataMap.putLongArray("item_ids", itemIds)
            dataMap.putString("title", title)
            dataMap.putInt("notif_id", notifId)
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        putAndAwait(request)
        appContext?.let { pushAll(it) }
    }
}