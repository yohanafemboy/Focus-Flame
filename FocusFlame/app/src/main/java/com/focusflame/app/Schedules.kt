package com.focusflame.app

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private fun daysSummary(s: Schedule): String {
    val all = DAY_ORDER.all { it in s.days }
    return when {
        all -> "Tutti i giorni"
        s.days.isEmpty() -> "Nessun giorno"
        else -> DAY_ORDER.filter { it in s.days }.joinToString(" ") { DAY_LABELS[DAY_ORDER.indexOf(it)] }
    }
}

@Composable
fun SchedulesScreen(modifier: Modifier, onEdit: (Schedule) -> Unit) {
    val ctx = LocalContext.current
    val list by Store.schedules.collectAsState()

    if (list.isEmpty()) {
        Column(
            modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("⏰", style = MaterialTheme.typography.displayLarge)
            Spacer(Modifier.height(12.dp))
            Text("Nessun blocco programmato", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Crea il primo blocco: scegli le app, i giorni e la fascia oraria. Puoi crearne quanti ne vuoi, ognuno con nome e colore.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(list, key = { it.id }) { s ->
            val active = s.enabled && s.isActive()
            Card(
                onClick = { onEdit(s) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Box(Modifier.width(10.dp).fillMaxHeight().background(Color(s.color)))
                    Column(Modifier.weight(1f).padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (active) Text("  ● ATTIVO", color = Color(s.color), style = MaterialTheme.typography.labelMedium)
                        }
                        Text(
                            "${fmtTime(s.startMin)} – ${fmtTime(s.endMin)}  ·  ${daysSummary(s)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            if (s.dailyLimitMin > 0) "Limite ${s.dailyLimitMin} min al giorno" else "Blocco totale",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        AppIconRow(s.apps)
                    }
                    Box(Modifier.padding(end = 12.dp).align(Alignment.CenterVertically)) {
                        Switch(
                            checked = s.enabled,
                            onCheckedChange = { on ->
                                if (!on && s.strict && s.enabled && s.isActive()) {
                                    Toast.makeText(ctx, "Blocco rigido in corso: non puoi disattivarlo ora", Toast.LENGTH_SHORT).show()
                                } else {
                                    Store.upsert(s.copy(enabled = on))
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeDialog(initial: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val st = rememberTimePickerState(initial / 60, initial % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onConfirm(st.hour * 60 + st.minute) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } },
        text = { TimePicker(state = st) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScheduleScreen(initial: Schedule, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val existing = Store.schedules.collectAsState().value.firstOrNull { it.id == initial.id }
    val isNew = existing == null
    val locked = existing != null && existing.strict && existing.enabled && existing.isActive()

    var name by remember { mutableStateOf(initial.name) }
    var color by remember { mutableStateOf(initial.color) }
    var apps by remember { mutableStateOf(initial.apps) }
    var days by remember { mutableStateOf(initial.days) }
    var start by remember { mutableStateOf(initial.startMin) }
    var end by remember { mutableStateOf(initial.endMin) }
    var limit by remember { mutableStateOf(initial.dailyLimitMin) }
    var strict by remember { mutableStateOf(initial.strict) }
    var picking by remember { mutableStateOf(false) }
    var timeFor by remember { mutableStateOf<String?>(null) } // "start" | "end"
    var confirmDelete by remember { mutableStateOf(false) }

    if (picking) {
        AppPicker(initial = apps, onDone = { apps = it; picking = false }, onCancel = { picking = false })
        return
    }

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) "Nuovo blocco" else "Modifica blocco") },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Indietro") }
                },
                actions = {
                    if (!isNew) {
                        IconButton(onClick = {
                            if (locked) toast("Blocco rigido in corso: non puoi eliminarlo ora") else confirmDelete = true
                        }) { Icon(Icons.Filled.Delete, "Elimina") }
                    }
                    TextButton(onClick = {
                        when {
                            locked -> toast("Blocco rigido in corso: non puoi modificarlo ora")
                            apps.isEmpty() -> toast("Scegli almeno un'app")
                            days.isEmpty() -> toast("Scegli almeno un giorno")
                            else -> {
                                Store.upsert(
                                    initial.copy(
                                        name = name.trim().ifEmpty { "Blocco" },
                                        color = color, apps = apps, days = days,
                                        startMin = start, endMin = end,
                                        dailyLimitMin = limit, strict = strict
                                    )
                                )
                                onClose()
                            }
                        }
                    }) { Text("Salva", fontWeight = FontWeight.Bold) }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (locked) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        "🔒 Questo blocco è rigido ed è attivo adesso: non si può modificare finché non finisce.",
                        Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true,
                label = { Text("Nome del blocco") }, modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Colore", style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SWATCHES.forEach { c ->
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .then(if (c == color) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { color = c }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("App da bloccare", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (apps.isEmpty()) "Scegli le app" else "${apps.size} app selezionate — modifica")
                }
                if (apps.isNotEmpty()) AppIconRow(apps, max = 8)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Giorni", style = MaterialTheme.typography.titleSmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    DAY_ORDER.forEachIndexed { i, d ->
                        FilterChip(
                            selected = d in days,
                            onClick = { days = if (d in days) days - d else days + d },
                            label = { Text(DAY_LABELS[i]) },
                            modifier = Modifier.width(44.dp),
                            shape = CircleShape
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Fascia oraria", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { timeFor = "start" }, modifier = Modifier.weight(1f)) { Text("Dalle ${fmtTime(start)}") }
                    OutlinedButton(onClick = { timeFor = "end" }, modifier = Modifier.weight(1f)) { Text("Alle ${fmtTime(end)}") }
                }
                Text(
                    when {
                        start == end -> "Inizio e fine uguali: il blocco vale per tutto il giorno."
                        start > end -> "La fascia attraversa la mezzanotte."
                        else -> " "
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Modalità", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = limit == 0, onClick = { limit = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Blocco totale") }
                    SegmentedButton(
                        selected = limit > 0, onClick = { if (limit == 0) limit = 30 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Limite giornaliero") }
                }
                if (limit > 0) {
                    Text("Le app restano usabili fino a $limit min al giorno (somma di tutte le app scelte), poi si bloccano nella fascia.")
                    Slider(
                        value = limit.toFloat(),
                        onValueChange = { limit = ((it / 5f).roundToInt() * 5).coerceIn(5, 240) },
                        valueRange = 5f..240f,
                        steps = 46
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Modalità rigida", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Mentre il blocco è attivo non puoi disattivarlo, modificarlo o eliminarlo.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = strict, onCheckedChange = { strict = it })
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    timeFor?.let { which ->
        TimeDialog(
            initial = if (which == "start") start else end,
            onDismiss = { timeFor = null },
            onConfirm = { v -> if (which == "start") start = v else end = v; timeFor = null }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminare il blocco?") },
            text = { Text("«${initial.name}» verrà rimosso.") },
            confirmButton = {
                TextButton(onClick = { Store.delete(initial.id); confirmDelete = false; onClose() }) { Text("Elimina") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annulla") } }
        )
    }
}
