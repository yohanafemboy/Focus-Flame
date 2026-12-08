package com.focusflame.app

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class PermState(
    val usage: Boolean = false,
    val overlay: Boolean = false,
    val notif: Boolean = true,
    val battery: Boolean = false
) {
    val core get() = usage && overlay
}

object Perms {
    @Suppress("DEPRECATION")
    fun usage(ctx: Context): Boolean {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        } else {
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun overlay(ctx: Context) = Settings.canDrawOverlays(ctx)

    fun notif(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun battery(ctx: Context): Boolean {
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(ctx.packageName)
    }
}

/** Stato osservabile dei permessi, aggiornato a ogni onResume. */
object PermHolder {
    var state by mutableStateOf(PermState())

    fun refresh(ctx: Context) {
        state = PermState(Perms.usage(ctx), Perms.overlay(ctx), Perms.notif(ctx), Perms.battery(ctx))
    }
}
