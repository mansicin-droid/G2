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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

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
            val ink = Color(0xFF121D3D)

            // Outer Stadium Track Border + Mowed Pitch Stripes
            drawRect(color = Color(0xFF176632), topLeft = Offset.Zero, size = Size(w, h))

            val marginX = w * 0.06f
            val marginY = h * 0.08f
            val fieldW = w - marginX * 2f
            val fieldH = h - marginY * 2f

            val stripeCount = 10
            val stripeW = fieldW / stripeCount
            for (i in 0 until stripeCount) {
                drawRect(
                    color = if (i % 2 == 0) Color(0xFF2CB555) else Color(0xFF249E48),
                    topLeft = Offset(marginX + i * stripeW, marginY),
                    size = Size(stripeW + 1f, fieldH)
                )
            }

            // Stadium floodlight sheen over center pitch
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x33FFF8C9), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = w * 0.45f
                ),
                radius = w * 0.45f,
                center = Offset(w * 0.5f, h * 0.5f)
            )

            // Crisp Pitch Line Markings
            val lineCol = Color.White.copy(alpha = 0.88f)
            drawRect(
                color = lineCol,
                topLeft = Offset(marginX, marginY),
                size = Size(fieldW, fieldH),
                style = Stroke(width = 5f)
            )
            // Halfway line + center circle + center spot
            drawLine(
                color = lineCol,
                start = Offset(w / 2f, marginY),
                end = Offset(w / 2f, h - marginY),
                strokeWidth = 5f
            )
            drawCircle(
                color = lineCol,
                radius = h * 0.16f,
                center = Offset(w / 2f, h / 2f),
                style = Stroke(width = 5f)
            )
            drawCircle(color = lineCol, radius = 7f, center = Offset(w / 2f, h / 2f))

            // Left & Right Penalty Boxes + Goal Boxes + Penalty Spots
            val penW = fieldW * 0.14f
            val penH = fieldH * 0.54f
            val penTop = h * 0.5f - penH * 0.5f
            drawRect(color = lineCol, topLeft = Offset(marginX, penTop), size = Size(penW, penH), style = Stroke(width = 4.5f))
            drawRect(color = lineCol, topLeft = Offset(w - marginX - penW, penTop), size = Size(penW, penH), style = Stroke(width = 4.5f))
            drawCircle(color = lineCol, radius = 6f, center = Offset(marginX + penW * 0.72f, h * 0.5f))
            drawCircle(color = lineCol, radius = 6f, center = Offset(w - marginX - penW * 0.72f, h * 0.5f))

            // Corner Arcs
            val cornerR = h * 0.04f
            for ((cx, cy, startDeg) in listOf(
                Triple(marginX, marginY, 0f),
                Triple(w - marginX, marginY, 90f),
                Triple(w - marginX, h - marginY, 180f),
                Triple(marginX, h - marginY, 270f)
            )) {
                drawArc(
                    color = lineCol,
                    startAngle = startDeg,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - cornerR, cy - cornerR),
                    size = Size(cornerR * 2f, cornerR * 2f),
                    style = Stroke(width = 4f)
                )
            }

            // Left & Right 3D Goals with Crosshatch Nets
            drawGoalNet(
                topLeft = Offset(w * 0.012f, h * 0.33f),
                size = Size(w * 0.048f, h * 0.34f),
                teamTint = SkyHorizon,
                ink = ink
            )
            drawGoalNet(
                topLeft = Offset(w * 0.94f, h * 0.33f),
                size = Size(w * 0.048f, h * 0.34f),
                teamTint = CoralAction,
                ink = ink
            )

            // Players (Cel-Shaded Top-Down Cartoon Style)
            val pRadius = h * 0.054f
            drawSoccerPlayer(
                center = Offset(player.x * w, player.y * h),
                radius = pRadius,
                jerseyColor = settings.outfit.primaryColor,
                haloColor = SunnyGold,
                skinOrVisor = Color(0xFFFFD8B8),
                isBot = false,
                ink = ink
            )
            drawSoccerPlayer(
                center = Offset(allyBot.x * w, allyBot.y * h),
                radius = pRadius * 0.94f,
                jerseyColor = SkyHorizon,
                haloColor = Color.White,
                skinOrVisor = Color(0xFF3BF2FF),
                isBot = true,
                ink = ink
            )
            drawSoccerPlayer(
                center = Offset(oppBot1.x * w, oppBot1.y * h),
                radius = pRadius * 0.94f,
                jerseyColor = CoralAction,
                haloColor = Color.White,
                skinOrVisor = Color(0xFFFFE066),
                isBot = true,
                ink = ink
            )
            drawSoccerPlayer(
                center = Offset(oppBot2.x * w, oppBot2.y * h),
                radius = pRadius * 0.94f,
                jerseyColor = Color(0xFFE0483E),
                haloColor = Color.White,
                skinOrVisor = Color(0xFFFFE066),
                isBot = true,
                ink = ink
            )

            // Classic Pentagon-Paneled Soccer Ball
            drawSoccerBall(
                center = Offset(ball.x * w, ball.y * h),
                radius = h * 0.036f,
                ink = ink
            )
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

