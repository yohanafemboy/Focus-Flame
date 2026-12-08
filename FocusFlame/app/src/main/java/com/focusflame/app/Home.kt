package com.focusflame.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeScreen(modifier: Modifier, onOpenSettings: () -> Unit) {
    val ctx = LocalContext.current
    val minutes by Store.minutes.collectAsState()
    val settings by Store.settings.collectAsState()
    val schedules by Store.schedules.collectAsState()
    val session by Store.session.collectAsState()
    val perms = PermHolder.state

    var top by remember { mutableStateOf<Pair<Long, List<Pair<String, Long>>>?>(null) }
    LaunchedEffect(perms.usage) {
        if (perms.usage) {
            while (true) {
                top = withContext(Dispatchers.IO) { UsageRepo.todayTop(ctx) }
                delay(15_000)
            }
        }
    }

    val goal = settings.goalMin.coerceAtLeast(1)
    val streak = remember(minutes, goal) { Store.streak() }
    val best = remember(minutes, goal) { Store.bestStreak() }
    val today = minutes[Store.todayKey()] ?: 0
    val reached = today >= goal

    LazyColumn(
        modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---- serie ----
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Flame(64.sp, active = streak > 0 || reached)
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                "$streak",
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                if (streak == 1) "giorno di fila" else "giorni di fila",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { (today.toFloat() / goal).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(10.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (reached) "Obiettivo di oggi raggiunto ✅  ($today min)"
                        else "Oggi: $today / $goal min di concentrazione",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Record: $best ${if (best == 1) "giorno" else "giorni"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // ---- permessi mancanti ----
        if (!perms.core) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Mancano dei permessi",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            "Per bloccare le app servono l'accesso ai dati di utilizzo e la visualizzazione sopra le altre app.",
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = onOpenSettings) { Text("Configura ora") }
                    }
                }
            }
        }

        // ---- stato attuale ----
        item {
            val activeNow = schedules.filter { it.enabled && it.isActive() }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Adesso", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    val s = session
                    if (s != null) {
                        val c = Calendar.getInstance().apply { timeInMillis = s.endAt }
                        Text(
                            "🔒 Sessione focus attiva fino alle " +
                                String.format(Locale.getDefault(), "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
                        )
                    }
                    if (activeNow.isEmpty() && s == null) {
                        Text("Nessun blocco attivo.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    activeNow.forEach {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            Box(
                                Modifier
                                    .width(10.dp).height(10.dp)
                                    .background(androidx.compose.ui.graphics.Color(it.color), RoundedCornerShape(50))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("${it.name}  ·  ${fmtTime(it.startMin)}–${fmtTime(it.endMin)}")
                        }
                    }
                }
            }
        }

        // ---- tempo di utilizzo ----
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Tempo di utilizzo oggi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val t = top
                    if (!perms.usage) {
                        Text("Concedi l'accesso ai dati di utilizzo per vedere le statistiche.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (t == null) {
                        Text("Caricamento…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text(fmtDur(t.first), fontSize = 36.sp, fontWeight = FontWeight.Light)
                        val maxV = (t.second.firstOrNull()?.second ?: 1L).coerceAtLeast(1L)
                        t.second.forEach { (pkg, ms) ->
                            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                AppIcon(pkg, 32.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Row {
                                        Text(UsageRepo.label(ctx, pkg), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                        Text(fmtDur(ms), style = MaterialTheme.typography.bodyMedium)
                                    }
                                    LinearProgressIndicator(
                                        progress = { ms.toFloat() / maxV },
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---- ultimi 7 giorni ----
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Concentrazione ultimi 7 giorni", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    val days = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
                    val values = days.map { minutes[it.toString()] ?: 0 }
                    val maxV = maxOf(values.maxOrNull() ?: 0, goal).toFloat()
                    Row(
                        Modifier.fillMaxWidth().height(110.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        days.forEachIndexed { i, d ->
                            val v = values[i]
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$v", style = MaterialTheme.typography.labelSmall)
                                Box(
                                    Modifier
                                        .width(26.dp)
                                        .height((70f * v / maxV).coerceAtLeast(3f).dp)
                                        .background(
                                            if (v >= goal) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.secondaryContainer,
                                            RoundedCornerShape(6.dp)
                                        )
                                )
                                Text(
                                    DAY_LABELS[DAY_ORDER.indexOf(
                                        when (d.dayOfWeek.value) { 7 -> Calendar.SUNDAY; else -> d.dayOfWeek.value + 1 }
                                    ).coerceAtLeast(0)],
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
