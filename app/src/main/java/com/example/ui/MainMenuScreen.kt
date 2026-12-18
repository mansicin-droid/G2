package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.SportsMma
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyQuestCatalog
import com.example.data.GameModeId
import com.example.data.GameSettings
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SunnyGold
import com.example.update.UpdateCheckResult

@Composable
fun MainMenuScreen(
    settings: GameSettings,
    updateState: UpdateCheckResult,
    menuBanner: String?,
    onSelectMode: (GameModeId) -> Unit,
    onOpenCharacterStudio: () -> Unit,
    onOpenOnlineHub: () -> Unit,
    onOpenParentalControls: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onDismissBanner: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFBCE3FF), SkyLight, Color(0xFFE5F9EC))
                )
            )
            .safeDrawingPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val isWide = maxWidth >= 560.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1060.dp)
                        .fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.88f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroArtCard(
                            totalStars = settings.totalStars,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        ExplorerProfileStripCard(
                            settings = settings,
                            onEditProfile = onOpenCharacterStudio
                        )
                    }

                    MenuModesAndActionsColumn(
                        settings = settings,
                        updateState = updateState,
                        menuBanner = menuBanner,
                        onSelectMode = onSelectMode,
                        onOpenOnlineHub = onOpenOnlineHub,
                        onOpenParentalControls = onOpenParentalControls,
                        onOpenTutorial = onOpenTutorial,
                        onOpenSettings = onOpenSettings,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onDismissBanner = onDismissBanner,
                        modifier = Modifier
                            .weight(1.12f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HeroArtCard(
                        totalStars = settings.totalStars,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                    ExplorerProfileStripCard(
                        settings = settings,
                        onEditProfile = onOpenCharacterStudio
                    )
                    MenuModesAndActionsColumn(
                        settings = settings,
                        updateState = updateState,
                        menuBanner = menuBanner,
                        onSelectMode = onSelectMode,
                        onOpenOnlineHub = onOpenOnlineHub,
                        onOpenParentalControls = onOpenParentalControls,
                        onOpenTutorial = onOpenTutorial,
                        onOpenSettings = onOpenSettings,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onDismissBanner = onDismissBanner,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroArtCard(
    totalStars: Int,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = modifier.border(2.5.dp, Color.White.copy(alpha = 0.80f), RoundedCornerShape(26.dp))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_kids_banner_1797603437447),
                contentDescription = stringResource(id = R.string.hero_banner_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, CosmicNavy.copy(alpha = 0.78f))
                        )
                    )
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicNavy.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = SunnyGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "$totalStars Toplam Yıldız",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Text(
                    text = stringResource(id = R.string.menu_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD9EEFF)
                )
            }
        }
    }
}

