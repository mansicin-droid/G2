package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.game3d.AdventureGLSurfaceView
import com.example.game3d.AdventureHudState
import com.example.game3d.AdventureLevels
import com.example.game3d.AdventureRenderer
import com.example.game3d.AdventureWorldState
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SunnyGold

@Composable
fun AdventureScreen(
    world: AdventureWorldState,
    hud: AdventureHudState,
    coopPartnerLabel: String? = null,
    coopIsBot: Boolean = false,
    onPauseToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onSelectLevel: (Int) -> Unit = { world.resetLevel(it) },
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    var pauseDialogVisible by remember { mutableStateOf(false) }

    BackHandler {
        if (!hud.isCompleted) {
            pauseDialogVisible = !pauseDialogVisible
            onPauseToggle(pauseDialogVisible)
        } else {
            onExitToMenu()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember(world) { AdventureRenderer(world) }
    var glViewRef by remember { mutableStateOf<AdventureGLSurfaceView?>(null) }

    DisposableEffect(lifecycleOwner, glViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> glViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 3D OpenGL ES Viewport
        AndroidView(
            factory = { ctx ->
                AdventureGLSurfaceView(ctx, renderer).also { glViewRef = it }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pause & Settings cluster
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = CosmicNavy.copy(alpha = 0.78f)
                ) {
                    IconButton(
                        onClick = {
                            pauseDialogVisible = true
                            onPauseToggle(true)
                        },
                        modifier = Modifier.testTag("pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = stringResource(id = R.string.pause_label),
                            tint = Color.White
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = CosmicNavy.copy(alpha = 0.78f)
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("hud_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(id = R.string.settings_title),
                            tint = Color.White
                        )
                    }
                }
            }

            // Chapter + Star & Checkpoint Counters
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CosmicNavy.copy(alpha = 0.84f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SkyHorizon.copy(alpha = 0.30f)
                    ) {
                        Text(
                            text = "B${hud.levelIndex}/3 • ${hud.levelTitle}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SunnyGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(3) { idx ->
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (idx < hud.starsCollected) SunnyGold else Color.White.copy(alpha = 0.28f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Text(
                        text = "• ${hud.shardsCollected}/${hud.totalShards}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "• 💎 ${hud.hiddenRelicsCollected}/${hud.totalHiddenRelics}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (hud.petRadarActive) Color(0xFF5CF2FF) else Color.White
                    )
                    if (hud.activeCheckpoint > 0) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Aktif bayrak",
                            tint = EmeraldGrass,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Camera rotation buttons (large 48dp touch targets)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = CircleShape, color = CosmicNavy.copy(alpha = 0.78f)) {
                    IconButton(
                        onClick = { world.addCameraTurn(-30f) },
                        modifier = Modifier.testTag("camera_left_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.RotateLeft,
                            contentDescription = stringResource(id = R.string.camera_turn_left),
                            tint = Color.White
                        )
                    }
                }
                Surface(shape = CircleShape, color = CosmicNavy.copy(alpha = 0.78f)) {
                    IconButton(
                        onClick = { world.addCameraTurn(30f) },
                        modifier = Modifier.testTag("camera_right_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                            contentDescription = stringResource(id = R.string.camera_turn_right),
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Co-op Partner / Bot Badge
        if (coopPartnerLabel != null && !hud.isCompleted) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (coopIsBot) BerryPurple.copy(alpha = 0.90f) else EmeraldGrass.copy(alpha = 0.90f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(top = 60.dp, end = 14.dp)
                    .testTag("coop_partner_badge")
            ) {
                Text(
                    text = if (coopIsBot) "🤖 BOT: $coopPartnerLabel" else "🤝 Takım: $coopPartnerLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Friendly Hint Banner
        AnimatedVisibility(
            visible = hud.hintBanner != null && !hud.isCompleted,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = if (coopPartnerLabel != null) 96.dp else 60.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.92f),
                shadowElevation = 4.dp
            ) {
                Text(
                    text = hud.hintBanner.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = CosmicNavy,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }

        // Skip Intro Camera Tour button
        if (hud.isTourActive) {
            Button(
                onClick = { world.skipTour() },
                colors = ButtonDefaults.buttonColors(containerColor = SunnyGold, contentColor = CosmicNavy),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(bottom = 18.dp)
                    .height(54.dp)
                    .testTag("skip_tour_button")
            ) {
                Text(
                    text = stringResource(id = R.string.skip_tour),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        // Gameplay Controls: Left Joystick + Big Action Buttons
        if (!hud.isTourActive && !hud.isCompleted && !pauseDialogVisible) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualJoystick(
                    onMove = { x, y ->
                        world.moveInputX = x
                        world.moveInputY = y
                    }
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BerryPurple,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("dash_button")
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    world.dashHeld = true
                                    down.consume()
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id }
                                        if (ch == null || !ch.pressed) {
                                            world.dashHeld = false
                                            break
                                        }
                                        ch.consume()
                                    }
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                            Text(
                                text = stringResource(id = R.string.dash_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }

                    Button(
                        onClick = { world.requestJump() },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralAction),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .size(92.dp)
                            .testTag("jump_button")
                    ) {
                        Text(
                            text = stringResource(id = R.string.jump_label),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Pause Overlay with Chapter Switcher
        if (pauseDialogVisible && !hud.isCompleted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CosmicNavy.copy(alpha = 0.65f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .testTag("pause_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Oyun Duraklatıldı",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CosmicNavy
                        )
                        Text(
                            text = "Bölüm Seç:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdventureLevels.all.forEach { lvl ->
                                val active = lvl.id == hud.levelIndex
                                Button(
                                    onClick = {
                                        pauseDialogVisible = false
                                        onPauseToggle(false)
                                        onSelectLevel(lvl.id)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (active) SkyHorizon else Color(0xFFE7EFF7),
                                        contentColor = if (active) Color.White else CosmicNavy
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("B${lvl.id}", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                pauseDialogVisible = false
                                onPauseToggle(false)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("resume_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Devam Et", style = MaterialTheme.typography.titleLarge)
                        }
                        OutlinedButton(
                            onClick = {
                                pauseDialogVisible = false
                                onPauseToggle(false)
                                onRestart()
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("restart_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Baştan Başla", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                pauseDialogVisible = false
                                onPauseToggle(false)
                                onExitToMenu()
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("exit_menu_button")
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ana Menüye Dön", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        // Victory Overlay with Next Chapter button
        if (hud.isCompleted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CosmicNavy.copy(alpha = 0.68f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth()
                        .testTag("victory_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .padding(22.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Harika İş Kâşif!",
                            style = MaterialTheme.typography.headlineLarge,
                            color = CosmicNavy
                        )
                        Text(
                            text = "Bölüm ${hud.levelIndex}: ${hud.levelTitle} Tamamlandı!",
                            style = MaterialTheme.typography.titleMedium,
                            color = SkyHorizon,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(3) { idx ->
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (idx < hud.starsCollected) SunnyGold else Color(0xFFD5E1EE),
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                        Text(
                            text = "${hud.starsCollected}/3 Büyük Yıldız • ${hud.shardsCollected}/${hud.totalShards} Yıldız Parçası",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (hud.levelIndex < AdventureLevels.all.size) {
                            Button(
                                onClick = { onSelectLevel(hud.levelIndex + 1) },
                                colors = ButtonDefaults.buttonColors(containerColor = SkyHorizon),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("victory_next_level_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sonraki Bölüm (Bölüm ${hud.levelIndex + 1})", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRestart,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("victory_replay_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tekrar", style = MaterialTheme.typography.titleMedium)
                            }
                            Button(
                                onClick = onExitToMenu,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("victory_menu_button")
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ana Menü", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
