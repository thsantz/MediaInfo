package br.com.mediainfo

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.com.mediainfo.overlay.OverlayService
import br.com.mediainfo.playback.PlaybackSessionStore
import br.com.mediainfo.playback.PlaybackSnapshot
import br.com.mediainfo.playback.TechnicalValue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val sessions by PlaybackSessionStore.sessions.collectAsState()
                MediaInfoHome(
                    sessions = sessions,
                    onOpenNotificationAccess = {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onEnableOverlay = {
                        if (Settings.canDrawOverlays(this)) {
                            startOverlay(expanded = false)
                        } else {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                            startActivity(intent)
                        }
                    },
                    onOpenSidePanel = {
                        if (Settings.canDrawOverlays(this)) {
                            startOverlay(expanded = true)
                        } else {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                            startActivity(intent)
                        }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Returning from Android's overlay permission screen starts the requested mode
        // only after the user explicitly taps the corresponding button again.
    }

    private fun startOverlay(expanded: Boolean) {
        val intent = Intent(this, OverlayService::class.java)
            .putExtra(OverlayService.EXTRA_EXPANDED, expanded)
        startService(intent)
    }
}

@Composable
private fun MediaInfoHome(
    sessions: List<PlaybackSnapshot>,
    onOpenNotificationAccess: () -> Unit,
    onEnableOverlay: () -> Unit,
    onOpenSidePanel: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("MEDIA INFO", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Monitor técnico de reprodução",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onOpenNotificationAccess, modifier = Modifier.fillMaxWidth()) {
                        Text("1 · Autorizar detecção de mídia")
                    }
                    Button(onClick = onEnableOverlay, modifier = Modifier.fillMaxWidth()) {
                        Text("2 · Abrir janela flutuante")
                    }
                    Button(onClick = onOpenSidePanel, modifier = Modifier.fillMaxWidth()) {
                        Text("3 · Abrir painel lateral")
                    }
                    Text(
                        "A janela flutuante exige a permissão Android “Exibir sobre outros apps”. " +
                            "A detecção exige acesso às notificações. Ambas são opcionais e controladas por você.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Sessões detectadas: ${sessions.size}", style = MaterialTheme.typography.titleSmall)
                }
            }

            if (sessions.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Aguardando reprodução", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Ative a detecção e inicie uma reprodução em um app que publique " +
                                    "uma sessão de mídia no Android. Alguns serviços podem não publicar sessões.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                items(sessions, key = { it.packageName }) { session ->
                    PlaybackSessionCard(session)
                }
            }
        }
    }
}

@Composable
private fun PlaybackSessionCard(session: PlaybackSnapshot) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(session.appLabel, style = MaterialTheme.typography.titleMedium)
            Text(session.playbackState, style = MaterialTheme.typography.labelLarge)
            TechnicalLine("Título", session.title)
            TechnicalLine("Artista", session.artist)
            TechnicalLine("Álbum", session.album)
            TechnicalLine("Duração", session.durationMs.asDuration())
            TechnicalLine("Posição", session.positionMs.asDuration())
            Text(
                session.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TechnicalLine(label: String, value: TechnicalValue<*>) {
    val rendered = value.value?.toString() ?: "Indisponível"
    val evidence = when (value.status.name) {
        "CONFIRMED" -> "confirmado"
        "ESTIMATED" -> "estimado"
        else -> "indisponível"
    }
    Text("$label: $rendered · $evidence", style = MaterialTheme.typography.bodyMedium)
}

private fun TechnicalValue<Long>.asDuration(): TechnicalValue<String> {
    val millis = value ?: return TechnicalValue(null, status, source)
    val totalSeconds = millis / 1_000
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    val formatted = if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
    return TechnicalValue(formatted, status, source)
}
