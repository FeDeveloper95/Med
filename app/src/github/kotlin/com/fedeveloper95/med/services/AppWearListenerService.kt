package com.fedeveloper95.med.services

import android.content.Intent
import android.net.Uri
import android.util.Log
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class AppWearListenerService : WearableListenerService() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "FORCE_SYNC") {
            runBlocking(Dispatchers.IO) { WearSyncManager.pushMedData(applicationContext) }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        WearSyncManager.initialize(applicationContext)

        runBlocking(Dispatchers.IO) {
            for (event in dataEvents) {
                if (event.type != DataEvent.TYPE_CHANGED) continue
                val uri = event.dataItem.uri
                val path = uri.path ?: continue
                Log.d("WearSync", "data path=$path")
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap

                when (path) {
                    "/open_url" -> {
                        val url = dataMap.getString("url")
                        if (url != null) {
                            try {
                                startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                        deleteItem(uri)
                    }

                    "/action_take", "/action_snooze" -> {
                        val itemIds = dataMap.getLongArray("item_ids")
                        if (itemIds != null) {
                            val notifId = dataMap.getInt("notif_id", -1)
                            val actionIntent = Intent(applicationContext, NotificationReceiver::class.java).apply {
                                action = if (path == "/action_take") NotificationReceiver.ACTION_TAKEN
                                else NotificationReceiver.ACTION_SNOOZE
                                putExtra("ITEM_IDS", itemIds)
                                putExtra("NOTIF_ID", notifId)
                            }
                            applicationContext.sendBroadcast(actionIntent)
                        }
                        deleteItem(uri)
                    }

                    else -> WearSyncManager.handleWearAction(applicationContext, uri, dataMap)
                }
            }
        }
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        Log.d("WearSync", "message path=${messageEvent.path}")
        if (messageEvent.path == "/request_sync") {
            runBlocking(Dispatchers.IO) {
                WearSyncManager.initialize(applicationContext)
                WearSyncManager.pushAllThrottled(applicationContext)
            }
        }
    }

    private fun deleteItem(uri: Uri) {
        try {
            Tasks.await(Wearable.getDataClient(applicationContext).deleteDataItems(uri))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}