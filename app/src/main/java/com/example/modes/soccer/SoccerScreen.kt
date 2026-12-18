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
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEffect
import com.example.data.ExplorerCharacter
import com.example.data.GameSettings
import com.example.ui.VirtualJoystick
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SunnyGold
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private class SoccerEntity(
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facingDeg: Float = 0f
)

private data class GoalConfetti(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var size: Float,
    var color: Color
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
    var animTime by remember { mutableFloatStateOf(0f) }
    val ballTrail = remember { mutableStateListOf<Offset>() }
    val confetti = remember { mutableStateListOf<GoalConfetti>() }

    fun spawnGoalConfetti(gx: Float, gy: Float, accent: Color) {
        val rng = Random(System.nanoTime())
        val palette = listOf(SunnyGold, SkyHorizon, CoralAction, EmeraldGrass, Color.White, accent)
        repeat(32) { i ->
            val ang = rng.nextFloat() * (2f * PI.toFloat())
            val spd = 0.18f + rng.nextFloat() * 0.45f
            confetti.add(
                GoalConfetti(
                    x = gx,
                    y = gy,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    life = 1.25f + rng.nextFloat() * 0.4f,
                    size = 7f + rng.nextFloat() * 8f,
                    color = palette[i % palette.size]
                )
            )
        }
    }

    fun resetPositions() {
        player.x = 0.28f; player.y = 0.50f; player.vx = 0f; player.vy = 0f; player.facingDeg = 0f
        allyBot.x = 0.20f; allyBot.y = 0.30f; allyBot.vx = 0f; allyBot.vy = 0f; allyBot.facingDeg = 0f
        oppBot1.x = 0.72f; oppBot1.y = 0.34f; oppBot1.vx = 0f; oppBot1.vy = 0f; oppBot1.facingDeg = 180f
        oppBot2.x = 0.76f; oppBot2.y = 0.66f; oppBot2.vx = 0f; oppBot2.vy = 0f; oppBot2.facingDeg = 180f
        ball.x = 0.50f; ball.y = 0.50f; ball.vx = 0f; ball.vy = 0f
        ballTrail.clear()
    }

    fun restartMatch() {
        blueScore = 0
        redScore = 0
        secondsLeft = 45
        goalBanner = null
        finished = false
        earnedStars = 0
        confetti.clear()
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
            animTime += dt

            // Update goal confetti
            val itConf = confetti.listIterator()
            while (itConf.hasNext()) {
                val c = itConf.next()
                c.life -= dt
                if (c.life <= 0f) {
                    itConf.remove()
                } else {
                    c.x += c.vx * dt
                    c.y += c.vy * dt
                    c.vx *= (1f - 1.5f * dt).coerceAtLeast(0f)
                    c.vy *= (1f - 1.5f * dt).coerceAtLeast(0f)
                }
            }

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
                player.vx = joyX * pSpeed
                player.vy = -joyY * pSpeed
                player.x = (player.x + player.vx * dt).coerceIn(0.07f, 0.93f)
                player.y = (player.y + player.vy * dt).coerceIn(0.10f, 0.90f)
                if (hypot(player.vx, player.vy) > 0.02f) {
                    player.facingDeg = (atan2(player.vy, player.vx) * 180f / PI.toFloat())
                }

                // Ally Bot AI ("🤖 Takım Botu") chases ball & aims right goal
                runBot(allyBot, ball, targetGoalX = 0.96f, speed = 0.21f, dt = dt)
                // Opponent Bots ("🤖 Yıldız Botu") aim left goal
                runBot(oppBot1, ball, targetGoalX = 0.04f, speed = 0.19f, dt = dt)
                // Opponent keeper/defender
                val guardY = ball.y.coerceIn(0.28f, 0.72f)
                val kVx = (0.85f - oppBot2.x) * 2f
                val kVy = (guardY - oppBot2.y) * 2.2f
                oppBot2.vx = kVx
                oppBot2.vy = kVy
                oppBot2.x += kVx * dt
                oppBot2.y += kVy * dt
                oppBot2.facingDeg = 180f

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

                val ballSpeed = hypot(ball.vx, ball.vy)
                if (ballSpeed > 0.14f) {
                    ballTrail.add(Offset(ball.x, ball.y))
                    if (ballTrail.size > 10) ballTrail.removeAt(0)
                } else if (ballTrail.isNotEmpty()) {
                    ballTrail.removeAt(0)
                }

                // Top/bottom bounce
                if (ball.y < 0.08f) { ball.y = 0.08f; ball.vy = -ball.vy * 0.8f }
                if (ball.y > 0.92f) { ball.y = 0.92f; ball.vy = -ball.vy * 0.8f }

                // Check goals (y between 0.33 and 0.67)
                val inGoalY = ball.y in 0.33f..0.67f
                if (ball.x > 0.94f && inGoalY) {
                    blueScore++
                    goalBanner = "GOOOOL! Mavi Takım!"
                    goalFreeze = 1.4f
                    spawnGoalConfetti(0.92f, ball.y, SkyHorizon)
                    onPlaySound(SoundEffect.GOAL)
                    onHapticBounce()
                } else if (ball.x < 0.06f && inGoalY) {
                    redScore++
                    goalBanner = "🤖 Yıldız Botu Gol Attı!"
                    goalFreeze = 1.4f
                    spawnGoalConfetti(0.08f, ball.y, CoralAction)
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

            // Outer Stadium Track & Bleacher Surround
            drawRect(color = Color(0xFF0E1B38), topLeft = Offset.Zero, size = Size(w, h))

            val marginX = w * 0.06f
            val marginY = h * 0.085f
            val fieldW = w - marginX * 2f
            val fieldH = h - marginY * 2f

            // Top & Bottom Animated Stadium Crowd Bleachers
            val crowdPalette = listOf(SkyHorizon, SunnyGold, CoralAction, Color.White, EmeraldGrass)
            val cheerBoost = if (goalBanner != null) 2.5f else 1f
            for (rowBand in listOf(0.025f, 0.055f, 0.945f, 0.975f)) {
                drawRect(
                    color = Color(0xFF16274E),
                    topLeft = Offset(0f, h * (rowBand - 0.015f)),
                    size = Size(w, h * 0.03f)
                )
                val cols = 30
                for (c in 0 until cols) {
                    val cx = w * (0.04f + 0.92f * c / (cols - 1))
                    val bounce = sin(animTime * (4.5f * cheerBoost) + c * 1.1f + rowBand * 12f) * (h * 0.0045f * cheerBoost)
                    drawCircle(
                        color = crowdPalette[(c + (rowBand * 100).toInt()) % crowdPalette.size].copy(alpha = 0.82f),
                        radius = h * 0.009f,
                        center = Offset(cx, h * rowBand + bounce)
                    )
                }
            }

            // Perimeter Advertising / Sponsor Boards around pitch
            drawRoundRect(
                color = Color(0xFF143D28),
                topLeft = Offset(marginX - 10f, marginY - 10f),
                size = Size(fieldW + 20f, fieldH + 20f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            for (i in 0 until 8) {
                val segW = fieldW / 8f
                val boardCol = if (i % 2 == 0) SkyHorizon else SunnyGold
                drawRect(
                    color = boardCol.copy(alpha = 0.82f),
                    topLeft = Offset(marginX + i * segW + 4f, marginY - 9f),
                    size = Size(segW - 8f, 7f)
                )
                drawRect(
                    color = boardCol.copy(alpha = 0.82f),
                    topLeft = Offset(marginX + i * segW + 4f, h - marginY + 2f),
                    size = Size(segW - 8f, 7f)
                )
            }

            // Mowed Pitch Stripes
            val stripeCount = 10
            val stripeW = fieldW / stripeCount
            for (i in 0 until stripeCount) {
                drawRect(
                    color = if (i % 2 == 0) Color(0xFF2CB555) else Color(0xFF249E48),
                    topLeft = Offset(marginX + i * stripeW, marginY),
                    size = Size(stripeW + 1f, fieldH)
                )
            }

            // Corner Stadium Floodlight Cones
            val cornerLights = listOf(
                Offset(0f, 0f) to Offset(w * 0.34f, h * 0.38f),
                Offset(w, 0f) to Offset(w * 0.66f, h * 0.38f),
                Offset(0f, h) to Offset(w * 0.34f, h * 0.62f),
                Offset(w, h) to Offset(w * 0.66f, h * 0.62f)
            )
            for ((origin, target) in cornerLights) {
                val beam = Path().apply {
                    moveTo(origin.x, origin.y)
                    lineTo(target.x - w * 0.14f, target.y + h * 0.10f)
                    lineTo(target.x + w * 0.14f, target.y - h * 0.10f)
                    close()
                }
                drawPath(
                    path = beam,
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x2EFFF7C2), Color.Transparent),
                        center = origin,
                        radius = w * 0.48f
                    )
                )
            }

            // Stadium floodlight sheen over center pitch
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x30FFF8C9), Color.Transparent),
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

            // Ball Comet Trail
            for (i in ballTrail.indices) {
                val frac = (i + 1).toFloat() / ballTrail.size.coerceAtLeast(1)
                val tp = ballTrail[i]
                drawCircle(
                    color = SunnyGold.copy(alpha = 0.28f * frac),
                    radius = h * 0.032f * frac,
                    center = Offset(tp.x * w, tp.y * h)
                )
            }

            // Players (Cel-Shaded Pro Cartoon Style with Running Cleats & Facing)
            val pRadius = h * 0.054f
            drawSoccerPlayer(
                center = Offset(player.x * w, player.y * h),
                radius = pRadius,
                jerseyColor = settings.outfit.primaryColor,
                haloColor = SunnyGold,
                skinOrVisor = Color(0xFFFFD8B8),
                isBot = false,
                character = settings.character,
                facingDeg = player.facingDeg,
                moveSpeed = hypot(player.vx, player.vy),
                animTime = animTime,
                ink = ink
            )
            drawSoccerPlayer(
                center = Offset(allyBot.x * w, allyBot.y * h),
                radius = pRadius * 0.94f,
                jerseyColor = SkyHorizon,
                haloColor = Color.White,
                skinOrVisor = Color(0xFF3BF2FF),
                isBot = true,
                facingDeg = allyBot.facingDeg,
                moveSpeed = hypot(allyBot.vx, allyBot.vy),
                animTime = animTime,
                ink = ink
            )
            drawSoccerPlayer(
                center = Offset(oppBot1.x * w, oppBot1.y * h),
                radius = pRadius * 0.94f,
                jerseyColor = CoralAction,
                haloColor = Color.White,
                skinOrVisor = Color(0xFFFFE066),
                isBot = true,
                facingDeg = oppBot1.facingDeg,
                moveSpeed = hypot(oppBot1.vx, oppBot1.vy),
                animTime = animTime,
                ink = ink
            )
            drawSoccerPlayer(
                center = Offset(oppBot2.x * w, oppBot2.y * h),
                radius = pRadius * 0.94f,
                jerseyColor = Color(0xFFE0483E),
                haloColor = Color.White,
                skinOrVisor = Color(0xFFFFE066),
                isBot = true,
                facingDeg = oppBot2.facingDeg,
                moveSpeed = hypot(oppBot2.vx, oppBot2.vy),
                animTime = animTime,
                ink = ink
            )

            // Classic Pentagon-Paneled Spinning Soccer Ball
            val ballSpinDeg = (ball.x + ball.y) * 900f + animTime * 45f
            drawSoccerBall(
                center = Offset(ball.x * w, ball.y * h),
                radius = h * 0.036f,
                spinDeg = ballSpinDeg,
                ink = ink
            )

            // Goal Celebration Confetti Particles
            for (c in confetti) {
                val a = (c.life / 1.5f).coerceIn(0f, 1f)
                rotate(degrees = animTime * 220f + c.x * 360f, pivot = Offset(c.x * w, c.y * h)) {
                    drawRoundRect(
                        color = c.color.copy(alpha = a),
                        topLeft = Offset(c.x * w - c.size * 0.5f, c.y * h - c.size * 0.3f),
                        size = Size(c.size, c.size * 0.6f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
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
    bot.vx = (dx / dist) * speed
    bot.vy = (dy / dist) * speed
    bot.x += bot.vx * dt
    bot.y += bot.vy * dt
    if (dist > 0.01f) {
        bot.facingDeg = (atan2(bot.vy, bot.vx) * 180f / PI.toFloat())
    }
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
    character: ExplorerCharacter = ExplorerCharacter.KAAN,
    facingDeg: Float,
    moveSpeed: Float,
    animTime: Float,
    ink: Color
) {
    val speedFactor = (moveSpeed * 3.5f).coerceIn(0f, 1.2f)
    val stride = sin(animTime * 15f) * radius * 0.28f * speedFactor

    // Ground shadow
    drawOval(
        color = Color(0x4D081229),
        topLeft = Offset(center.x - radius * 1.15f, center.y + radius * 0.46f),
        size = Size(radius * 2.3f, radius * 0.80f)
    )
    // Active / team ring with facing pointer arrow
    drawCircle(
        color = haloColor.copy(alpha = 0.85f),
        radius = radius * 1.25f,
        center = center,
        style = Stroke(width = 5f)
    )
    rotate(degrees = facingDeg, pivot = center) {
        // Animated running cleats extending along movement direction
        drawOval(
            color = ink,
            topLeft = Offset(center.x - radius * 0.24f + stride, center.y - radius * 1.05f),
            size = Size(radius * 0.56f, radius * 0.34f)
        )
        drawOval(
            color = ink,
            topLeft = Offset(center.x - radius * 0.24f - stride, center.y + radius * 0.72f),
            size = Size(radius * 0.56f, radius * 0.34f)
        )
        // Direction arrow on halo
        val arrowPath = Path().apply {
            moveTo(center.x + radius * 1.46f, center.y)
            lineTo(center.x + radius * 1.18f, center.y - radius * 0.24f)
            lineTo(center.x + radius * 1.18f, center.y + radius * 0.24f)
            close()
        }
        drawPath(arrowPath, color = haloColor)
    }

    // Shaded Jersey Body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.50f), jerseyColor),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )
    drawCircle(jerseyColor, radius = radius, center = center, alpha = 0.45f)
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
        val hairColor = when (character) {
            ExplorerCharacter.ELIF -> Color(0xFF4A2B1D)
            ExplorerCharacter.MINA -> Color(0xFF7B3EC4)
            ExplorerCharacter.ATLAS -> Color(0xFF233252)
            ExplorerCharacter.KAAN -> Color(0xFF3E2417)
        }
        val irisColor = when (character) {
            ExplorerCharacter.ELIF -> Color(0xFF2E7D32)
            ExplorerCharacter.MINA -> Color(0xFF6A3FA0)
            ExplorerCharacter.ATLAS -> Color(0xFF1565C0)
            ExplorerCharacter.KAAN -> Color(0xFF5D3A1A)
        }
        val headR = radius * 0.64f
        val headCenter = Offset(center.x, center.y - radius * 0.08f)

        // Twin pigtails / space puffs for Elif & Mina
        if (character == ExplorerCharacter.ELIF || character == ExplorerCharacter.MINA) {
            drawCircle(hairColor, radius = headR * 0.40f, center = Offset(headCenter.x - headR * 0.92f, headCenter.y - headR * 0.18f))
            drawCircle(hairColor, radius = headR * 0.40f, center = Offset(headCenter.x + headR * 0.92f, headCenter.y - headR * 0.18f))
            drawCircle(ink, radius = headR * 0.40f, center = Offset(headCenter.x - headR * 0.92f, headCenter.y - headR * 0.18f), style = Stroke(width = 2.6f))
            drawCircle(ink, radius = headR * 0.40f, center = Offset(headCenter.x + headR * 0.92f, headCenter.y - headR * 0.18f), style = Stroke(width = 2.6f))
        }

        // Big 4-year-old Toddler Head
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFECE0), skinOrVisor),
                center = Offset(headCenter.x - headR * 0.2f, headCenter.y - headR * 0.25f),
                radius = headR * 1.3f
            ),
            radius = headR,
            center = headCenter
        )
        drawCircle(ink, radius = headR, center = headCenter, style = Stroke(width = 3.4f))

        // Fluffy Toddler Hair Dome + Bangs
        drawArc(
            color = hairColor,
            startAngle = 185f,
            sweepAngle = 170f,
            useCenter = true,
            topLeft = Offset(headCenter.x - headR * 1.02f, headCenter.y - headR * 1.06f),
            size = Size(headR * 2.04f, headR * 1.24f)
        )
        drawCircle(hairColor, radius = headR * 0.30f, center = Offset(headCenter.x - headR * 0.22f, headCenter.y - headR * 0.64f))
        drawCircle(hairColor, radius = headR * 0.32f, center = Offset(headCenter.x + headR * 0.22f, headCenter.y - headR * 0.64f))

        // Atlas's Cute Forehead Aviator Goggles
        if (character == ExplorerCharacter.ATLAS) {
            for (gx in listOf(-0.34f, 0.34f)) {
                drawCircle(Color(0xFF5AE2FF), radius = headR * 0.24f, center = Offset(headCenter.x + headR * gx, headCenter.y - headR * 0.54f))
                drawCircle(ink, radius = headR * 0.24f, center = Offset(headCenter.x + headR * gx, headCenter.y - headR * 0.54f), style = Stroke(width = 2.4f))
            }
        }

        // Giant Sparkling Toddler Eyes + Rosy Cheeks + Smile
        for (ex in listOf(-0.32f, 0.32f)) {
            val ec = Offset(headCenter.x + headR * ex, headCenter.y + headR * 0.02f)
            drawCircle(Color.White, radius = headR * 0.20f, center = ec)
            drawCircle(irisColor, radius = headR * 0.14f, center = ec)
            drawCircle(ink, radius = headR * 0.09f, center = ec)
            drawCircle(Color.White, radius = headR * 0.055f, center = Offset(ec.x - headR * 0.05f, ec.y - headR * 0.06f))
        }
        drawCircle(Color(0x78FF7C96), radius = headR * 0.16f, center = Offset(headCenter.x - headR * 0.52f, headCenter.y + headR * 0.28f))
        drawCircle(Color(0x78FF7C96), radius = headR * 0.16f, center = Offset(headCenter.x + headR * 0.52f, headCenter.y + headR * 0.28f))
        drawArc(
            color = ink,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(headCenter.x - headR * 0.24f, headCenter.y + headR * 0.22f),
            size = Size(headR * 0.48f, headR * 0.28f),
            style = Stroke(width = 2.8f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawSoccerBall(
    center: Offset,
    radius: Float,
    spinDeg: Float,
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
    // Center pentagon & radiating seams rotated with ball spin
    rotate(degrees = spinDeg, pivot = center) {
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
    }
    drawCircle(ink, radius = radius, center = center, style = Stroke(width = 3.5f))
    drawCircle(Color.White.copy(alpha = 0.85f), radius = radius * 0.20f, center = Offset(center.x - radius * 0.36f, center.y - radius * 0.36f))
}
