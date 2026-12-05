package com.fedeveloper95.med.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WearDailySyncReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WearSyncManager.initialize(appContext)
                WearSyncManager.pushAll(appContext)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                WearSyncManager.scheduleDailySync(appContext)
                pending.finish()
            }
        }
    }
}