package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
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
    onPlayLevelOne: () -> Unit,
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
                        .widthIn(max = 1020.dp)
                        .fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroArtCard(
                        bestStars = settings.bestLevel1Stars,
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(0.94f)
                    )
                    MenuActionsColumn(
                        settings = settings,
                        updateState = updateState,
                        menuBanner = menuBanner,
                        onPlayLevelOne = onPlayLevelOne,
                        onOpenOnlineHub = onOpenOnlineHub,
                        onOpenParentalControls = onOpenParentalControls,
                        onOpenTutorial = onOpenTutorial,
                        onOpenSettings = onOpenSettings,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onDismissBanner = onDismissBanner,
                        modifier = Modifier
                            .weight(0.95f)
                            .verticalScroll(rememberScrollState())
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HeroArtCard(
                        bestStars = settings.bestLevel1Stars,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                    )
                    MenuActionsColumn(
                        settings = settings,
                        updateState = updateState,
                        menuBanner = menuBanner,
                        onPlayLevelOne = onPlayLevelOne,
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
    bestStars: Int,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(30.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_menu_hero_1797442499617),
                contentDescription = stringResource(id = R.string.hero_banner_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, CosmicNavy.copy(alpha = 0.72f))
                        )
                    )
            )
            // Top-right Star Badge
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicNavy.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = SunnyGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "$bestStars / 3 Yıldız",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White
                )
                Text(
                    text = stringResource(id = R.string.menu_subtitle),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFD9EEFF)
                )
            }
        }
    }
}

@Composable
private fun MenuActionsColumn(
    settings: GameSettings,
    updateState: UpdateCheckResult,
    menuBanner: String?,
    onPlayLevelOne: () -> Unit,
    onOpenOnlineHub: () -> Unit,
    onOpenParentalControls: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (menuBanner != null) {
            Button(
                onClick = onDismissBanner,
                colors = ButtonDefaults.buttonColors(containerColor = CosmicNavy, contentColor = Color.White),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(menuBanner, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (updateState is UpdateCheckResult.UpdateAvailable) {
            Button(
                onClick = onOpenUpdateDialog,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SunnyGold,
                    contentColor = CosmicNavy
                ),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("menu_update_banner")
            ) {
                Icon(Icons.Rounded.NewReleases, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Yeni Sürüm Hazır: ${updateState.versionTag}",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
        // Active Playable Mode Card: Macera - Bölüm 1
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldGrass.copy(alpha = 0.16f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = EmeraldGrass,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = R.string.level_one_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldGrass
                        )
                        Text(
                            text = stringResource(id = R.string.level_one_subtitle),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CosmicNavy
                        )
                    }
                }

                // Star progress row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { idx ->
                        val earned = idx < settings.bestLevel1Stars
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (earned) SunnyGold else Color(0xFFD5E1EE),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Çevrimdışı Macera • Kaan ile Keşfet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = onPlayLevelOne,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("play_adventure_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.play_adventure),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }
        }

        Button(
            onClick = onOpenOnlineHub,
            colors = ButtonDefaults.buttonColors(containerColor = BerryPurple),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .testTag("online_friends_button")
        ) {
            Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (settings.onlineEnabled) "Arkadaşlar, Online & Sohbet" else "Online & Arkadaşlar (Ebeveyn Onaylı)",
                style = MaterialTheme.typography.titleLarge
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenTutorial,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("tutorial_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.HelpOutline,
                    contentDescription = null,
                    tint = SkyHorizon
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.how_to_play),
                    style = MaterialTheme.typography.titleMedium,
                    color = CosmicNavy
                )
            }

            OutlinedButton(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = CosmicNavy
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.settings_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = CosmicNavy
                )
            }
        }

        OutlinedButton(
            onClick = onOpenParentalControls,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("parental_controls_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = SkyHorizon
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ebeveyn ve Güvenlik Kontrolü",
                style = MaterialTheme.typography.titleMedium,
                color = CosmicNavy
            )
        }
    }
}
