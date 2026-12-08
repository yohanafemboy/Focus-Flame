package com.focusflame.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Store.init(context)
        if (Perms.usage(context) && Perms.overlay(context)) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, MonitorService::class.java))
            } catch (e: Exception) {
                // il sistema può rifiutare l'avvio: verrà riavviato all'apertura dell'app
            }
        }
    }
}