private fun DrawScope.drawGoalNet(
    topLeft: Offset,
    size: Size,
    teamTint: Color,
    ink: Color
) {
    drawRoundRect(
        color = teamTint.copy(alpha = 0.28f),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Net mesh grid
    val cols = 3
    val rows = 8
    for (c in 1 until cols) {
        val x = topLeft.x + (size.width / cols) * c
        drawLine(Color.White.copy(alpha = 0.45f), Offset(x, topLeft.y), Offset(x, topLeft.y + size.height), strokeWidth = 2f)
    }
    for (r in 1 until rows) {
        val y = topLeft.y + (size.height / rows) * r
        drawLine(Color.White.copy(alpha = 0.45f), Offset(topLeft.x, y), Offset(topLeft.x + size.width, y), strokeWidth = 2f)
    }
    drawRoundRect(
        color = Color.White,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 7f)
    )
    drawRoundRect(
        color = ink,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 2.5f)
    )
}

private fun DrawScope.drawSoccerPlayer(
    center: Offset,
    radius: Float,
    jerseyColor: Color,
    haloColor: Color,
    skinOrVisor: Color,
    isBot: Boolean,
    ink: Color
) {
    // Ground shadow
    drawOval(
        color = Color(0x44081229),
        topLeft = Offset(center.x - radius * 1.1f, center.y + radius * 0.45f),
        size = Size(radius * 2.2f, radius * 0.78f)
    )
    // Active / team ring
    drawCircle(
        color = haloColor.copy(alpha = 0.85f),
        radius = radius * 1.24f,
        center = center,
        style = Stroke(width = 5f)
    )
    // Shaded Jersey Body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.48f), jerseyColor),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.3f
        ),
        radius = radius,
        center = center
    )
    drawCircle(jerseyColor, radius = radius, center = center, alpha = 0.55f)
    drawCircle(ink, radius = radius, center = center, style = Stroke(width = 4.2f))

    // Center Head / Visor Cap
    if (isBot) {
        drawRoundRect(
            color = Color(0xFFEAF4FF),
            topLeft = Offset(center.x - radius * 0.52f, center.y - radius * 0.48f),
            size = Size(radius * 1.04f, radius * 0.86f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(center.x - radius * 0.52f, center.y - radius * 0.48f),
            size = Size(radius * 1.04f, radius * 0.86f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(width = 3f)
        )
        drawRoundRect(
            color = CosmicNavy,
            topLeft = Offset(center.x - radius * 0.38f, center.y - radius * 0.20f),
            size = Size(radius * 0.76f, radius * 0.28f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawCircle(skinOrVisor, radius = radius * 0.10f, center = Offset(center.x - radius * 0.16f, center.y - radius * 0.06f))
        drawCircle(skinOrVisor, radius = radius * 0.10f, center = Offset(center.x + radius * 0.16f, center.y - radius * 0.06f))
    } else {
        drawCircle(skinOrVisor, radius = radius * 0.52f, center = Offset(center.x, center.y - radius * 0.06f))
        drawCircle(ink, radius = radius * 0.52f, center = Offset(center.x, center.y - radius * 0.06f), style = Stroke(width = 3.2f))
        // Hair arc
        drawArc(
            color = Color(0xFF3E2417),
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = true,
            topLeft = Offset(center.x - radius * 0.52f, center.y - radius * 0.58f),
            size = Size(radius * 1.04f, radius * 0.65f)
        )
        drawCircle(ink, radius = radius * 0.08f, center = Offset(center.x - radius * 0.17f, center.y - radius * 0.04f))
        drawCircle(ink, radius = radius * 0.08f, center = Offset(center.x + radius * 0.17f, center.y - radius * 0.04f))
    }
}

private fun DrawScope.drawSoccerBall(
    center: Offset,
    radius: Float,
    ink: Color
) {
    // Contact shadow
    drawOval(
        color = Color(0x4D081229),
        topLeft = Offset(center.x - radius * 0.9f, center.y + radius * 0.35f),
        size = Size(radius * 1.85f, radius * 0.85f)
    )
    // Shaded white sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFD5E1F2)),
            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f),
            radius = radius * 1.45f
        ),
        radius = radius,
        center = center
    )
    // Center pentagon & radiating seams
    val pentPath = Path()
    for (i in 0 until 5) {
        val a = -Math.PI / 2.0 + i * (2.0 * Math.PI / 5.0)
        val px = center.x + cos(a).toFloat() * radius * 0.42f
        val py = center.y + sin(a).toFloat() * radius * 0.42f
        if (i == 0) pentPath.moveTo(px, py) else pentPath.lineTo(px, py)
        val ex = center.x + cos(a).toFloat() * radius * 0.94f
        val ey = center.y + sin(a).toFloat() * radius * 0.94f
        drawLine(ink, Offset(px, py), Offset(ex, ey), strokeWidth = 2.6f, cap = StrokeCap.Round)
    }
    pentPath.close()
    drawPath(pentPath, color = ink)
    drawCircle(ink, radius = radius, center = center, style = Stroke(width = 3.5f))
    drawCircle(Color.White.copy(alpha = 0.85f), radius = radius * 0.20f, center = Offset(center.x - radius * 0.36f, center.y - radius * 0.36f))
}
