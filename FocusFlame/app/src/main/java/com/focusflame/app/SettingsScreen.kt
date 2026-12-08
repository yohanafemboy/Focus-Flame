package com.focusflame.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(modifier: Modifier) {
    val ctx = LocalContext.current
    val st by Store.settings.collectAsState()
    val perms = PermHolder.state
    val canDynamic = Build.VERSION.SDK_INT >= 31

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        PermHolder.refresh(ctx)
    }

    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("Impostazioni", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        // ---- aspetto ----
        Section("Aspetto") {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Sistema", "Chiaro", "Scuro").forEachIndexed { i, l ->
                    SegmentedButton(
                        selected = st.themeMode == i,
                        onClick = { Store.updateSettings { it.copy(themeMode = i) } },
                        shape = SegmentedButtonDefaults.itemShape(i, 3)
                    ) { Text(l) }
                }
            }
            if (canDynamic) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Colori dinamici (Material You)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Usa i colori dello sfondo del telefono.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = st.dynamic, onCheckedChange = { v -> Store.updateSettings { it.copy(dynamic = v) } })
                }
            }
            if (!canDynamic || !st.dynamic) {
                Text("Colore del tema", style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SWATCHES.forEach { c ->
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .then(if (c == st.seed) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { Store.updateSettings { it.copy(seed = c) } }
                        )
                    }
                }
                val hsl = FloatArray(3).also { ColorUtils.colorToHSL(st.seed, it) }
                Text("Tonalità personalizzata", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = hsl[0],
                    onValueChange = { h ->
                        val c = ColorUtils.HSLToColor(floatArrayOf(h, 0.6f, 0.5f))
                        Store.updateSettings { it.copy(seed = c) }
                    },
                    valueRange = 0f..360f
                )
            }
        }

        // ---- obiettivo serie ----
        Section("Serie 🔥") {
            Text(
                "Minuti di concentrazione al giorno per tenere accesa la fiamma: ${st.goalMin} min",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Contano i minuti in cui è attiva una sessione \"Blocca ora\" o un blocco programmato.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Slider(
                value = st.goalMin.toFloat(),
                onValueChange = { v -> Store.updateSettings { it.copy(goalMin = ((v / 5f).roundToInt() * 5).coerceIn(5, 240)) } },
                valueRange = 5f..240f
            )
        }

        // ---- permessi ----
        Section("Permessi") {
            PermRow(
                "Accesso ai dati di utilizzo", "Serve per sapere quale app è aperta e per le statistiche.",
                perms.usage, "Concedi"
            ) { ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            PermRow(
                "Mostra sopra altre app", "Serve per coprire l'app bloccata con la schermata di blocco.",
                perms.overlay, "Concedi"
            ) {
                ctx.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            if (Build.VERSION.SDK_INT >= 33) {
                PermRow("Notifiche", "Per l'avviso di protezione attiva e di sessione completata.", perms.notif, "Concedi") {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            PermRow(
                "Nessuna ottimizzazione batteria", "Consigliato: evita che il sistema fermi il servizio di blocco.",
                perms.battery, "Escludi"
            ) {
                ctx.startActivity(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }

        Text(
            "🔒 Tutto resta sul tuo telefono: nessun account, nessuna rete, nessun dato inviato.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun PermRow(title: String, desc: String, granted: Boolean, action: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text((if (granted) "✅ " else "⚠️ ") + title, style = MaterialTheme.typography.titleSmall)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!granted) TextButton(onClick = onClick) { Text(action) }
    }
}
