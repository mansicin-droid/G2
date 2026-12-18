package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.data.GameSettings
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SunnyGold
import com.example.update.UpdateCheckResult

@Composable
fun SettingsDialog(
    settings: GameSettings,
    updateState: UpdateCheckResult,
    onToggleMusic: (Boolean) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleLowGraphics: (Boolean) -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .testTag("settings_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ayarlar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CosmicNavy
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Ayarları kapat"
                        )
                    }
                }

                SettingSwitchRow(
                    icon = Icons.Rounded.MusicNote,
                    title = "Müzik",
                    subtitle = "Neşeli oyun müziğini aç/kapat",
                    checked = settings.musicEnabled,
                    testTag = "toggle_music",
                    onCheckedChange = onToggleMusic
                )

                SettingSwitchRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Ses Efektleri",
                    subtitle = "Zıplama ve yıldız sesleri",
                    checked = settings.sfxEnabled,
                    testTag = "toggle_sfx",
                    onCheckedChange = onToggleSfx
                )

                SettingSwitchRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Titreşim",
                    subtitle = "Yıldız ve trambolin titreşimi",
                    checked = settings.vibrationEnabled,
                    testTag = "toggle_vibration",
                    onCheckedChange = onToggleVibration
                )

                SettingSwitchRow(
                    icon = Icons.Rounded.Speed,
                    title = "Düşük Grafik Ayarı",
                    subtitle = "Daha hafif efektlerle akıcı 60 FPS",
                    checked = settings.lowGraphics,
                    testTag = "toggle_low_graphics",
                    onCheckedChange = onToggleLowGraphics
                )

                SettingSwitchRow(
                    icon = Icons.Rounded.Autorenew,
                    title = "Otomatik Güncelleme Kontrolü",
                    subtitle = "Açılışta yeni sürüm varsa otomatik bildir",
                    checked = settings.autoUpdateEnabled,
                    testTag = "toggle_auto_update",
                    onCheckedChange = onToggleAutoUpdate
                )

                val statusLabel = when (updateState) {
                    UpdateCheckResult.Checking -> "Kontrol ediliyor..."
                    UpdateCheckResult.Offline -> "İnternet yok — çevrimdışı mod aktif"
                    UpdateCheckResult.UpToDate -> "Sürüm güncel (v${BuildConfig.VERSION_NAME})"
                    is UpdateCheckResult.UpdateAvailable -> "Yeni sürüm bulundu: ${updateState.versionTag}"
                    UpdateCheckResult.Error -> "Şu an kontrol edilemedi"
                    UpdateCheckResult.Idle -> "Sürüm: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                }

                if (updateState is UpdateCheckResult.UpdateAvailable) {
                    Button(
                        onClick = onOpenUpdateDialog,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunnyGold,
                            contentColor = CosmicNavy
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("open_available_update_button")
                    ) {
                        Icon(Icons.Rounded.NewReleases, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Yeni Sürüm Hazır (${updateState.versionTag}) • İndir / Aç",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                OutlinedButton(
                    onClick = onCheckUpdates,
                    enabled = updateState !is UpdateCheckResult.Checking,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("check_updates_button")
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = SkyHorizon)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Güncelleme: $statusLabel",
                        style = MaterialTheme.typography.bodyLarge,
                        color = CosmicNavy
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("settings_done_button")
                ) {
                    Text("Tamam", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (checked) SunnyGold.copy(alpha = 0.25f) else SkyHorizon.copy(alpha = 0.14f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CosmicNavy,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CosmicNavy
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
