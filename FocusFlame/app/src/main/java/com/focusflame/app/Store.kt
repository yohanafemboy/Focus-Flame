package com.focusflame.app

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.LocalDate

/** Tutti i dati vivono solo in SharedPreferences sul telefono. */
object Store {
    private lateinit var prefs: SharedPreferences
    private val gson = Gson()
    private var inited = false

    val schedules = MutableStateFlow<List<Schedule>>(emptyList())
    val session = MutableStateFlow<FocusSession?>(null)
    val settings = MutableStateFlow(AppSettings())
    /** "yyyy-MM-dd" -> minuti di concentrazione di quel giorno */
    val minutes = MutableStateFlow<Map<String, Int>>(emptyMap())

    fun init(ctx: Context) {
        if (inited) return
        inited = true
        prefs = ctx.applicationContext.getSharedPreferences("focusflame", Context.MODE_PRIVATE)
        try {
            prefs.getString("schedules", null)?.let {
                val t = object : TypeToken<List<Schedule>>() {}.type
                schedules.value = gson.fromJson<List<Schedule>>(it, t) ?: emptyList()
            }
            prefs.getString("session", null)?.let {
                session.value = gson.fromJson(it, FocusSession::class.java)
            }
            prefs.getString("settings", null)?.let {
                settings.value = gson.fromJson(it, AppSettings::class.java) ?: AppSettings()
            }
            prefs.getString("minutes", null)?.let {
                val t = object : TypeToken<Map<String, Int>>() {}.type
                minutes.value = gson.fromJson<Map<String, Int>>(it, t) ?: emptyMap()
            }
        } catch (e: Exception) {
            // dati corrotti: si riparte puliti
        }
        expireSession()
    }

    private fun save() {
        prefs.edit()
            .putString("schedules", gson.toJson(schedules.value))
            .putString("session", gson.toJson(session.value))
            .putString("settings", gson.toJson(settings.value))
            .putString("minutes", gson.toJson(minutes.value))
            .apply()
    }

    // ---- blocchi programmati ----
    fun upsert(s: Schedule) {
        val list = schedules.value
        schedules.value = if (list.any { it.id == s.id }) list.map { if (it.id == s.id) s else it } else list + s
        save()
    }

    fun delete(id: String) {
        schedules.value = schedules.value.filter { it.id != id }
        save()
    }

    // ---- sessione blocca ora ----
    fun startSession(apps: List<String>, durationMin: Int) {
        val now = System.currentTimeMillis()
        session.value = FocusSession(now, now + durationMin * 60_000L, apps)
        save()
    }

    /** Ritorna true se una sessione è appena terminata. */
    fun expireSession(): Boolean {
        val s = session.value ?: return false
        if (s.endAt > System.currentTimeMillis()) return false
        session.value = null
        save()
        return true
    }

    // ---- impostazioni ----
    fun updateSettings(f: (AppSettings) -> AppSettings) {
        settings.value = f(settings.value)
        save()
    }

    // ---- serie (streak) ----
    fun todayKey(): String = LocalDate.now().toString()

    fun addMinute() {
        val k = todayKey()
        val m = minutes.value.toMutableMap()
        m[k] = (m[k] ?: 0) + 1
        // conserva solo gli ultimi ~2 anni
        if (m.size > 800) m.keys.sorted().take(m.size - 800).forEach { m.remove(it) }
        minutes.value = m
        save()
    }

    fun streak(): Int {
        val goal = settings.value.goalMin.coerceAtLeast(1)
        val m = minutes.value
        var d = LocalDate.now()
        if ((m[d.toString()] ?: 0) < goal) d = d.minusDays(1)
        var c = 0
        while ((m[d.toString()] ?: 0) >= goal) {
            c++
            d = d.minusDays(1)
        }
        return c
    }

    fun bestStreak(): Int {
        val goal = settings.value.goalMin.coerceAtLeast(1)
        val days = minutes.value.filter { it.value >= goal }.keys.map { LocalDate.parse(it) }.sorted()
        var best = 0
        var cur = 0
        var prev: LocalDate? = null
        for (d in days) {
            cur = if (prev != null && prev.plusDays(1) == d) cur + 1 else 1
            if (cur > best) best = cur
            prev = d
        }
        return best
    }
}
