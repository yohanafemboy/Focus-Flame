package com.focusflame.app

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private fun fmtClock(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    else "%02d:%02d".format(s / 60, s % 60)
}

@Composable
fun FocusScreen(modifier: Modifier, onOpenSettings: () -> Unit) {
    val ctx = LocalContext.current
    val session by Store.session.collectAsState()
    val perms = PermHolder.state

    var apps by remember { mutableStateOf<List<String>>(emptyList()) }
    var minutes by remember { mutableStateOf(30) }
    var picking by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }

    // 1) selettore app (si sceglie PRIMA di tutto)
    if (picking) {
        AppPicker(initial = apps, onDone = { apps = it; picking = false }, onCancel = { picking = false })
        return
    }

    val s = session
    if (s != null) {
        // ---- sessione in corso: nessun pulsante per interromperla ----
        val now by produceState(System.currentTimeMillis()) {
            while (true) {
                value = System.currentTimeMillis()
                delay(1000)
            }
        }
        val remaining = s.endAt - now
        LaunchedEffect(remaining <= 0) {
            if (remaining <= 0) Store.expireSession()
        }
        val total = (s.endAt - s.startedAt).coerceAtLeast(1)
        Column(
            modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Sessione focus in corso", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { (1f - remaining.toFloat() / total).coerceIn(0f, 1f) },
                    modifier = Modifier.size(240.dp),
                    strokeWidth = 12.dp
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Flame(40.sp, active = true)
                    Text(fmtClock(remaining), fontSize = 44.sp, fontWeight = FontWeight.Light)
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "🔒 Non interrompibile. Le ${s.apps.size} app scelte restano bloccate fino alla fine.",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            AppIconRow(s.apps, max = 8)
        }
        return
    }

    // ---- configurazione nuova sessione ----
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Blocca ora", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Scegli le app", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (apps.isEmpty()) "Seleziona le app da bloccare" else "${apps.size} app selezionate — modifica")
                }
                if (apps.isNotEmpty()) AppIconRow(apps, max = 8)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("2. Per quanto tempo?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60, 120).forEach { m ->
                        FilterChip(
                            selected = minutes == m,
                            onClick = { minutes = m },
                            label = { Text(if (m >= 60) "${m / 60} h" else "$m min") }
                        )
                    }
                }
                Text(
                    if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min" else "$minutes min",
                    style = MaterialTheme.typography.headlineSmall
                )
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = ((it / 5f).roundToInt() * 5).coerceIn(5, 480) },
                    valueRange = 5f..480f
                )
            }
        }

        if (!perms.core) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Prima concedi i permessi necessari.", color = MaterialTheme.colorScheme.onErrorContainer)
                    TextButton(onClick = onOpenSettings) { Text("Apri impostazioni") }
                }
            }
        }

        Button(
            onClick = { confirm = true },
            enabled = apps.isNotEmpty() && perms.core,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text("Avvia blocco 🔒", fontSize = 18.sp) }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Avviare il blocco?") },
            text = {
                Text("Per $minutes minuti le ${apps.size} app scelte saranno bloccate e non potrai interrompere la sessione prima della fine.")
            },
            confirmButton = {
                TextButton(onClick = {
                    Store.startSession(apps, minutes)
                    ContextCompat.startForegroundService(ctx, Intent(ctx, MonitorService::class.java))
                    confirm = false
                }) { Text("Avvia") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Annulla") } }
        )
    }
}
