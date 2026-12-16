package com.example.modes.soccer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsSoccer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEffect
import com.example.data.GameSettings
import com.example.ui.VirtualJoystick
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SunnyGold
import kotlin.math.hypot

private class SoccerEntity(
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f
)

@Composable
fun SoccerScreen(
    settings: GameSettings,
    onPlaySound: (SoundEffect) -> Unit,
    onHapticBounce: () -> Unit,
    onMatchCompleted: (stars: Int) -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler { onExitToMenu() }

    // Normalized pitch coordinates [0..1] in width, [0..1] in height
    val player = remember { SoccerEntity(0.28f, 0.50f) }
    val allyBot = remember { SoccerEntity(0.20f, 0.28f) }
    val oppBot1 = remember { SoccerEntity(0.72f, 0.34f) }
    val oppBot2 = remember { SoccerEntity(0.76f, 0.66f) }
    val ball = remember { SoccerEntity(0.50f, 0.50f) }

    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var sprintActive by remember { mutableStateOf(false) }
    var blueScore by remember { mutableIntStateOf(0) }
    var redScore by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(45) }
    var goalBanner by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }
    var earnedStars by remember { mutableIntStateOf(0) }
    var matchNonce by remember { mutableIntStateOf(0) }
    var tickCounter by remember { mutableIntStateOf(0) }

    fun resetPositions() {
        player.x = 0.28f; player.y = 0.50f; player.vx = 0f; player.vy = 0f
        allyBot.x = 0.20f; allyBot.y = 0.30f
        oppBot1.x = 0.72f; oppBot1.y = 0.34f
        oppBot2.x = 0.76f; oppBot2.y = 0.66f
        ball.x = 0.50f; ball.y = 0.50f; ball.vx = 0f; ball.vy = 0f
    }

    fun restartMatch() {
        blueScore = 0
        redScore = 0
        secondsLeft = 45
        goalBanner = null
        finished = false
        earnedStars = 0
        resetPositions()
        matchNonce++
    }

    fun triggerShoot() {
        if (finished) return
        val dx = ball.x - player.x
        val dy = ball.y - player.y
        val d = hypot(dx, dy)
        if (d < 0.14f) {
            val nx = if (d > 0.001f) dx / d else 1f
            val ny = if (d > 0.001f) dy / d else 0f
            ball.vx = nx * 0.92f
            ball.vy = ny * 0.92f
            onPlaySound(SoundEffect.PUNCH_FOAM)
            onHapticBounce()
        }
    }

    // 60 FPS Simulation loop
    LaunchedEffect(matchNonce, finished) {
        var lastNs = withFrameNanos { it }
        var secAccum = 0f
        var goalFreeze = 0f
        while (!finished) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
            lastNs = nowNs

            if (goalFreeze > 0f) {
                goalFreeze -= dt
                if (goalFreeze <= 0f) {
                    goalBanner = null
                    resetPositions()
                }
            } else {
                secAccum += dt
                if (secAccum >= 1f) {
                    secAccum -= 1f
                    secondsLeft = (secondsLeft - 1).coerceAtLeast(0)
                    if (secondsLeft == 0) {
                        finished = true
                        val stars = when {
                            blueScore > redScore && blueScore >= 3 -> 3
                            blueScore >= redScore -> 2
                            else -> 1
                        }
                        earnedStars = stars
                        onPlaySound(SoundEffect.VICTORY)
                        onMatchCompleted(stars)
                        break
                    }
                }

                // Player movement (note VirtualJoystick y > 0 is up, Canvas y decreases upward)
                val pSpeed = if (sprintActive) 0.44f else 0.30f
                player.x = (player.x + joyX * pSpeed * dt).coerceIn(0.07f, 0.93f)
                player.y = (player.y - joyY * pSpeed * dt).coerceIn(0.10f, 0.90f)

                // Ally Bot AI ("🤖 Takım Botu") chases ball & aims right goal
                runBot(allyBot, ball, targetGoalX = 0.96f, speed = 0.21f, dt = dt)
                // Opponent Bots ("🤖 Yıldız Botu") aim left goal
                runBot(oppBot1, ball, targetGoalX = 0.04f, speed = 0.19f, dt = dt)
                // Opponent keeper/defender
                val guardY = ball.y.coerceIn(0.28f, 0.72f)
                oppBot2.x += ((0.85f - oppBot2.x) * 2f) * dt
                oppBot2.y += ((guardY - oppBot2.y) * 2.2f) * dt

                // Dribble & collision between all players and ball
                for ((idx, ent) in listOf(player, allyBot, oppBot1, oppBot2).withIndex()) {
                    val dx = ball.x - ent.x
                    val dy = ball.y - ent.y
                    val d = hypot(dx, dy)
                    val touchR = 0.055f
                    if (d < touchR && d > 0.0001f) {
                        val nx = dx / d
                        val ny = dy / d
                        ball.x = ent.x + nx * touchR
                        ball.y = ent.y + ny * touchR
                        val kickPower = if (idx == 0) 0.42f else if (idx == 1) 0.36f else 0.34f
                        ball.vx = nx * kickPower + if (idx <= 1) 0.08f else -0.08f
                        ball.vy = ny * kickPower
                    }
                }

                // Move & damp ball
                ball.x += ball.vx * dt
                ball.y += ball.vy * dt
                ball.vx *= (1f - 1.4f * dt).coerceAtLeast(0f)
                ball.vy *= (1f - 1.4f * dt).coerceAtLeast(0f)

                // Top/bottom bounce
                if (ball.y < 0.08f) { ball.y = 0.08f; ball.vy = -ball.vy * 0.8f }
                if (ball.y > 0.92f) { ball.y = 0.92f; ball.vy = -ball.vy * 0.8f }

                // Check goals (y between 0.33 and 0.67)
                val inGoalY = ball.y in 0.33f..0.67f
                if (ball.x > 0.94f && inGoalY) {
                    blueScore++
                    goalBanner = "GOOOOL! Mavi Takım!"
                    goalFreeze = 1.4f
                    onPlaySound(SoundEffect.GOAL)
                    onHapticBounce()
                } else if (ball.x < 0.06f && inGoalY) {
                    redScore++
                    goalBanner = "🤖 Yıldız Botu Gol Attı!"
                    goalFreeze = 1.4f
                    onPlaySound(SoundEffect.PUNCH_FOAM)
                } else {
                    if (ball.x < 0.06f) { ball.x = 0.06f; ball.vx = -ball.vx * 0.8f }
                    if (ball.x > 0.94f) { ball.x = 0.94f; ball.vx = -ball.vx * 0.8f }
                }
            }
            tickCounter++
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A7A3A))
            .safeDrawingPadding()
    ) {
        // Football Pitch Canvas
        @Suppress("UNUSED_EXPRESSION")
        tickCounter
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Alternating mowed grass stripes
            val stripeCount = 8
            val stripeW = w / stripeCount
            for (i in 0 until stripeCount) {
                drawRect(
                    color = if (i % 2 == 0) Color(0xFF28A94E) else Color(0xFF219644),
                    topLeft = Offset(i * stripeW, 0f),
                    size = Size(stripeW + 1f, h)
                )
            }

            // White field markings
            val marginX = w * 0.06f
            val marginY = h * 0.08f
            val fieldW = w - marginX * 2f
            val fieldH = h - marginY * 2f
            drawRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(marginX, marginY),
                size = Size(fieldW, fieldH),
                style = Stroke(width = 5f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(w / 2f, marginY),
                end = Offset(w / 2f, h - marginY),
                strokeWidth = 5f
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = h * 0.16f,
                center = Offset(w / 2f, h / 2f),
                style = Stroke(width = 5f)
            )

            // Left & Right Goals
            drawRoundRect(
                color = SkyHorizon.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.01f, h * 0.33f),
                size = Size(w * 0.05f, h * 0.34f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = CoralAction.copy(alpha = 0.45f),
                topLeft = Offset(w * 0.94f, h * 0.33f),
                size = Size(w * 0.05f, h * 0.34f),
                cornerRadius = CornerRadius(12f, 12f)
            )

            // Players
            val pRadius = h * 0.052f
            // Player (Custom Outfit Color + Gold Ring)
            drawCircle(SunnyGold, radius = pRadius * 1.24f, center = Offset(player.x * w, player.y * h))
            drawCircle(settings.outfit.primaryColor, radius = pRadius, center = Offset(player.x * w, player.y * h))
            // Ally Bot
            drawCircle(Color.White, radius = pRadius * 1.15f, center = Offset(allyBot.x * w, allyBot.y * h))
            drawCircle(SkyHorizon, radius = pRadius * 0.95f, center = Offset(allyBot.x * w, allyBot.y * h))
            // Opponent Bots
            drawCircle(Color.White, radius = pRadius * 1.15f, center = Offset(oppBot1.x * w, oppBot1.y * h))
            drawCircle(CoralAction, radius = pRadius * 0.95f, center = Offset(oppBot1.x * w, oppBot1.y * h))
            drawCircle(Color.White, radius = pRadius * 1.15f, center = Offset(oppBot2.x * w, oppBot2.y * h))
            drawCircle(CoralAction, radius = pRadius * 0.95f, center = Offset(oppBot2.x * w, oppBot2.y * h))

            // Soccer Ball
            val bx = ball.x * w
            val by = ball.y * h
            drawCircle(Color(0x33000000), radius = h * 0.036f, center = Offset(bx + 4f, by + 5f))
            drawCircle(Color.White, radius = h * 0.034f, center = Offset(bx, by))
            drawCircle(CosmicNavy, radius = h * 0.014f, center = Offset(bx, by))
        }

        // Top Scoreboard HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = CosmicNavy.copy(alpha = 0.82f)) {
                IconButton(onClick = onExitToMenu, modifier = Modifier.testTag("soccer_home_button")) {
                    Icon(Icons.Rounded.Home, contentDescription = "Ana Menü", tint = Color.White)
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CosmicNavy.copy(alpha = 0.88f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${settings.character.displayName} + 🤖 Takım Botu",
                        style = MaterialTheme.typography.titleMedium,
                        color = SkyHorizon
                    )
                    Text(
                        text = "$blueScore - $redScore",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SunnyGold
                    )
                    Text(
                        text = "🤖 Yıldız Botları",
                        style = MaterialTheme.typography.titleMedium,
                        color = CoralAction
                    )
                    Text(
                        text = "• ${secondsLeft}s",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }

            Surface(shape = CircleShape, color = CosmicNavy.copy(alpha = 0.82f)) {
                IconButton(onClick = { restartMatch() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Yeniden", tint = Color.White)
                }
            }
        }

        if (goalBanner != null) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SunnyGold,
                shadowElevation = 8.dp,
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = goalBanner.orEmpty(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CosmicNavy,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }
        }

        // Bottom Controls (Left Joystick + Shoot/Sprint)
        if (!finished) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                VirtualJoystick(
                    size = 132.dp,
                    onMove = { x, y -> joyX = x; joyY = y }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { sprintActive = !sprintActive },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sprintActive) SkyHorizon else CosmicNavy.copy(alpha = 0.85f)
                        ),
                        shape = CircleShape,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Bolt, contentDescription = "Hız", tint = SunnyGold)
                            Text("KOŞ", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Button(
                        onClick = { triggerShoot() },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralAction),
                        shape = CircleShape,
                        modifier = Modifier.size(88.dp).testTag("soccer_shoot_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.SportsSoccer, contentDescription = "Şut")
                            Text("ŞUT!", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        if (finished) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp,
                    modifier = Modifier.widthIn(max = 420.dp).padding(16.dp).testTag("soccer_victory_card")
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(3) { i ->
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (i < earnedStars) SunnyGold else Color(0xFFD5E1EE),
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                        Text(
                            text = if (blueScore >= redScore) "Maç Bitti! Harika Takım!" else "Keyifli Maçtı!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CosmicNavy
                        )
                        Text(
                            text = "Skor: $blueScore - $redScore • +$earnedStars Yıldız",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { restartMatch() },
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

private fun runBot(
    bot: SoccerEntity,
    ball: SoccerEntity,
    targetGoalX: Float,
    speed: Float,
    dt: Float
) {
    // Approach slightly behind the ball relative to target goal
    val behindOffset = if (targetGoalX > 0.5f) -0.05f else 0.05f
    val tx = (ball.x + behindOffset).coerceIn(0.08f, 0.92f)
    val ty = ball.y.coerceIn(0.12f, 0.88f)
    val dx = tx - bot.x
    val dy = ty - bot.y
    val dist = hypot(dx, dy).coerceAtLeast(0.001f)
    bot.x += (dx / dist) * speed * dt
    bot.y += (dy / dist) * speed * dt
}