@Composable
private fun ExplorerProfileStripCard(
    settings: GameSettings,
    onEditProfile: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("explorer_studio_card")
            .clickable { onEditProfile() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                ExplorerAvatarBadge(settings = settings, size = 54.dp)
                Column {
                    Text(
                        text = "${settings.character.skillEmoji} ${settings.character.displayName} • ${settings.pet.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = CosmicNavy
                    )
                    Text(
                        text = "Özel Yetenek: ${settings.character.skillName} • ${settings.outfit.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onEditProfile,
                colors = ButtonDefaults.buttonColors(containerColor = SkyHorizon),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("open_character_studio_button")
            ) {
                Icon(Icons.Rounded.Face, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Kâşifi Seç")
            }
        }
    }
}

@Composable
private fun MenuModesAndActionsColumn(
    settings: GameSettings,
    updateState: UpdateCheckResult,
    menuBanner: String?,
    onSelectMode: (GameModeId) -> Unit,
    onOpenOnlineHub: () -> Unit,
    onOpenParentalControls: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quest = DailyQuestCatalog.questForDate(settings.usageDateIso.ifBlank { "2026-12-16" })
    val questDone = settings.isDailyQuestCompletedToday

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (menuBanner != null) {
            Button(
                onClick = onDismissBanner,
                colors = ButtonDefaults.buttonColors(containerColor = CosmicNavy, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(menuBanner, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (updateState is UpdateCheckResult.UpdateAvailable) {
            Button(
                onClick = onOpenUpdateDialog,
                colors = ButtonDefaults.buttonColors(containerColor = SunnyGold, contentColor = CosmicNavy),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("menu_update_banner")
            ) {
                Icon(Icons.Rounded.NewReleases, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Yeni Sürüm Hazır: ${updateState.versionTag}", style = MaterialTheme.typography.titleMedium)
            }
        }

        // Optional Daily Quest Card (No penalty if missed!)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (questDone) EmeraldGrass.copy(alpha = 0.16f) else SunnyGold.copy(alpha = 0.22f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_quest_card")
                .clickable { onSelectMode(quest.targetMode) }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (questDone) Icons.Rounded.CheckCircle else Icons.Rounded.TaskAlt,
                        contentDescription = null,
                        tint = if (questDone) EmeraldGrass else CosmicNavy,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = if (questDone) "Günlük Görev Tamamlandı! (+${quest.rewardStars} ⭐)" else quest.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = CosmicNavy
                        )
                        Text(
                            text = "Tamamen isteğe bağlı • Kaçırınca ceza yok!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!questDone) {
                    Text("+${quest.rewardStars} ⭐", style = MaterialTheme.typography.titleMedium, color = CosmicNavy)
                }
            }
        }

        // Modular 8 Game Modes Grid (4 3D Games + 4 Mini-Games in 2 columns x 4 rows)
        val modes = GameModeId.entries
        for (rowIdx in modes.indices step 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (colIdx in 0 until 2) {
                    val idx = rowIdx + colIdx
                    if (idx < modes.size) {
                        val mode = modes[idx]
                        ModeTileCard(
                            mode = mode,
                            stars = if (mode == GameModeId.ISLAND) null else settings.totalModeStars(mode),
                            maxStars = settings.maxPossibleModeStars(mode),
                            decorCount = if (mode == GameModeId.ISLAND) settings.islandDecorSlots.size else 0,
                            onClick = { onSelectMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Social & Utility Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onOpenOnlineHub,
                colors = ButtonDefaults.buttonColors(containerColor = BerryPurple),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .height(52.dp)
                    .testTag("online_friends_button")
            ) {
                Icon(Icons.Rounded.Group, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (settings.onlineEnabled) "Arkadaşlar" else "Online (Ebeveyn)", style = MaterialTheme.typography.titleMedium)
            }

            OutlinedButton(
                onClick = onOpenTutorial,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(0.85f).height(52.dp).testTag("tutorial_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "Öğretici", tint = SkyHorizon)
                Spacer(Modifier.width(4.dp))
                Text("Nasıl?", color = CosmicNavy)
            }

            OutlinedButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(0.85f).height(52.dp).testTag("settings_button")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Ayarlar", tint = CosmicNavy)
                Spacer(Modifier.width(4.dp))
                Text("Ayar", color = CosmicNavy)
            }

            OutlinedButton(
                onClick = onOpenParentalControls,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(0.95f).height(52.dp).testTag("parental_controls_button")
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = "Ebeveyn", tint = SkyHorizon)
                Spacer(Modifier.width(4.dp))
                Text("Ebeveyn", color = CosmicNavy)
            }
        }
    }
}

@Composable
private fun ModeTileCard(
    mode: GameModeId,
    stars: Int?,
    maxStars: Int,
    decorCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon: ImageVector = when (mode) {
        GameModeId.ADVENTURE -> Icons.Rounded.Explore
        GameModeId.RACE -> Icons.AutoMirrored.Rounded.DirectionsRun
        GameModeId.FLIGHT -> Icons.Rounded.RocketLaunch
        GameModeId.MARBLE -> Icons.Rounded.SportsBaseball
        GameModeId.BOXING -> Icons.Rounded.SportsMma
        GameModeId.SOCCER -> Icons.Rounded.SportsSoccer
        GameModeId.PUZZLE -> Icons.Rounded.Extension
        GameModeId.ISLAND -> Icons.Rounded.Park
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .border(1.5.dp, mode.accentColor.copy(alpha = 0.34f), RoundedCornerShape(20.dp))
            .testTag("mode_card_${mode.id}")
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = mode.accentColor.copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = mode.accentColor,
                    modifier = Modifier.padding(10.dp).size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CosmicNavy,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (mode.is3d) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = mode.accentColor
                        ) {
                            Text(
                                text = "3D",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = mode.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                if (stars != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (stars > 0) SunnyGold else Color(0xFFD5E1EE),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$stars / $maxStars Yıldız",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (stars > 0) CosmicNavy else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = "$decorCount Süs Yerleşti",
                        style = MaterialTheme.typography.labelLarge,
                        color = mode.accentColor
                    )
                }
            }
        }
    }
}
