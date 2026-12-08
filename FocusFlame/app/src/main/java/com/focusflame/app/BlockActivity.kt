package com.focusflame.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

data class BlockData(
    val pkg: String = "",
    val title: String = "",
    val detail: String = "",
    val until: Long = 0L,
    val color: Int = 0
)

/** Schermata che copre l'app bloccata. */
class BlockActivity : ComponentActivity() {
    private var data by mutableStateOf(BlockData())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        data = read(intent)
        setContent {
            FocusTheme {
                BackHandler { goHome() }
                BlockScreen(data, onHome = ::goHome)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        data = read(intent)
    }

    private fun read(i: Intent) = BlockData(
        pkg = i.getStringExtra(EXTRA_PKG).orEmpty(),
        title = i.getStringExtra(EXTRA_TITLE).orEmpty(),
        detail = i.getStringExtra(EXTRA_DETAIL).orEmpty(),
        until = i.getLongExtra(EXTRA_UNTIL, 0L),
        color = i.getIntExtra(EXTRA_COLOR, 0)
    )

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    companion object {
        const val EXTRA_PKG = "pkg"
        const val EXTRA_TITLE = "title"
        const val EXTRA_DETAIL = "detail"
        const val EXTRA_UNTIL = "until"
        const val EXTRA_COLOR = "color"
    }
}

@Composable
private fun BlockScreen(d: BlockData, onHome: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val appName = if (d.pkg.isEmpty()) "L'app" else UsageRepo.label(ctx, d.pkg)
    val accent = if (d.color != 0) Color(d.color) else MaterialTheme.colorScheme.primary
    val streak = Store.streak()

    val remaining by produceState(0L, d.until) {
        while (true) {
            value = if (d.until > 0) (d.until - System.currentTimeMillis()).coerceAtLeast(0) else 0L
            delay(1000)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Flame(72.sp, active = true)
        Spacer(Modifier.height(16.dp))
        Text(
            "$appName è bloccata",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            d.title,
            style = MaterialTheme.typography.titleLarge,
            color = accent,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        if (d.detail.isNotEmpty()) {
            Text(
                d.detail,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        if (d.until > 0) {
            Spacer(Modifier.height(20.dp))
            val s = remaining / 1000
            val t = if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
            else "%02d:%02d".format(s / 60, s % 60)
            Text(t, fontSize = 48.sp, fontWeight = FontWeight.Light, color = accent)
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (streak > 0) "Serie attuale: $streak giorni 🔥 — non spezzarla!" else "Resta concentrato, ce la puoi fare!",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        Button(onClick = onHome) { Text("Torna alla home") }
    }
}
