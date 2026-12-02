package com.sanvo.app.unlock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sanvo.app.data.VocabEngine

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val state = VocabEngine.loadState(context)
            if (state.unlockNotifyEnabled) {
                UnlockMonitorService.start(context)
            }
        }
    }
}
