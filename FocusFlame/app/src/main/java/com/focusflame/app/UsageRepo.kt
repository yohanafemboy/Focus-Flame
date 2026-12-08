package com.focusflame.app

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import java.util.Calendar

object UsageRepo {
    private fun midnight(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** pkg -> ms di utilizzo da mezzanotte. */
    fun todayMap(ctx: Context): Map<String, Long> {
        return try {
            val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            usm.queryAndAggregateUsageStats(midnight(), System.currentTimeMillis())
                .mapValues { it.value.totalTimeInForeground }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    /** Totale di oggi e le app più usate (solo app con icona nel launcher). */
    fun todayTop(ctx: Context, n: Int = 6): Pair<Long, List<Pair<String, Long>>> {
        val pm = ctx.packageManager
        val list = todayMap(ctx)
            .filter { it.value >= 30_000L && it.key != ctx.packageName && pm.getLaunchIntentForPackage(it.key) != null }
            .toList()
            .sortedByDescending { it.second }
        return list.sumOf { it.second } to list.take(n)
    }

    fun installed(ctx: Context): List<AppInfo> {
        val pm = ctx.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0)
            .map { AppInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.pkg != ctx.packageName }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }

    fun label(ctx: Context, pkg: String): String = try {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }
}
