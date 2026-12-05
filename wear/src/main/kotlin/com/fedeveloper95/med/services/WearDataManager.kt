package com.fedeveloper95.med.services

import android.annotation.SuppressLint
import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class WearItem(
    val title: String,
    val time: String,
    val isTaken: Boolean,
    val iconName: String,
    val colorCode: String
)

@SuppressLint("StaticFieldLeak")
object WearDataManager : DataClient.OnDataChangedListener {
    val enabledEvents = mutableStateListOf<String>()
    val availableEvents = mutableStateListOf<String>()
    val presetDetails = mutableStateListOf<String>()
    val medicines = mutableStateListOf<WearItem>()
    val eventsList = mutableStateListOf<WearItem>()
    val itemStates = mutableStateMapOf<String, Boolean>()
    var alarmsEnabled by mutableStateOf(true)

    private var dataClient: DataClient? = null
    private var lastRefresh = 0L
    private var app: Application? = null

    private data class PendingAdd(val item: WearItem, val baseline: Int, val at: Long)
    private data class PendingTaken(val isTaken: Boolean, val at: Long)
    private val pendingLock = Any()
    private val pendingAdds = mutableListOf<PendingAdd>()
    private val pendingTaken = HashMap<String, PendingTaken>()
    private val pendingDeletes = HashMap<String, Long>()

    fun initialize(context: Context) {
        if (dataClient == null) {
            val application = context.applicationContext as Application
            app = application
            dataClient = Wearable.getDataClient(application)
            dataClient?.addListener(this)

            application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
                override fun onActivityResumed(activity: Activity) = refresh()
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
                override fun onActivityStarted(activity: Activity) {}
                override fun onActivityPaused(activity: Activity) {}
                override fun onActivityStopped(activity: Activity) {}
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
                override fun onActivityDestroyed(activity: Activity) {}
            })

