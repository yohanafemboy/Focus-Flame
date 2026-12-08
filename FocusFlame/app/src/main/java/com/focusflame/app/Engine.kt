package com.focusflame.app

import java.util.Calendar

/** Decide se un'app va bloccata in questo momento. */
object Engine {
    data class Verdict(
        val blocked: Boolean,
        val title: String = "",
        val detail: String = "",
        val until: Long = 0L,
        val color: Int = 0
    )

    private val OK = Verdict(false)

    /** usageToday(pkg) = millisecondi di utilizzo di oggi. */
    fun check(pkg: String, usageToday: (String) -> Long): Verdict {
        val now = System.currentTimeMillis()

        Store.session.value?.let { s ->
            if (s.endAt > now && pkg in s.apps) {
                return Verdict(true, "Sessione focus", "Non interrompibile", s.endAt)
            }
        }

        val cal = Calendar.getInstance()
        for (sc in Store.schedules.value) {
            if (!sc.enabled || pkg !in sc.apps || !sc.isActive(cal)) continue
            if (sc.dailyLimitMin > 0) {
                val used = sc.apps.sumOf { usageToday(it) }
                if (used < sc.dailyLimitMin * 60_000L) continue
                return Verdict(true, sc.name, "Limite giornaliero di ${sc.dailyLimitMin} min raggiunto", 0L, sc.color)
            }
            return Verdict(true, sc.name, "Blocco programmato", 0L, sc.color)
        }
        return OK
    }

    /** Vale come minuto di concentrazione se c'è una sessione o un blocco attivo. */
    fun anyActive(): Boolean {
        val now = System.currentTimeMillis()
        val s = Store.session.value
        if (s != null && s.endAt > now) return true
        val cal = Calendar.getInstance()
        return Store.schedules.value.any { it.enabled && it.apps.isNotEmpty() && it.isActive(cal) }
    }
}
