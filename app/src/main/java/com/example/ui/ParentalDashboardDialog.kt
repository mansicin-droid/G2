package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.GameSettings
import com.example.social.ChatMessage
import com.example.social.ChatThread
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentalDashboardDialog(
    settings: GameSettings,
    isSignedIn: Boolean,
    chatThreads: List<ChatThread>,
    selectedAuditMessages: List<ChatMessage>,
    selectedAuditThread: ChatThread?,
    onSelectAuditThread: (ChatThread) -> Unit,
    onToggleOnline: (Boolean) -> Unit,
    onToggleFreeChat: (Boolean) -> Unit,
    onSetDailyLimit: (Int) -> Unit,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmDeleteVisible by remember { mutableStateOf(false) }
    var showHistorySection by remember { mutableStateOf(false) }
    val limitOptions = listOf(0, 15, 30, 45, 60)

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .testTag("parental_dashboard_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = SkyHorizon)
                    Column {
                        Text(
                            text = "Ebeveyn Kontrolü ve Güvenlik",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CosmicNavy
                        )
                        Text(
                            text = "Reklam ve satın alma yoktur. Kişisel veri saklanmaz.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                // Online toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = EmeraldGrass)
                        Column {
                            Text("Online Oyun Modu", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Hızlı eşleşme ve arkadaşla takım oyununu açar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = settings.onlineEnabled,
                        onCheckedChange = onToggleOnline,
                        modifier = Modifier.testTag("parent_online_switch")
                    )
                }

                // Free chat toggle (disabled by default)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Forum, contentDescription = null, tint = BerryPurple)
                        Column {
                            Text("Serbest Yazı Sohbeti", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Varsayılan kapalıdır. Yalnızca onaylı arkadaşlarla, küfür/link/numara filtreli çalışır.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = settings.freeChatEnabled,
                        onCheckedChange = onToggleFreeChat,
                        modifier = Modifier.testTag("parent_free_chat_switch")
                    )
                }

                // Daily playtime limit
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = SkyHorizon)
                        Text(
                            text = "Günlük Oyun Süresi Sınırı (Bugün: ${settings.usedSecondsToday / 60} dk)",
                            style = MaterialTheme.typography.titleMedium,
                            color = CosmicNavy
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        limitOptions.forEach { mins ->
                            FilterChip(
                                selected = settings.dailyLimitMinutes == mins,
                                onClick = { onSetDailyLimit(mins) },
                                label = {
                                    Text(if (mins == 0) "Sınırsız" else "$mins dk")
                                },
                                modifier = Modifier.testTag("limit_chip_$mins")
                            )
                        }
                    }
                }

                // Parent Chat History Viewer
                if (isSignedIn) {
                    OutlinedButton(
                        onClick = { showHistorySection = !showHistorySection },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("parent_chat_history_toggle")
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (showHistorySection) "Sohbet Geçmişini Gizle" else "Sohbet Geçmişini Gör (${chatThreads.size})")
                    }

                    if (showHistorySection) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SkyHorizon.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (chatThreads.isEmpty()) {
                                    Text(
                                        text = "Henüz kayıtlı arkadaş sohbeti yok.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                } else {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        chatThreads.forEach { thread ->
                                            FilterChip(
                                                selected = selectedAuditThread?.id == thread.id,
                                                onClick = { onSelectAuditThread(thread) },
                                                label = { Text("${thread.uid1Name} ↔ ${thread.uid2Name}") }
                                            )
                                        }
                                    }
                                    val fmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                                    if (selectedAuditThread != null) {
                                        if (selectedAuditMessages.isEmpty()) {
                                            Text("Bu sohbette henüz mesaj yok.", style = MaterialTheme.typography.bodyMedium)
                                        } else {
                                            selectedAuditMessages.takeLast(20).forEach { msg ->
                                                val timeText = msg.createdAt?.toDate()?.let { fmt.format(it) } ?: "--:--"
                                                val kind = if (msg.messageType == "preset") "Hazır" else "Serbest"
                                                Text(
                                                    text = "[$timeText • $kind] ${msg.senderNickname}: ${msg.body}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = CosmicNavy
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Sign out & Data deletion
                if (isSignedIn) {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("parent_sign_out_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Google Oturumunu Kapat")
                    }
                }

                if (!confirmDeleteVisible) {
                    OutlinedButton(
                        onClick = { confirmDeleteVisible = true },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("parent_delete_data_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = CoralAction)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tüm Verileri Sil", color = CoralAction)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CoralAction.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Emin misiniz? Arkadaşlar, sohbet geçmişi, yıldızlar ve bulut profili kalıcı olarak silinir.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CosmicNavy
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { confirmDeleteVisible = false },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Vazgeç")
                                }
                                Button(
                                    onClick = {
                                        confirmDeleteVisible = false
                                        onDeleteAllData()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralAction),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("confirm_delete_all_data")
                                ) {
                                    Text("Evet, Sil", color = Color.White)
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = SkyHorizon),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("parent_dashboard_close")
                ) {
                    Text("Kapat", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
