package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GameModeId
import com.example.data.GameSettings
import com.example.game3d.AdventureLevels
import com.example.modes.flight.FlightSectors
import com.example.modes.marble.MarbleCourses
import com.example.modes.race.RaceCourses
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SunnyGold

private data class LevelChoiceInfo(
    val index: Int,
    val title: String,
    val subtitle: String,
    val badgeColor: Color
)

@Composable
fun LevelSelectDialog(
    mode: GameModeId,
    settings: GameSettings,
    onSelectLevel: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val choices: List<LevelChoiceInfo> = when (mode) {
        GameModeId.ADVENTURE -> AdventureLevels.all.mapIndexed { idx, spec ->
            val colors = listOf(Color(0xFF1CB85C), Color(0xFF129AE0), Color(0xFF7B4EFF))
            LevelChoiceInfo(spec.id, "Bölüm ${spec.id}: ${spec.title}", spec.subtitle, colors[idx % colors.size])
        }
        GameModeId.RACE -> RaceCourses.all.mapIndexed { idx, spec ->
            val colors = listOf(Color(0xFF18A6E8), Color(0xFFFF6D3B), Color(0xFF7348F5))
            LevelChoiceInfo(spec.id, "Etap ${spec.id}: ${spec.title}", spec.subtitle, colors[idx % colors.size])
        }
        GameModeId.FLIGHT -> FlightSectors.all.mapIndexed { idx, spec ->
            val colors = listOf(Color(0xFF0099DB), Color(0xFFE68A1E), Color(0xFF8C42F5))
            LevelChoiceInfo(spec.id, "Sektör ${spec.id}: ${spec.title}", spec.subtitle, colors[idx % colors.size])
        }
        GameModeId.MARBLE -> MarbleCourses.all.mapIndexed { idx, spec ->
            val colors = listOf(Color(0xFF00A8E8), Color(0xFFEC4899), Color(0xFF6B4EFF))
            LevelChoiceInfo(spec.id, "Parkur ${spec.id}: ${spec.title}", spec.subtitle, colors[idx % colors.size])
        }
        else -> emptyList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicNavy.copy(alpha = 0.68f))
            .clickable { onDismiss() }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .testTag("level_select_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = mode.accentColor
                            ) {
                                Text(
                                    text = "3D OYUN",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = CosmicNavy,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Oynamak istediğin bölümü seç (${settings.totalModeStars(mode)}/9 ⭐)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("level_select_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = CosmicNavy)
                    }
                }

                choices.forEach { ch ->
                    val earned = settings.levelStars(mode, ch.index)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFFF6FAFF),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, ch.badgeColor.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                            .clickable { onSelectLevel(ch.index) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(ch.badgeColor, ch.badgeColor.copy(alpha = 0.72f))
                                        ),
                                        RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${ch.index}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CosmicNavy,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = ch.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    repeat(3) { starIdx ->
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = if (starIdx < earned) SunnyGold else Color(0xFFD5E1EE),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Button(
                                onClick = { onSelectLevel(ch.index) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("level_play_${ch.index}")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Oyna")
                            }
                        }
                    }
                }
            }
        }
    }
}
