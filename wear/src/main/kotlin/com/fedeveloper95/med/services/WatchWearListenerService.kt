package com.fedeveloper95.med.services

import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

class WatchWearListenerService : WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        WearDataManager.initialize(applicationContext)
        WearDataManager.onDataChanged(dataEvents)

        for (event in dataEvents) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            if (event.dataItem.uri.path != "/trigger_alarm") continue

            val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
            val timestamp = dataMap.getLong("timestamp", 0L)

            if (timestamp != 0L && System.currentTimeMillis() - timestamp > MAX_ALARM_AGE_MS) continue

            val prefs = getSharedPreferences("wear_alarm", MODE_PRIVATE)
            if (timestamp != 0L && prefs.getLong("last_alarm_timestamp", 0L) == timestamp) continue
            prefs.edit().putLong("last_alarm_timestamp", timestamp).apply()

            val title = dataMap.getString("title", "")
            val itemIds = dataMap.getLongArray("item_ids") ?: longArrayOf()
            val notifId = dataMap.getInt("notif_id", -1)

            WatchAlarmNotifier.show(applicationContext, title, itemIds, notifId)
        }
    }

    private companion object {
        const val MAX_ALARM_AGE_MS = 5 * 60 * 1000L
    }
}