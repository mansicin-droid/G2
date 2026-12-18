package com.example.modes.boxing

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundEffect
import com.example.data.BoxingRival
import com.example.data.ExplorerCharacter
import com.example.data.GameSettings
import com.example.ui.ExplorerAvatarBadge
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SunnyGold
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class BoxSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var radius: Float,
    var color: Color
)

private data class ShockRing(
    var x: Float,
    var y: Float,
    var life: Float,
    var maxLife: Float,
    var maxRadius: Float,
    var color: Color
)

private data class ImpactStar(
    var x: Float,
    var y: Float,
    var life: Float,
    var maxLife: Float,
    var color: Color
)

@Composable
fun BoxingScreen(
    settings: GameSettings,
    onSelectCharacter: (ExplorerCharacter) -> Unit,
    onPlaySound: (SoundEffect) -> Unit,
    onHapticBounce: () -> Unit,
    onMatchCompleted: (stars: Int) -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler { onExitToMenu() }

    var selectedRival by remember { mutableStateOf(BoxingRival.ROBO_BOXER) }
    var playerEnergy by remember { mutableIntStateOf(100) }
    var botEnergy by remember { mutableIntStateOf(selectedRival.maxEnergy) }
    var skillCharge by remember { mutableIntStateOf(40) }
    var comboCount by remember { mutableIntStateOf(0) }
    var playerGuarding by remember { mutableStateOf(false) }
    var botWindup by remember { mutableStateOf(false) }
    var botDizzy by remember { mutableStateOf(false) }
    var popText by remember { mutableStateOf("Karakter ve Rakibini Seç, Maça Başla!") }
    var playerPunchReach by remember { mutableFloatStateOf(0f) }
    var botPunchReach by remember { mutableFloatStateOf(0f) }
    var screenShake by remember { mutableFloatStateOf(0f) }
    var hitFlashBot by remember { mutableFloatStateOf(0f) }
    var hitFlashPlayer by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(false) }
    var earnedStars by remember { mutableIntStateOf(0) }
    var matchNonce by remember { mutableIntStateOf(0) }

    val sparks = remember { mutableStateListOf<BoxSpark>() }
    val rings = remember { mutableStateListOf<ShockRing>() }
    val impactStars = remember { mutableStateListOf<ImpactStar>() }

    val animPlayerPunch by animateFloatAsState(
        targetValue = playerPunchReach,
        animationSpec = spring(stiffness = 650f, dampingRatio = 0.55f),
        label = "PlayerPunch"
    )
    val animBotPunch by animateFloatAsState(
        targetValue = botPunchReach,
        animationSpec = spring(stiffness = 550f, dampingRatio = 0.58f),
        label = "BotPunch"
    )

    fun spawnBurst(normX: Float, normY: Float, color: Color, count: Int, shake: Float) {
        screenShake = maxOf(screenShake, shake)
        rings.add(ShockRing(normX, normY, 0.36f, 0.36f, 0.24f, color))
        impactStars.add(ImpactStar(normX, normY, 0.28f, 0.28f, color))
        if (normX > 0.5f) hitFlashBot = 1f else hitFlashPlayer = 1f
        val rng = Random(System.nanoTime())
        repeat(count) { i ->
            val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + rng.nextFloat() * 0.4f
            val speed = 0.25f + rng.nextFloat() * 0.55f
            sparks.add(
                BoxSpark(
                    x = normX,
                    y = normY,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 0.12f,
                    life = 0.42f + rng.nextFloat() * 0.25f,
                    maxLife = 0.65f,
                    radius = 7f + rng.nextFloat() * 9f,
                    color = if (i % 2 == 0) color else SunnyGold
                )
            )
        }
    }

    fun resetMatch(newRival: BoxingRival = selectedRival) {
        selectedRival = newRival
        playerEnergy = 100
        botEnergy = newRival.maxEnergy
        skillCharge = 40
        comboCount = 0
        playerGuarding = false
        botWindup = false
        botDizzy = false
        playerPunchReach = 0f
        botPunchReach = 0f
        screenShake = 0f
        hitFlashBot = 0f
        hitFlashPlayer = 0f
        sparks.clear()
        rings.clear()
        impactStars.clear()
        finished = false
        earnedStars = 0
        popText = "${settings.character.displayName} vs ${newRival.displayName}!"
        matchNonce++
    }

    fun finishMatch(playerWon: Boolean) {
        if (finished) return
        finished = true
        val stars = when {
            playerWon && playerEnergy >= 65 -> 3
            playerWon -> 2
            else -> 1
        }
        earnedStars = stars
        spawnBurst(0.55f, 0.45f, SunnyGold, 28, 18f)
        onPlaySound(SoundEffect.VICTORY)
        onMatchCompleted(stars)
    }

    fun playerStrike(mode: String) {
        if (finished) return
        playerGuarding = false
        val ch = settings.character
        val isSpecial = mode == "SPECIAL"
        val isLeft = mode == "LEFT"

        if (isSpecial) {
            if (skillCharge < 100) return
            skillCharge = 0
            when (ch) {
                ExplorerCharacter.KAAN -> {
                    val dmg = 34
                    botEnergy = (botEnergy - dmg).coerceAtLeast(0)
                    botDizzy = true
                    botWindup = false
                    playerPunchReach = 1.55f
                    popText = "🌟 KAAN: YILDIZ DALGA YUMRUĞU! +$dmg"
                    spawnBurst(0.64f, 0.42f, SunnyGold, 24, 20f)
                }
                ExplorerCharacter.ELIF -> {
                    val dmg = 30
                    botEnergy = (botEnergy - dmg).coerceAtLeast(0)
                    comboCount += 4
                    playerPunchReach = 1.45f
                    popText = "🧲 ELİF: IŞILTI SERİ KOMBO x4! +$dmg"
                    spawnBurst(0.64f, 0.44f, Color(0xFFFF6EC7), 24, 16f)
                }
                ExplorerCharacter.ATLAS -> {
                    val dmg = 42
                    botEnergy = (botEnergy - dmg).coerceAtLeast(0)
                    botDizzy = true
                    playerPunchReach = 1.70f
                    popText = "🚀 ATLAS: SÜPER ROKET PATLAMASI! +$dmg"
                    spawnBurst(0.66f, 0.42f, Color(0xFFFF7833), 28, 24f)
                }
                ExplorerCharacter.MINA -> {
                    val dmg = 22
                    botEnergy = (botEnergy - dmg).coerceAtLeast(0)
                    playerEnergy = (playerEnergy + 28).coerceAtMost(100)
                    playerPunchReach = 1.35f
                    popText = "🌈 MİNA: GÖKKUŞAĞI ŞİFA DALGASI! +28 Enerji"
                    spawnBurst(0.36f, 0.45f, EmeraldGrass, 22, 12f)
                    spawnBurst(0.64f, 0.45f, SkyHorizon, 18, 12f)
                }
            }
            onPlaySound(SoundEffect.BIG_STAR)
            onHapticBounce()
        } else {
            comboCount++
            val counterBonus = if (botWindup) 7 else 0
            val comboBonus = if (comboCount >= 3) 4 else 0
            val baseDmg = if (isLeft) 10 else 13
            val totalDmg = baseDmg + counterBonus + comboBonus
            skillCharge = (skillCharge + 22).coerceAtMost(100)
            playerPunchReach = if (isLeft) 1.0f else 1.25f
            botEnergy = (botEnergy - totalDmg).coerceAtLeast(0)

            val sparkColor = if (ch == ExplorerCharacter.ELIF) Color(0xFFFF72D2) else SunnyGold
            spawnBurst(0.64f, 0.43f, sparkColor, count = if (counterBonus > 0) 16 else 10, shake = if (counterBonus > 0) 14f else 8f)
            onPlaySound(SoundEffect.PUNCH_FOAM)
            onHapticBounce()

            popText = when {
                botWindup -> "⚡ MÜKEMMEL KARŞILIK! +$totalDmg"
                comboCount >= 3 -> "🔥 ${comboCount}x KOMBO POF! +$totalDmg"
                isLeft -> "POF! Sol Yumruk +$totalDmg"
                else -> "BOM! Sağ Yumruk +$totalDmg"
            }
            if (botWindup) {
                botDizzy = true
                botWindup = false
            }
        }

        if (botEnergy == 0) {
            finishMatch(playerWon = true)
        }
    }

    // Visual frame ticker for particles, breathing, shockwaves & screen shake
    LaunchedEffect(Unit) {
        var lastNs = withFrameNanos { it }
        while (true) {
            val nowNs = withFrameNanos { it }
            val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
            lastNs = nowNs
            animTime += dt
            screenShake = (screenShake - 48f * dt).coerceAtLeast(0f)
            hitFlashBot = (hitFlashBot - 6.5f * dt).coerceAtLeast(0f)
            hitFlashPlayer = (hitFlashPlayer - 6.5f * dt).coerceAtLeast(0f)

            val itS = sparks.listIterator()
            while (itS.hasNext()) {
                val s = itS.next()
                s.life -= dt
                if (s.life <= 0f) {
                    itS.remove()
                } else {
                    s.x += s.vx * dt
                    s.y += s.vy * dt
                    s.vy += 0.65f * dt
                }
            }
            val itR = rings.listIterator()
            while (itR.hasNext()) {
                val r = itR.next()
                r.life -= dt
                if (r.life <= 0f) itR.remove()
            }
            val itStar = impactStars.listIterator()
            while (itStar.hasNext()) {
                val st = itStar.next()
                st.life -= dt
                if (st.life <= 0f) itStar.remove()
            }
        }
    }

    LaunchedEffect(playerPunchReach) {
        if (playerPunchReach > 0f) {
            delay(150L)
            playerPunchReach = 0f
        }
    }
    LaunchedEffect(botPunchReach) {
        if (botPunchReach > 0f) {
            delay(180L)
            botPunchReach = 0f
        }
    }

    // Rival Bot AI Loop scaled by Rival's speedFactor
    LaunchedEffect(matchNonce, finished, selectedRival) {
        while (!finished) {
            val waitMs = (1650L / selectedRival.speedFactor).toLong()
            delay(waitMs)
            if (finished) break
            if (botDizzy) {
                botDizzy = false
                popText = "${selectedRival.displayName} başını sallıyor!"
                continue
            }
            botWindup = true
            popText = "${selectedRival.displayName} hazırlanıyor! Kalkan tut!"
            delay((820L / selectedRival.speedFactor).toLong())
            if (finished) break
            if (botWindup) {
                botWindup = false
                botPunchReach = 1.15f
                onPlaySound(SoundEffect.PUNCH_FOAM)
                if (playerGuarding) {
                    skillCharge = (skillCharge + 28).coerceAtMost(100)
                    spawnBurst(0.38f, 0.45f, SkyHorizon, 12, 8f)
                    popText = "🛡️ KALKAN SEKTİRDİ! +28 Skil Enerjisi!"
                } else {
                    comboCount = 0
                    playerEnergy = (playerEnergy - selectedRival.attackPower).coerceAtLeast(0)
                    spawnBurst(0.32f, 0.44f, selectedRival.gloveColor, 12, 11f)
                    popText = "BOİNG! Yumuşak eldiven değdi!"
                    if (playerEnergy == 0) {
                        finishMatch(playerWon = false)
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14214A))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_boxing_arena_bg_1797601151213),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x7A0D183A), Color(0x3819316E), Color(0x900B1330))
                    )
                )
                .safeDrawingPadding()
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD: Home + Energy Bars + Quick Character & Rival Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = CosmicNavy.copy(alpha = 0.80f)) {
                    IconButton(onClick = onExitToMenu, modifier = Modifier.testTag("boxing_home_button")) {
                        Icon(Icons.Rounded.Home, contentDescription = "Ana Menü", tint = Color.White)
                    }
                }

                // Player Energy + Hero Quick Switch
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExplorerAvatarBadge(settings = settings, size = 38.dp, showPetBadge = false)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${settings.character.skillEmoji} ${settings.character.displayName} ($playerEnergy)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CosmicNavy
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ExplorerCharacter.entries.forEach { ch ->
                                        val isSel = ch == settings.character
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSel) SunnyGold else Color(0xFFE6EEF8),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(28.dp)
                                                .clickable {
                                                    onSelectCharacter(ch)
                                                    onPlaySound(SoundEffect.BUTTON)
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(ch.skillEmoji, fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                            }
                            LinearProgressIndicator(
                                progress = { playerEnergy / 100f },
                                color = EmeraldGrass,
                                trackColor = Color(0xFFE0ECF8),
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }

                // Rival Bot Energy + Rival Switcher
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                BoxingRival.entries.forEach { rival ->
                                    val isSel = rival == selectedRival
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) rival.bodyColor else Color(0xFFEAEFF8),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                resetMatch(rival)
                                                onPlaySound(SoundEffect.BUTTON)
                                            }
                                    ) {
                                        Text(
                                            text = rival.badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSel) Color.White else CosmicNavy,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${selectedRival.displayName} ($botEnergy)",
                                style = MaterialTheme.typography.titleMedium,
                                color = CoralAction
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        LinearProgressIndicator(
                            progress = { botEnergy.toFloat() / selectedRival.maxEnergy.toFloat() },
                            color = selectedRival.bodyColor,
                            trackColor = Color(0xFFFFE4E0),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            // Center Dynamic Cartoon Arena with Shockwaves, Particles & Camera Shake
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val shakeX = if (screenShake > 0.2f) sin(animTime * 68f) * screenShake else 0f
                    val shakeY = if (screenShake > 0.2f) cos(animTime * 57f) * screenShake * 0.7f else 0f
                    val ink = Color(0xFF121D3D)

                    // Sweeping Overhead Arena Spotlight Beams
                    for ((beamX, phaseOffset, tint) in listOf(
                        Triple(0.24f, 0f, Color(0x367AE3FF)),
                        Triple(0.76f, 2.1f, Color(0x36FFE382))
                    )) {
                        val sway = sin(animTime * 1.4f + phaseOffset) * (w * 0.14f)
                        val beamPath = Path().apply {
                            moveTo(w * beamX, 0f)
                            lineTo(w * 0.5f + sway - w * 0.18f, h * 0.72f)
                            lineTo(w * 0.5f + sway + w * 0.18f, h * 0.72f)
                            close()
                        }
                        drawPath(
                            path = beamPath,
                            brush = Brush.verticalGradient(listOf(tint, Color.Transparent))
                        )
                    }

                    // Animated Stadium Crowd Silhouettes cheering behind ring
                    val crowdCount = 22
                    for (c in 0 until crowdCount) {
                        val cx = w * (0.04f + c * 0.92f / (crowdCount - 1))
                        val hop = kotlin.math.abs(sin(animTime * 4.5f + c * 0.9f)) * (h * 0.025f)
                        val cy = h * 0.53f - hop
                        drawCircle(Color(0xBB101B3C), radius = h * 0.032f, center = Offset(cx, cy))
                        drawRoundRect(
                            color = if (c % 3 == 0) Color(0xAA264588) else Color(0xBB15234E),
                            topLeft = Offset(cx - h * 0.036f, cy + h * 0.02f),
                            size = Size(h * 0.072f, h * 0.07f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                    }

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x55FFF4B8), Color(0x227BD4FF), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.42f),
                            radius = h * 0.72f
                        ),
                        radius = h * 0.72f,
                        center = Offset(w * 0.5f, h * 0.42f)
                    )

                    // 3D Perspective Ring Apron & Mat
                    val ringTop = h * 0.56f + shakeY
                    val ringBot = h * 0.94f + shakeY
                    val matPath = Path().apply {
                        moveTo(w * 0.14f + shakeX, ringTop)
                        lineTo(w * 0.86f + shakeX, ringTop)
                        lineTo(w * 0.93f + shakeX, ringBot - h * 0.08f)
                        lineTo(w * 0.07f + shakeX, ringBot - h * 0.08f)
                        close()
                    }
                    // Apron front skirt
                    drawRoundRect(
                        color = Color(0xFF254B8E),
                        topLeft = Offset(w * 0.07f + shakeX, ringBot - h * 0.11f),
                        size = Size(w * 0.86f, h * 0.12f),
                        cornerRadius = CornerRadius(22f, 22f)
                    )
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(w * 0.07f + shakeX, ringBot - h * 0.11f),
                        size = Size(w * 0.86f, h * 0.12f),
                        cornerRadius = CornerRadius(22f, 22f),
                        style = Stroke(width = 4.5f)
                    )
                    // Bright gradient mat
                    drawPath(
                        path = matPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFF66C9FF), Color(0xFF3E95EC)),
                            startY = ringTop,
                            endY = ringBot
                        )
                    )
                    drawPath(path = matPath, color = ink, style = Stroke(width = 5f, join = StrokeJoin.Round))

                    // Center ring star emblem
                    drawOval(
                        color = Color(0x44FFFFFF),
                        topLeft = Offset(w * 0.38f + shakeX, h * 0.65f + shakeY),
                        size = Size(w * 0.24f, h * 0.14f)
                    )
                    drawOval(
                        color = SunnyGold.copy(alpha = 0.75f),
                        topLeft = Offset(w * 0.38f + shakeX, h * 0.65f + shakeY),
                        size = Size(w * 0.24f, h * 0.14f),
                        style = Stroke(width = 4f)
                    )

                    // Rear Corner Turnbuckle Posts & Triple Ring Ropes
                    val ropeColors = listOf(CoralAction, SunnyGold, Color.White)
                    for ((idx, ry) in listOf(0.36f, 0.45f, 0.54f).withIndex()) {
                        drawLine(
                            color = ink,
                            start = Offset(w * 0.13f + shakeX, h * ry + shakeY),
                            end = Offset(w * 0.87f + shakeX, h * ry + shakeY),
                            strokeWidth = 9.5f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = ropeColors[idx],
                            start = Offset(w * 0.13f + shakeX, h * ry + shakeY),
                            end = Offset(w * 0.87f + shakeX, h * ry + shakeY),
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                    }
                    for (side in listOf(0.13f to SkyHorizon, 0.87f to CoralAction)) {
                        val postX = w * side.first + shakeX
                        drawRoundRect(
                            color = side.second,
                            topLeft = Offset(postX - h * 0.025f, h * 0.32f + shakeY),
                            size = Size(h * 0.05f, h * 0.28f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = ink,
                            topLeft = Offset(postX - h * 0.025f, h * 0.32f + shakeY),
                            size = Size(h * 0.05f, h * 0.28f),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(width = 4f)
                        )
                    }

                    // ================= PLAYER HERO FIGHTER (LEFT) =================
                    val bobP = sin(animTime * 5.2f) * (h * 0.016f)
                    val px = w * 0.31f + animPlayerPunch * (w * 0.16f) + shakeX
                    val py = h * 0.46f + bobP + shakeY

                    // Ground shadow
                    drawOval(
                        color = Color(0x4409122B),
                        topLeft = Offset(px - h * 0.20f, h * 0.72f + shakeY),
                        size = Size(h * 0.40f, h * 0.085f)
                    )

                    // Character-specific cape / jetpack flame behind torso
                    when (settings.character) {
                        ExplorerCharacter.ATLAS -> {
                            val flame = h * (0.07f + 0.02f * sin(animTime * 22f))
                            drawRoundRect(
                                color = Color(0xFF47608E),
                                topLeft = Offset(px - h * 0.18f, py - h * 0.03f),
                                size = Size(h * 0.10f, h * 0.18f),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                            drawCircle(Color(0xFFFF7A1A), radius = flame, center = Offset(px - h * 0.15f, py + h * 0.16f))
                            drawCircle(SunnyGold, radius = flame * 0.55f, center = Offset(px - h * 0.15f, py + h * 0.15f))
                        }
                        ExplorerCharacter.MINA -> {
                            val cape = Path().apply {
                                moveTo(px - h * 0.05f, py - h * 0.03f)
                                lineTo(px - h * 0.26f, py + h * 0.16f + bobP * 0.6f)
                                lineTo(px - h * 0.10f, py + h * 0.21f)
                                close()
                            }
                            drawPath(cape, Brush.linearGradient(listOf(Color(0xFFFF6EC7), Color(0xFF7B61FF), SkyHorizon)))
                            drawPath(cape, ink, style = Stroke(width = 4f, join = StrokeJoin.Round))
                        }
                        ExplorerCharacter.ELIF -> {
                            val cape = Path().apply {
                                moveTo(px - h * 0.05f, py - h * 0.02f)
                                lineTo(px - h * 0.24f, py + h * 0.17f + bobP * 0.6f)
                                lineTo(px - h * 0.09f, py + h * 0.20f)
                                close()
                            }
                            drawPath(cape, Color(0xFFFF4D9E))
                            drawPath(cape, ink, style = Stroke(width = 4f, join = StrokeJoin.Round))
                        }
                        ExplorerCharacter.KAAN -> {
                            val cape = Path().apply {
                                moveTo(px - h * 0.05f, py - h * 0.02f)
                                lineTo(px - h * 0.24f, py + h * 0.17f + bobP * 0.6f)
                                lineTo(px - h * 0.09f, py + h * 0.20f)
                                close()
                            }
                            drawPath(cape, SunnyGold)
                            drawPath(cape, ink, style = Stroke(width = 4f, join = StrokeJoin.Round))
                        }
                    }

                    // Short Chunky Toddler Legs & Sneakers
                    for (legSide in listOf(-1f, 1f)) {
                        val lx = px + legSide * h * 0.062f
                        drawRoundRect(
                            color = Color(0xFF284688),
                            topLeft = Offset(lx - h * 0.042f, py + h * 0.105f),
                            size = Size(h * 0.084f, h * 0.095f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        drawRoundRect(
                            color = ink,
                            topLeft = Offset(lx - h * 0.042f, py + h * 0.105f),
                            size = Size(h * 0.084f, h * 0.095f),
                            cornerRadius = CornerRadius(14f, 14f),
                            style = Stroke(width = 4f)
                        )
                        drawOval(
                            color = Color.White,
                            topLeft = Offset(lx - h * 0.046f, py + h * 0.18f),
                            size = Size(h * 0.125f, h * 0.056f)
                        )
                        drawOval(
                            color = ink,
                            topLeft = Offset(lx - h * 0.046f, py + h * 0.18f),
                            size = Size(h * 0.125f, h * 0.056f),
                            style = Stroke(width = 3.5f)
                        )
                    }

                    // Rear guard glove
                    drawCartoonGlove(
                        center = Offset(px + h * 0.105f, py + h * 0.06f),
                        radius = h * 0.072f,
                        baseColor = if (playerGuarding) SkyHorizon else Color(0xFFFFB627),
                        ink = ink,
                        cuffRight = false
                    )

                    // Compact Chubby Toddler Hoodie Torso + Belt
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.45f), settings.outfit.primaryColor),
                            center = Offset(px - h * 0.03f, py - h * 0.01f),
                            radius = h * 0.18f
                        ),
                        radius = h * 0.128f,
                        center = Offset(px, py + h * 0.042f)
                    )
                    drawCircle(color = settings.outfit.primaryColor, radius = h * 0.128f, center = Offset(px, py + h * 0.042f), alpha = 0.55f)
                    drawCircle(color = ink, radius = h * 0.128f, center = Offset(px, py + h * 0.042f), style = Stroke(width = 4.5f))
                    // Championship belt
                    drawRoundRect(
                        color = SunnyGold,
                        topLeft = Offset(px - h * 0.115f, py + h * 0.095f),
                        size = Size(h * 0.23f, h * 0.038f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(px - h * 0.115f, py + h * 0.095f),
                        size = Size(h * 0.23f, h * 0.038f),
                        cornerRadius = CornerRadius(10f, 10f),
                        style = Stroke(width = 3.5f)
                    )

                    // Hair Buns / Pigtails for Elif & Mina (behind head)
                    val hairCol = when (settings.character) {
                        ExplorerCharacter.ELIF -> Color(0xFF4A2B1D)
                        ExplorerCharacter.MINA -> Color(0xFF7B3EC4)
                        ExplorerCharacter.ATLAS -> Color(0xFF233252)
                        ExplorerCharacter.KAAN -> Color(0xFF42281A)
                    }
                    if (settings.character == ExplorerCharacter.ELIF || settings.character == ExplorerCharacter.MINA) {
                        drawCircle(hairCol, radius = h * 0.072f, center = Offset(px - h * 0.135f, py - h * 0.175f))
                        drawCircle(ink, radius = h * 0.072f, center = Offset(px - h * 0.135f, py - h * 0.175f), style = Stroke(width = 4f))
                        drawCircle(Color(0xFFFF6B9D), radius = h * 0.025f, center = Offset(px - h * 0.105f, py - h * 0.145f))
                    }

                    // Big Adorable 4-Year-Old Head (~1:2 chibi proportion)
                    val headCenter = Offset(px, py - h * 0.135f)
                    val headR = h * 0.162f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFECE0), Color(0xFFFFCBA4)),
                            center = Offset(headCenter.x - h * 0.03f, headCenter.y - h * 0.04f),
                            radius = headR * 1.35f
                        ),
                        radius = headR,
                        center = headCenter
                    )
                    drawCircle(ink, radius = headR, center = headCenter, style = Stroke(width = 4.5f))

                    // Fluffy Toddler Hair Cap & Bangs
                    drawArc(
                        color = hairCol,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(headCenter.x - headR * 1.02f, headCenter.y - headR * 1.06f),
                        size = Size(headR * 2.04f, headR * 1.28f)
                    )
                    drawCircle(hairCol, radius = headR * 0.34f, center = Offset(headCenter.x + headR * 0.32f, headCenter.y - headR * 0.68f))
                    drawCircle(hairCol, radius = headR * 0.28f, center = Offset(headCenter.x - headR * 0.12f, headCenter.y - headR * 0.72f))

                    // Forehead Aviator Goggles for Atlas (eyes stay visible and cute!)
                    if (settings.character == ExplorerCharacter.ATLAS) {
                        drawRoundRect(
                            color = Color(0xFF28B8FF),
                            topLeft = Offset(headCenter.x - headR * 0.32f, headCenter.y - headR * 0.76f),
                            size = Size(headR * 0.96f, headR * 0.38f),
                            cornerRadius = CornerRadius(14f, 14f)
                        )
                        drawRoundRect(
                            color = ink,
                            topLeft = Offset(headCenter.x - headR * 0.32f, headCenter.y - headR * 0.76f),
                            size = Size(headR * 0.96f, headR * 0.38f),
                            cornerRadius = CornerRadius(14f, 14f),
                            style = Stroke(width = 3.5f)
                        )
                    }

                    // Giant Sparkling Puppy Eyes (Sclera + Iris + Pupil + Catchlight)
                    val irisCol = when (settings.character) {
                        ExplorerCharacter.ELIF -> Color(0xFF2E7D32)
                        ExplorerCharacter.MINA -> Color(0xFF6A3FA0)
                        ExplorerCharacter.ATLAS -> Color(0xFF1565C0)
                        ExplorerCharacter.KAAN -> Color(0xFF5D3A1A)
                    }
                    drawOval(
                        Color.White,
                        topLeft = Offset(headCenter.x + h * 0.032f, headCenter.y - h * 0.048f),
                        size = Size(h * 0.060f, h * 0.070f)
                    )
                    drawOval(
                        ink,
                        topLeft = Offset(headCenter.x + h * 0.032f, headCenter.y - h * 0.048f),
                        size = Size(h * 0.060f, h * 0.070f),
                        style = Stroke(width = 2.6f)
                    )
                    drawCircle(irisCol, radius = h * 0.024f, center = Offset(headCenter.x + h * 0.065f, headCenter.y - h * 0.012f))
                    drawCircle(ink, radius = h * 0.014f, center = Offset(headCenter.x + h * 0.066f, headCenter.y - h * 0.012f))
                    drawCircle(Color.White, radius = h * 0.009f, center = Offset(headCenter.x + h * 0.072f, headCenter.y - h * 0.024f))

                    // Cute Button Nose, Rosy Blush Cheek & Joyful Toddler Smile
                    drawCircle(Color(0xFFFFA58F), radius = h * 0.014f, center = Offset(headCenter.x + h * 0.132f, headCenter.y + h * 0.015f))
                    drawOval(
                        Color(0x80FF7892),
                        topLeft = Offset(headCenter.x + h * 0.018f, headCenter.y + h * 0.028f),
                        size = Size(h * 0.062f, h * 0.038f)
                    )
                    drawArc(
                        color = ink,
                        startAngle = 12f,
                        sweepAngle = 148f,
                        useCenter = false,
                        topLeft = Offset(headCenter.x + h * 0.025f, headCenter.y + h * 0.032f),
                        size = Size(h * 0.080f, h * 0.050f),
                        style = Stroke(width = 4.2f, cap = StrokeCap.Round)
                    )

                    // Guard shield dome
                    if (playerGuarding) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x557AE3FF), Color(0x2200A6FF)),
                                center = Offset(px + h * 0.07f, py),
                                radius = h * 0.29f
                            ),
                            radius = h * 0.29f,
                            center = Offset(px + h * 0.07f, py)
                        )
                        drawCircle(
                            color = SkyHorizon,
                            radius = h * 0.29f,
                            center = Offset(px + h * 0.07f, py),
                            style = Stroke(width = 6f)
                        )
                    }

                    // Hit-flash white overlay on player when struck
                    if (hitFlashPlayer > 0.05f) {
                        drawCircle(
                            color = Color.White.copy(alpha = hitFlashPlayer * 0.55f),
                            radius = h * 0.18f,
                            center = Offset(px, py)
                        )
                    }

                    // Articulated Flexing Arm + Front Oversized Foam Boxing Glove
                    val gloveX = px + h * 0.21f + animPlayerPunch * (h * 0.23f)
                    val gloveY = if (playerGuarding) py - h * 0.06f else py + h * 0.02f
                    drawCartoonArm(
                        shoulder = Offset(px + h * 0.04f, py + h * 0.02f),
                        glove = Offset(gloveX, gloveY),
                        sleeveColor = settings.outfit.primaryColor,
                        skinColor = Color(0xFFFFC79E),
                        thickness = h * 0.058f,
                        ink = ink
                    )
                    if (animPlayerPunch > 0.18f) {
                        for (t in 1..3) {
                            drawLine(
                                color = SunnyGold.copy(alpha = 0.7f - t * 0.18f),
                                start = Offset(gloveX - h * (0.08f + t * 0.06f), gloveY + (t - 2) * h * 0.04f),
                                end = Offset(gloveX - h * 0.04f, gloveY + (t - 2) * h * 0.04f),
                                strokeWidth = 6f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    drawCartoonGlove(
                        center = Offset(gloveX, gloveY),
                        radius = h * 0.105f,
                        baseColor = if (playerGuarding) SkyHorizon else SunnyGold,
                        ink = ink,
                        cuffRight = false
                    )

                    // ================= RIVAL BOT FIGHTER (RIGHT) =================
                    val bobB = sin(animTime * 4.8f + 1.5f) * (h * 0.016f)
                    val bx = w * 0.69f - animBotPunch * (w * 0.16f) + shakeX
                    val by = h * 0.46f + bobB + shakeY
                    val rivalCoreColor = if (botWindup) Color(0xFFFF8A33) else selectedRival.bodyColor

                    // Ground shadow
                    drawOval(
                        color = Color(0x4409122B),
                        topLeft = Offset(bx - h * 0.20f, h * 0.72f + shakeY),
                        size = Size(h * 0.40f, h * 0.085f)
                    )

                    // Robot Legs
                    for (legSide in listOf(-1f, 1f)) {
                        val lx = bx + legSide * h * 0.075f
                        drawRoundRect(
                            color = Color(0xFF4F6286),
                            topLeft = Offset(lx - h * 0.045f, by + h * 0.14f),
                            size = Size(h * 0.09f, h * 0.12f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = ink,
                            topLeft = Offset(lx - h * 0.045f, by + h * 0.14f),
                            size = Size(h * 0.09f, h * 0.12f),
                            cornerRadius = CornerRadius(10f, 10f),
                            style = Stroke(width = 4f)
                        )
                        drawRoundRect(
                            color = rivalCoreColor,
                            topLeft = Offset(lx - h * 0.065f, by + h * 0.23f),
                            size = Size(h * 0.12f, h * 0.05f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        drawRoundRect(
                            color = ink,
                            topLeft = Offset(lx - h * 0.065f, by + h * 0.23f),
                            size = Size(h * 0.12f, h * 0.05f),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(width = 3.5f)
                        )
                    }

                    // Rival Chassis Torso + Power Core
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), rivalCoreColor)),
                        topLeft = Offset(bx - h * 0.165f, by - h * 0.10f),
                        size = Size(h * 0.33f, h * 0.28f),
                        cornerRadius = CornerRadius(44f, 44f)
                    )
                    drawRoundRect(
                        color = rivalCoreColor,
                        topLeft = Offset(bx - h * 0.165f, by - h * 0.10f),
                        size = Size(h * 0.33f, h * 0.28f),
                        cornerRadius = CornerRadius(44f, 44f),
                        alpha = 0.45f
                    )
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(bx - h * 0.165f, by - h * 0.10f),
                        size = Size(h * 0.33f, h * 0.28f),
                        cornerRadius = CornerRadius(44f, 44f),
                        style = Stroke(width = 4.5f)
                    )
                    drawCircle(Color(0xFF8EF6FF), radius = h * 0.048f, center = Offset(bx, by + h * 0.04f))
                    drawCircle(ink, radius = h * 0.048f, center = Offset(bx, by + h * 0.04f), style = Stroke(width = 3.5f))

                    // Robot Antenna
                    drawLine(
                        color = ink,
                        start = Offset(bx, by - h * 0.26f),
                        end = Offset(bx, by - h * 0.33f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = if (botWindup) Color(0xFFFF5533) else SunnyGold,
                        radius = h * 0.026f,
                        center = Offset(bx, by - h * 0.34f)
                    )

                    // Robot Head Dome + LED Visor
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFCCE1FA))),
                        topLeft = Offset(bx - h * 0.135f, by - h * 0.27f),
                        size = Size(h * 0.27f, h * 0.20f),
                        cornerRadius = CornerRadius(38f, 38f)
                    )
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(bx - h * 0.135f, by - h * 0.27f),
                        size = Size(h * 0.27f, h * 0.20f),
                        cornerRadius = CornerRadius(38f, 38f),
                        style = Stroke(width = 4.5f)
                    )
                    drawRoundRect(
                        color = CosmicNavy,
                        topLeft = Offset(bx - h * 0.11f, by - h * 0.21f),
                        size = Size(h * 0.165f, h * 0.072f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    // Expressive LED Visor Eyes
                    val ledColor = when {
                        botDizzy -> SunnyGold
                        botWindup -> Color(0xFFFF5D3B)
                        else -> Color(0xFF3BF2FF)
                    }
                    if (botDizzy) {
                        drawCircle(ledColor, radius = h * 0.017f, center = Offset(bx - h * 0.06f, by - h * 0.175f), style = Stroke(width = 3f))
                        drawCircle(ledColor, radius = h * 0.017f, center = Offset(bx + h * 0.005f, by - h * 0.175f), style = Stroke(width = 3f))
                    } else {
                        drawCircle(ledColor, radius = h * 0.016f, center = Offset(bx - h * 0.06f, by - h * 0.175f))
                        drawCircle(ledColor, radius = h * 0.016f, center = Offset(bx + h * 0.005f, by - h * 0.175f))
                    }

                    // Dizzy Orbiting Stars above rival when countered!
                    if (botDizzy) {
                        for (sIdx in 0 until 4) {
                            val a = animTime * 7f + sIdx * 1.57f
                            drawCircle(
                                color = SunnyGold,
                                radius = h * 0.026f,
                                center = Offset(bx + cos(a) * h * 0.15f, by - h * 0.34f + sin(a) * h * 0.045f)
                            )
                            drawCircle(
                                color = ink,
                                radius = h * 0.026f,
                                center = Offset(bx + cos(a) * h * 0.15f, by - h * 0.34f + sin(a) * h * 0.045f),
                                style = Stroke(width = 2.5f)
                            )
                        }
                    }

                    // Rival Hit-Flash White Overlay
                    if (hitFlashBot > 0.05f) {
                        drawCircle(
                            color = Color.White.copy(alpha = hitFlashBot * 0.58f),
                            radius = h * 0.18f,
                            center = Offset(bx, by)
                        )
                    }

                    // Articulated Robot Arm + Soft Foam Glove
                    val bGloveX = bx - h * 0.21f - animBotPunch * (h * 0.23f)
                    val bGloveY = if (botWindup) by - h * 0.09f else by + h * 0.02f
                    drawCartoonArm(
                        shoulder = Offset(bx - h * 0.04f, by + h * 0.02f),
                        glove = Offset(bGloveX, bGloveY),
                        sleeveColor = rivalCoreColor,
                        skinColor = Color(0xFF9FB4D6),
                        thickness = h * 0.055f,
                        ink = ink
                    )
                    if (animBotPunch > 0.18f) {
                        for (t in 1..3) {
                            drawLine(
                                color = selectedRival.gloveColor.copy(alpha = 0.7f - t * 0.18f),
                                start = Offset(bGloveX + h * 0.04f, bGloveY + (t - 2) * h * 0.04f),
                                end = Offset(bGloveX + h * (0.08f + t * 0.06f), bGloveY + (t - 2) * h * 0.04f),
                                strokeWidth = 6f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    drawCartoonGlove(
                        center = Offset(bGloveX, bGloveY),
                        radius = h * 0.105f,
                        baseColor = selectedRival.gloveColor,
                        ink = ink,
                        cuffRight = true
                    )

                    // Comic Starburst Impact Popups
                    impactStars.forEach { st ->
                        val frac = (st.life / st.maxLife).coerceIn(0f, 1f)
                        val starR = h * (0.11f + (1f - frac) * 0.08f)
                        val cx = st.x * w
                        val cy = st.y * h
                        val starPath = Path()
                        val spikes = 10
                        for (p in 0 until spikes * 2) {
                            val ang = p * PI.toFloat() / spikes + animTime * 4f
                            val rad = if (p % 2 == 0) starR else starR * 0.50f
                            val sx = cx + cos(ang) * rad
                            val sy = cy + sin(ang) * rad
                            if (p == 0) starPath.moveTo(sx, sy) else starPath.lineTo(sx, sy)
                        }
                        starPath.close()
                        drawPath(starPath, color = st.color.copy(alpha = frac * 0.88f))
                        drawPath(starPath, color = Color.White.copy(alpha = frac), style = Stroke(width = 3.5f))
                    }

                    // Expanding Impact Shockwave Rings
                    rings.forEach { ring ->
                        val frac = 1f - (ring.life / ring.maxLife).coerceIn(0f, 1f)
                        drawCircle(
                            color = ring.color.copy(alpha = (1f - frac) * 0.85f),
                            radius = h * 0.08f + ring.maxRadius * w * frac,
                            center = Offset(ring.x * w, ring.y * h),
                            style = Stroke(width = 9f * (1f - frac) + 2f)
                        )
                    }

                    // Spark & Star Burst Particles
                    sparks.forEach { s ->
                        val alpha = (s.life / s.maxLife).coerceIn(0f, 1f)
                        drawCircle(
                            color = s.color.copy(alpha = alpha),
                            radius = s.radius * (0.4f + 0.6f * alpha),
                            center = Offset(s.x * w, s.y * h)
                        )
                    }
                }

                // Comic Impact Callout Banner
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SunnyGold,
                    shadowElevation = 6.dp,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp)
                ) {
                    Text(
                        text = popText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CosmicNavy,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            // Bottom Tactile Action Controls (Guard, Left, Right, Special Skill!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        playerGuarding = !playerGuarding
                        onPlaySound(SoundEffect.BUTTON)
                        popText = if (playerGuarding) "🛡️ Kalkan Açık! Vuruşu blokla!" else "Saldırıya Hazır!"
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (playerGuarding) SkyHorizon else CosmicNavy.copy(alpha = 0.88f)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(0.95f).height(58.dp).testTag("boxing_guard_button")
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (playerGuarding) "KALKAN AÇIK" else "KALKAN", style = MaterialTheme.typography.titleMedium)
                }

                Button(
                    onClick = { playerStrike("LEFT") },
                    colors = ButtonDefaults.buttonColors(containerColor = SunnyGold, contentColor = CosmicNavy),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f).height(58.dp).testTag("boxing_left_button")
                ) {
                    Text("🥊 SOL EL", style = MaterialTheme.typography.titleMedium)
                }

                Button(
                    onClick = { playerStrike("RIGHT") },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAction),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f).height(58.dp).testTag("boxing_right_button")
                ) {
                    Text("🥊 SAĞ EL", style = MaterialTheme.typography.titleMedium)
                }

                Button(
                    onClick = { playerStrike("SPECIAL") },
                    enabled = skillCharge >= 100,
                    colors = ButtonDefaults.buttonColors(containerColor = BerryPurple),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1.25f).height(58.dp).testTag("boxing_special_button")
                ) {
                    Text(
                        text = "${settings.character.skillEmoji} ${settings.character.skillName} (%$skillCharge)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        if (finished) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp,
                    modifier = Modifier.widthIn(max = 420.dp).padding(16.dp).testTag("boxing_victory_card")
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
                            text = if (botEnergy == 0) "Süper Boks Şampiyonu!" else "Keyifli Maçtı!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CosmicNavy
                        )
                        Text(
                            text = "${settings.character.displayName} +$earnedStars Yıldız kazandı!",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { resetMatch() },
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
}

private fun DrawScope.drawCartoonGlove(
    center: Offset,
    radius: Float,
    baseColor: Color,
    ink: Color,
    cuffRight: Boolean
) {
    val cuffX = if (cuffRight) center.x + radius * 0.45f else center.x - radius * 0.95f
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(cuffX, center.y - radius * 0.48f),
        size = Size(radius * 0.56f, radius * 0.96f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = ink,
        topLeft = Offset(cuffX, center.y - radius * 0.48f),
        size = Size(radius * 0.56f, radius * 0.96f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 3.5f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.65f), baseColor),
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.32f),
            radius = radius * 1.4f
        ),
        radius = radius,
        center = center
    )
    drawCircle(color = baseColor, radius = radius, center = center, alpha = 0.45f)
    drawCircle(color = ink, radius = radius, center = center, style = Stroke(width = 4.5f))
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = radius * 0.28f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.30f)
    )
}

private fun DrawScope.drawCartoonArm(
    shoulder: Offset,
    glove: Offset,
    sleeveColor: Color,
    skinColor: Color,
    thickness: Float,
    ink: Color
) {
    val mid = Offset(
        (shoulder.x + glove.x) * 0.5f,
        maxOf(shoulder.y, glove.y) + thickness * 0.65f
    )
    val armPath = Path().apply {
        moveTo(shoulder.x, shoulder.y)
        quadraticTo(mid.x, mid.y, glove.x, glove.y)
    }
    drawPath(armPath, color = ink, style = Stroke(width = thickness + 8f, cap = StrokeCap.Round))
    drawPath(armPath, color = skinColor, style = Stroke(width = thickness, cap = StrokeCap.Round))
    drawLine(
        color = sleeveColor,
        start = shoulder,
        end = Offset((shoulder.x + mid.x) * 0.52f, (shoulder.y + mid.y) * 0.52f),
        strokeWidth = thickness * 1.1f,
        cap = StrokeCap.Round
    )
}
