package com.focusflame.app

import java.util.Calendar
import java.util.UUID

/** Un blocco programmato: app, giorni, fascia oraria, nome e colore. */
data class Schedule(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Nuovo blocco",
    val color: Int = 0xFF6750A4.toInt(),
    val apps: List<String> = emptyList(),
    val days: List<Int> = listOf(
        Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
        Calendar.THURSDAY, Calendar.FRIDAY
    ),
    val startMin: Int = 9 * 60,
    val endMin: Int = 17 * 60,
    val enabled: Boolean = true,
    /** 0 = blocco totale nella fascia; >0 = le app si sbloccano finché non superi questo limite giornaliero. */
    val dailyLimitMin: Int = 0,
    /** Se true, mentre il blocco è attivo non si può disattivare, modificare o eliminare. */
    val strict: Boolean = false
) {
    fun isActive(now: Calendar = Calendar.getInstance()): Boolean {
        val dow = now.get(Calendar.DAY_OF_WEEK)
        val m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val prev = if (dow == Calendar.SUNDAY) Calendar.SATURDAY else dow - 1
        return when {
            startMin == endMin -> dow in days // tutto il giorno
            startMin < endMin -> dow in days && m >= startMin && m < endMin
            else -> (dow in days && m >= startMin) || (prev in days && m < endMin) // oltre mezzanotte
        }
    }
}

/** Sessione "Blocca ora": non interrompibile fino a endAt. */
data class FocusSession(
    val startedAt: Long,
    val endAt: Long,
    val apps: List<String>
)

data class AppSettings(
    /** 0 = sistema, 1 = chiaro, 2 = scuro */
    val themeMode: Int = 0,
    val dynamic: Boolean = true,
    val seed: Int = 0xFF6750A4.toInt(),
    /** Minuti di concentrazione al giorno per mantenere la serie. */
    val goalMin: Int = 30
)

data class AppInfo(val pkg: String, val label: String)
