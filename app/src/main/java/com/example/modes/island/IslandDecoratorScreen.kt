package com.example.modes.island

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEffect
import com.example.data.GameSettings
import com.example.data.IslandDecorType
import com.example.ui.ExplorerAvatarBadge
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SunnyGold

@Composable
fun IslandDecoratorScreen(
    settings: GameSettings,
    onPlaySound: (SoundEffect) -> Unit,
    onSaveDecorSlots: (Map<Int, IslandDecorType>) -> Unit,
    onDecorPlacedForQuest: () -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler { onExitToMenu() }

    val placedSlots = settings.islandDecorSlots
    var selectedSlot by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF9ED7FF), SkyLight, Color(0xFFDDF7E8)))
            )
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left: Interactive Sky Island Canvas + 6 Decor Slots + Player Avatar
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = CosmicNavy) {
                        IconButton(onClick = onExitToMenu, modifier = Modifier.testTag("island_home_button")) {
                            Icon(Icons.Rounded.Home, contentDescription = "Ana Menü", tint = Color.White)
                        }
                    }
                    Surface(shape = RoundedCornerShape(20.dp), color = CosmicNavy) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(22.dp))
                            Text(
                                text = "${settings.totalStars} Kazanılan Yıldız",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF5DC4FF), Color(0xFFA8E4FF))))
                ) {
                    // Floating Island Artwork
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height

                        // Rocky island underside
                        drawOval(
                            color = Color(0xFF8C6244),
                            topLeft = Offset(w * 0.14f, h * 0.44f),
                            size = Size(w * 0.72f, h * 0.46f)
                        )
                        // Lush green grass cap
                        drawRoundRect(
                            color = EmeraldGrass,
                            topLeft = Offset(w * 0.08f, h * 0.34f),
                            size = Size(w * 0.84f, h * 0.36f),
                            cornerRadius = CornerRadius(90f, 90f)
                        )
                        drawRoundRect(
                            color = Color(0xFF6AE07A),
                            topLeft = Offset(w * 0.13f, h * 0.36f),
                            size = Size(w * 0.74f, h * 0.22f),
                            cornerRadius = CornerRadius(70f, 70f)
                        )
                    }

                    // 2x3 Decorative Slot Grid positioned over the meadow
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Spacer(modifier = Modifier.height(22.dp))
                        for (row in 0 until 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                for (col in 0 until 3) {
                                    val slotIdx = row * 3 + col
                                    val decor = placedSlots[slotIdx]
                                    val isSelected = selectedSlot == slotIdx
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) SunnyGold else Color.White.copy(alpha = 0.88f),
                                        shadowElevation = 5.dp,
                                        modifier = Modifier
                                            .size(68.dp)
                                            .border(
                                                width = if (isSelected) 3.dp else 1.5.dp,
                                                color = if (isSelected) CosmicNavy else Color.White,
                                                shape = CircleShape
                                            )
                                            .testTag("island_slot_$slotIdx")
                                            .clickable {
                                                selectedSlot = slotIdx
                                                onPlaySound(SoundEffect.BUTTON)
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Text(
                                                text = decor?.emoji ?: "➕",
                                                fontSize = 30.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Explorer & Pet standing on bottom-left corner of the island
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExplorerAvatarBadge(settings = settings, size = 56.dp)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CosmicNavy.copy(alpha = 0.82f)
                        ) {
                            Text(
                                text = "${settings.character.displayName}'nın Adası",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Right: Decoration Catalog (zero IAP, star unlocks only)
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Ada Süsleri", style = MaterialTheme.typography.headlineMedium, color = CosmicNavy)
                            Text(
                                text = "Seçili Alan: #${selectedSlot + 1} • Yıldızlarınla aç!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SkyHorizon
                            )
                        }
                        if (placedSlots.containsKey(selectedSlot)) {
                            IconButton(
                                onClick = {
                                    val next = placedSlots.toMutableMap().apply { remove(selectedSlot) }
                                    onSaveDecorSlots(next)
                                    onPlaySound(SoundEffect.BUTTON)
                                },
                                modifier = Modifier.testTag("island_clear_slot_button")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Alanı Boşalt", tint = CosmicNavy)
                            }
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(IslandDecorType.entries) { item ->
                            val unlocked = settings.totalStars >= item.costStars
                            val placedHere = placedSlots[selectedSlot] == item
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = when {
                                    placedHere -> EmeraldGrass.copy(alpha = 0.18f)
                                    unlocked -> Color(0xFFF3F8FF)
                                    else -> Color(0xFFF2F2F6)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("decor_item_${item.id}")
                                    .clickable(enabled = unlocked) {
                                        val next = placedSlots.toMutableMap()
                                        next[selectedSlot] = item
                                        onSaveDecorSlots(next)
                                        onPlaySound(SoundEffect.BIG_STAR)
                                        onDecorPlacedForQuest()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(item.emoji, fontSize = 26.sp)
                                        Column {
                                            Text(item.displayName, style = MaterialTheme.typography.titleMedium, color = CosmicNavy)
                                            Text(
                                                text = if (item.costStars == 0) "Başlangıç Hediyesi" else "${item.costStars} ⭐ ile Açılır",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (unlocked) EmeraldGrass else Color(0xFF7B859A)
                                            )
                                        }
                                    }

                                    if (!unlocked) {
                                        Icon(Icons.Rounded.Lock, contentDescription = "Kilitli", tint = Color(0xFF7B859A))
                                    } else if (placedHere) {
                                        Text("Yerleşti ✓", style = MaterialTheme.typography.titleMedium, color = EmeraldGrass)
                                    } else {
                                        Text("Koy", style = MaterialTheme.typography.titleMedium, color = SkyHorizon)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
