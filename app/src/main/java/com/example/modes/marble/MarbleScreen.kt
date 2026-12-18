package com.example.modes.marble

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.VirtualJoystick
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SunnyGold

@Composable
fun MarbleScreen(
    world: MarbleWorldState,
    hud: MarbleHudState,
    onSelectCourse: (Int) -> Unit = { world.resetCourse(it) },
    onExitToMenu: () -> Unit
) {
    var pauseOpen by remember { mutableStateOf(false) }

    BackHandler {
        if (!hud.isCompleted) {
            pauseOpen = !pauseOpen
            world.paused = pauseOpen
        } else {
            onExitToMenu()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember(world) { MarbleRenderer(world) }
    var glView by remember { mutableStateOf<GLSurfaceView?>(null) }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView?.onResume()
                Lifecycle.Event.ON_PAUSE -> glView?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setEGLConfigChooser(8, 8, 8, 8, 16, 0)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                }.also { glView = it }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = CosmicNavy.copy(alpha = 0.80f)) {
                    IconButton(
                        onClick = {
                            pauseOpen = true
                            world.paused = true
                        },
                        modifier = Modifier.testTag("marble_pause_button")
                    ) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Duraklat", tint = Color.White)
                    }
                }
                Surface(shape = CircleShape, color = CosmicNavy.copy(alpha = 0.80f)) {
                    IconButton(
                        onClick = onExitToMenu,
                        modifier = Modifier.testTag("marble_home_button")
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = "Ana Menü", tint = Color.White)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicNavy.copy(alpha = 0.84f),
                modifier = Modifier.widthIn(min = 300.dp, max = 500.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "P${hud.levelIndex}/3 • ${hud.levelTitle}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFF9DE2),
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            repeat(3) { idx ->
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (idx < hud.starsCollected) SunnyGold else Color.White.copy(alpha = 0.28f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = "💎 ${hud.gemsCollected}/${hud.totalGems}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    LinearProgressIndicator(
                        progress = { hud.progressFraction },
                        color = BerryPurple,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = CircleShape, color = CosmicNavy.copy(alpha = 0.80f)) {
                    IconButton(onClick = { world.addCameraTurn(-30f) }) {
                        Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = "Kamera Sol", tint = Color.White)
                    }
                }
                Surface(shape = CircleShape, color = CosmicNavy.copy(alpha = 0.80f)) {
                    IconButton(onClick = { world.addCameraTurn(30f) }) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Kamera Sağ", tint = Color.White)
                    }
                }
            }
        }

        if (hud.hintText.isNotBlank() && !hud.isCompleted) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CosmicNavy.copy(alpha = 0.80f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 74.dp)
            ) {
                Text(
                    text = hud.hintText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // Bottom Controls
        if (!hud.isCompleted && !pauseOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualJoystick(
                    size = 136.dp,
                    onMove = { x, y ->
                        world.moveInputX = x
                        world.moveInputY = y
                    }
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    var turboActive by remember { mutableStateOf(false) }
                    Surface(
                        shape = CircleShape,
                        color = if (turboActive) SkyHorizon else BerryPurple,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("marble_turbo_button")
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    turboActive = true
                                    world.dashHeld = true
                                    down.consume()
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id }
                                        if (ch == null || !ch.pressed) {
                                            turboActive = false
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
                            Icon(Icons.Rounded.Bolt, contentDescription = "Hızlan", tint = SunnyGold, modifier = Modifier.size(26.dp))
                            Text("TURBO", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }

                    Button(
                        onClick = { world.requestJump() },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralAction),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(92.dp)
                            .testTag("marble_jump_button")
                    ) {
                        Text("ZIPLA", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    }
                }
            }
        }

        // Pause Overlay
        if (pauseOpen && !hud.isCompleted) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 10.dp,
                    modifier = Modifier.widthIn(max = 420.dp).padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Süper Top Duraklatıldı", style = MaterialTheme.typography.headlineMedium, color = CosmicNavy)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MarbleCourses.all.forEach { c ->
                                val active = c.id == hud.levelIndex
                                Button(
                                    onClick = {
                                        pauseOpen = false
                                        onSelectCourse(c.id)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (active) SkyHorizon else Color(0xFFE7EFF7),
                                        contentColor = if (active) Color.White else CosmicNavy
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("P${c.id}")
                                }
                            }
                        }
                        Button(
                            onClick = { pauseOpen = false; world.paused = false },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) { Text("Devam Et") }
                        OutlinedButton(
                            onClick = { pauseOpen = false; onSelectCourse(hud.levelIndex) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Yeniden Başlat") }
                        OutlinedButton(
                            onClick = onExitToMenu,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Ana Menüye Dön") }
                    }
                }
            }
        }

        // Victory Overlay
        if (hud.isCompleted) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp,
                    modifier = Modifier.widthIn(max = 440.dp).padding(16.dp).testTag("marble_victory_card")
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(3) { i ->
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (i < hud.starsEarned) SunnyGold else Color(0xFFD5E1EE),
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                        }
                        Text("Parkur ${hud.levelIndex}: ${hud.levelTitle} Tamam!", style = MaterialTheme.typography.headlineMedium, color = CosmicNavy, textAlign = TextAlign.Center)
                        Text(
                            text = "${hud.gemsCollected}/${hud.totalGems} Kristal • +${hud.starsEarned} Yıldız",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        if (hud.levelIndex < MarbleCourses.all.size) {
                            Button(
                                onClick = { onSelectCourse(hud.levelIndex + 1) },
                                colors = ButtonDefaults.buttonColors(containerColor = SkyHorizon),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("marble_next_course_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Sonraki Parkur (Parkur ${hud.levelIndex + 1})")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onSelectCourse(hud.levelIndex) },
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Tekrar")
                            }
                            Button(
                                onClick = onExitToMenu,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Home, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Menü")
                            }
                        }
                    }
                }
            }
        }
    }
}