            synchronized(pendingLock) { loadPending() }
            refresh(force = true)
        }
    }

    private fun isToday(epochMillis: Long): Boolean =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()

    private fun persistPending() {
        val prefs = app?.getSharedPreferences("wear_pending", Context.MODE_PRIVATE) ?: return
        val adds = JSONArray()
        pendingAdds.forEach { add ->
            adds.put(
                JSONObject()
                    .put("title", add.item.title)
                    .put("time", add.item.time)
                    .put("icon", add.item.iconName)
                    .put("color", add.item.colorCode)
                    .put("baseline", add.baseline)
                    .put("at", add.at)
            )
        }
        val taken = JSONObject()
        pendingTaken.forEach { (title, p) ->
            taken.put(title, JSONObject().put("taken", p.isTaken).put("at", p.at))
        }
        val deletes = JSONObject()
        pendingDeletes.forEach { (title, at) -> deletes.put(title, at) }
        prefs.edit()
            .putString("adds", adds.toString())
            .putString("taken", taken.toString())
            .putString("deletes", deletes.toString())
            .apply()
    }

    private fun loadPending() {
        val prefs = app?.getSharedPreferences("wear_pending", Context.MODE_PRIVATE) ?: return
        try {
            pendingAdds.clear()
            pendingTaken.clear()
            pendingDeletes.clear()
            val adds = JSONArray(prefs.getString("adds", "[]"))
            for (i in 0 until adds.length()) {
                val o = adds.getJSONObject(i)
                val at = o.getLong("at")
                if (!isToday(at)) continue
                pendingAdds.add(
                    PendingAdd(
                        WearItem(o.getString("title"), o.getString("time"), false, o.getString("icon"), o.getString("color")),
                        o.getInt("baseline"),
                        at
                    )
                )
            }
            val taken = JSONObject(prefs.getString("taken", "{}"))
            taken.keys().forEach { title ->
                val o = taken.getJSONObject(title)
                if (isToday(o.getLong("at"))) pendingTaken[title] = PendingTaken(o.getBoolean("taken"), o.getLong("at"))
            }
            val deletes = JSONObject(prefs.getString("deletes", "{}"))
            deletes.keys().forEach { title ->
                val at = deletes.getLong(title)
                if (isToday(at)) pendingDeletes[title] = at
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun refresh(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastRefresh < 3000) return
        lastRefresh = now
        fetchInitialData()
        requestSyncFromPhone()
    }

    @SuppressLint("VisibleForTests")
    fun fetchInitialData() {
        dataClient?.dataItems?.addOnSuccessListener { items ->
            try {
                for (item in items) {
                    val dataMap = DataMapItem.fromDataItem(item).dataMap
                    when (item.uri.path) {
                        "/settings" -> applySettings(dataMap)
                        "/med_data" -> applyMedData(dataMap)
                    }
                }
            } finally {
                items.release()
            }
        }
    }

    private fun applySettings(dataMap: DataMap) {
        val alarms = dataMap.getBoolean("alarms_enabled", true)
        val available = (dataMap.getStringArray("available_events") ?: emptyArray()).filter { it.isNotBlank() }
        val enabled = (dataMap.getStringArray("enabled_events") ?: emptyArray())
            .filter { it.isNotBlank() && available.contains(it) }
        val details = (dataMap.getStringArray("preset_details") ?: emptyArray()).toList()

        Snapshot.withMutableSnapshot {
            alarmsEnabled = alarms
            availableEvents.clear(); availableEvents.addAll(available)
            enabledEvents.clear(); enabledEvents.addAll(enabled)
            presetDetails.clear(); presetDetails.addAll(details)
        }
    }

    private fun parseItems(maps: List<DataMap>): List<WearItem> = maps.mapNotNull { map ->
        val title = map.getString("title", "")
        if (title.isBlank()) null
        else WearItem(
            title = title,
            time = map.getString("time", ""),
            isTaken = map.getBoolean("isTaken", false),
            iconName = map.getString("iconName", ""),
            colorCode = map.getString("colorCode", "")
        )
    }

    private fun applyMedData(dataMap: DataMap) {
        val parsedMeds = parseItems(dataMap.getDataMapArrayList("medicines") ?: arrayListOf())
        val parsedEvs = parseItems(dataMap.getDataMapArrayList("events") ?: arrayListOf())
        val pushedOn = Instant.ofEpochMilli(dataMap.getLong("timestamp", 0L))
            .atZone(ZoneId.systemDefault()).toLocalDate()
        val isStale = pushedOn != LocalDate.now()
        val phoneMeds = if (isStale) parsedMeds.map { it.copy(isTaken = false) } else parsedMeds
        val phoneEvs = if (isStale) emptyList() else parsedEvs
        Log.d("WearData", "med_data meds=${parsedMeds.size} events=${parsedEvs.size} stale=$isStale")
        val meds: List<WearItem>
        val evs: List<WearItem>
        synchronized(pendingLock) {
            pendingAdds.removeAll { add ->
                !isToday(add.at) ||
                        phoneEvs.count { it.title == add.item.title } > add.baseline
            }
            val phoneAll = phoneMeds + phoneEvs
            pendingDeletes.entries.removeAll { (title, at) ->
                !isToday(at) || phoneAll.none { it.title == title }
            }
            pendingTaken.entries.removeAll { (title, p) ->
                !isToday(p.at) ||
                        phoneAll.firstOrNull { it.title == title }?.isTaken == p.isTaken
            }

            fun overlay(list: List<WearItem>) = list
                .filter { it.title !in pendingDeletes }
                .map { item -> pendingTaken[item.title]?.let { item.copy(isTaken = it.isTaken) } ?: item }

            persistPending()
            meds = overlay(phoneMeds)
            evs = overlay(phoneEvs + pendingAdds.map { it.item })
        }

        Snapshot.withMutableSnapshot {
            medicines.clear(); medicines.addAll(meds)
            eventsList.clear(); eventsList.addAll(evs)
            (meds + evs).forEach { itemStates[it.title] = it.isTaken }
        }
    }

    fun requestSyncFromPhone() {
        val request = PutDataMapRequest.create("/request_sync").apply {
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        dataClient?.putDataItem(request)

        val application = app ?: return
        Wearable.getNodeClient(application).connectedNodes.addOnSuccessListener { nodes ->
            nodes.forEach { node ->
                Wearable.getMessageClient(application).sendMessage(node.id, "/request_sync", ByteArray(0))
            }
        }
    }

    fun sendActionToPhone(path: String, itemIds: LongArray, notifId: Int) {
        val request = PutDataMapRequest.create(path).apply {
            dataMap.putLongArray("item_ids", itemIds)
            dataMap.putInt("notif_id", notifId)
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        dataClient?.putDataItem(request)
    }

    fun syncSettings() {
        val request = PutDataMapRequest.create("/settings_update").apply {
            dataMap.putBoolean("alarms_enabled", alarmsEnabled)
            dataMap.putStringArray("enabled_events", enabledEvents.toTypedArray())
            dataMap.putStringArray("available_events", availableEvents.toTypedArray())
            dataMap.putStringArray("preset_details", presetDetails.toTypedArray())
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        dataClient?.putDataItem(request)
    }

    fun styleFor(eventName: String): Pair<String, String> {
        val detail = presetDetails.find { it.startsWith("$eventName|") }
        if (detail != null) {
            val parts = detail.split("|")
            return (parts.getOrNull(1) ?: "Event") to (parts.getOrNull(2) ?: "dynamic")
        }
        val known = eventsList.find { it.title.equals(eventName, ignoreCase = true) }
            ?: medicines.find { it.title.equals(eventName, ignoreCase = true) }
        return if (known != null) known.iconName to known.colorCode else "Event" to "dynamic"
    }

    fun sendEventToPhone(eventName: String) {
        val (icon, color) = styleFor(eventName)
        val item = WearItem(
            title = eventName,
            time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
            isTaken = false,
            iconName = icon,
            colorCode = color
        )
        synchronized(pendingLock) {
            pendingDeletes.remove(eventName)
            pendingAdds.add(
                PendingAdd(item, baseline = eventsList.count { it.title == eventName }, at = System.currentTimeMillis())
            )
            persistPending()
        }
        eventsList.add(item)
        itemStates[eventName] = false

        val request = PutDataMapRequest.create("/new_event/${System.nanoTime()}").apply {
            dataMap.putString("event_name", eventName)
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        dataClient?.putDataItem(request)
    }

    fun openUrlOnPhone(url: String) {
        val request = PutDataMapRequest.create("/open_url").apply {
            dataMap.putString("url", url)
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        dataClient?.putDataItem(request)
    }

    fun setItemTaken(itemName: String, isTaken: Boolean, type: String) {
        itemStates[itemName] = isTaken
        synchronized(pendingLock) {
            pendingTaken[itemName] = PendingTaken(isTaken, System.currentTimeMillis())
            persistPending()
        }

        if (type == "medicine") {
            val idx = medicines.indexOfFirst { it.title == itemName }
            if (idx != -1) medicines[idx] = medicines[idx].copy(isTaken = isTaken)
        } else {
            val idx = eventsList.indexOfFirst { it.title == itemName }
            if (idx != -1) eventsList[idx] = eventsList[idx].copy(isTaken = isTaken)
        }

        val request = PutDataMapRequest.create("/item_taken/${System.nanoTime()}").apply {
            dataMap.putString("item_name", itemName)
            dataMap.putBoolean("is_taken", isTaken)
            dataMap.putString("item_type", type)
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        dataClient?.putDataItem(request)
    }

    fun deleteItem(itemName: String, type: String) {
        itemStates.remove(itemName)
        synchronized(pendingLock) {
            pendingDeletes[itemName] = System.currentTimeMillis()
            pendingAdds.removeAll { it.item.title == itemName }
            persistPending()
        }

        if (type == "medicine") {
            medicines.removeAll { it.title == itemName }
        } else {
            eventsList.removeAll { it.title == itemName }
        }

        val request = PutDataMapRequest.create("/delete_item/${System.nanoTime()}").apply {
            dataMap.putString("item_name", itemName)
            dataMap.putString("item_type", type)
            dataMap.putLong("timestamp", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()
        dataClient?.putDataItem(request)
    }

    @SuppressLint("VisibleForTests")
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
            when (event.dataItem.uri.path) {
                "/settings" -> applySettings(dataMap)
                "/med_data" -> applyMedData(dataMap)
            }
        }
    }
}