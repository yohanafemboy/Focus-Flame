package com.focusflame.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Servizio in primo piano: ogni ~0,7 s controlla quale app è davanti
 * (UsageStatsManager) e, se va bloccata, apre BlockActivity.
 */
class MonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_RUN, "Protezione attiva", NotificationManager.IMPORTANCE_LOW)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_DONE, "Sessioni completate", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(this, CH_RUN)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("FocusFlame è attivo")
            .setContentText("Sto proteggendo la tua concentrazione")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(ID_RUN, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(ID_RUN, n)
        }
        if (job == null) job = scope.launch { loop() }
        return START_STICKY
    }

    @Suppress("DEPRECATION")
    private suspend fun loop() {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        var lastQuery = System.currentTimeMillis() - 5_000
        var current: String? = null
        var lastShownPkg: String? = null
        var lastShownAt = 0L
        var lastMinute = System.currentTimeMillis()
        var usage: Map<String, Long> = emptyMap()
        var usageTs = 0L

        while (scope.isActive) {
            val now = System.currentTimeMillis()
            try {
                // 1) quale app è in primo piano?
                val events = usm.queryEvents(lastQuery, now)
                val e = UsageEvents.Event()
                while (events.hasNextEvent()) {
                    events.getNextEvent(e)
                    if (e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) current = e.packageName
                }
                lastQuery = now - 1_000

                // 2) va bloccata?
                val pkg = current
                if (pkg != null && pkg != packageName) {
                    val v = Engine.check(pkg) { p ->
                        if (System.currentTimeMillis() - usageTs > 5_000) {
                            usage = UsageRepo.todayMap(this@MonitorService)
                            usageTs = System.currentTimeMillis()
                        }
                        usage[p] ?: 0L
                    }
                    if (v.blocked && !(pkg == lastShownPkg && now - lastShownAt < 1_500)) {
                        lastShownPkg = pkg
                        lastShownAt = now
                        startActivity(
                            Intent(this, BlockActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                .putExtra(BlockActivity.EXTRA_PKG, pkg)
                                .putExtra(BlockActivity.EXTRA_TITLE, v.title)
                                .putExtra(BlockActivity.EXTRA_DETAIL, v.detail)
                                .putExtra(BlockActivity.EXTRA_UNTIL, v.until)
                                .putExtra(BlockActivity.EXTRA_COLOR, v.color)
                        )
                    }
                }

                // 3) un minuto di concentrazione per la serie 🔥
                if (now - lastMinute >= 60_000L) {
                    lastMinute = now
                    if (Engine.anyActive()) Store.addMinute()
                }

                // 4) sessione terminata?
                if (Store.expireSession()) notifyDone()
            } catch (ex: Exception) {
                // permesso revocato o errore transitorio: riprova al giro dopo
            }
            delay(700)
        }
    }

    private fun notifyDone() {
        val n = Notification.Builder(this, CH_DONE)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Sessione completata 🔥")
            .setContentText("Ottimo lavoro, la tua serie è al sicuro.")
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(ID_DONE, n)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CH_RUN = "run"
        const val CH_DONE = "done"
        const val ID_RUN = 1
        const val ID_DONE = 2
    }
}
