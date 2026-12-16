package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SunnyGold
import kotlin.math.cos
import kotlin.math.sin

private data class TutorialPage(
    val title: String,
    val body: String,
    val voiceText: String
)

private val tutorialPages = listOf(
    TutorialPage(
        title = "Sol Çubukla Yürü!",
        body = "Ekranın solundaki kontrol çubuğunu istediğin yöne sürükle. Sağdaki HIZLAN düğmesiyle koşabilirsin!",
        voiceText = "Merhaba kâşif! Ekranın solundaki çubuğu sürükleyerek yürüyebilir, sağdaki hızlan düğmesiyle koşabilirsin."
    ),
    TutorialPage(
        title = "Zıpla, Trambolin ve Rüzgâr!",
        body = "Büyük ZIPLA düğmesine bas! Havada bir kez daha zıplayabilir, mantar trambolinlerden ve rüzgâr tünelinden yükselebilirsin.",
        voiceText = "Büyük zıpla düğmesine basarak engelleri aş. Mantar trambolinler ve rüzgâr tüneli seni gökyüzüne çıkarır!"
    ),
    TutorialPage(
        title = "3 Yıldızı Topla ve Bayrağı Aç!",
        body = "Adalardaki 3 Büyük Yıldızı bul, bayraklara dokun ve gökyüzü kapısına ulaş. Düşersen balonla bayrağa dönersin!",
        voiceText = "Adalardaki üç büyük yıldızı topla, bayrakları aç ve gökyüzü kapısına ulaş. Hiç korkma, düşersen balonla geri dönersin!"
    )
)

@Composable
fun TutorialOverlay(
    soundEnabled: Boolean,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onFinish: () -> Unit
) {
    var pageIndex by remember { mutableIntStateOf(0) }
    val page = tutorialPages[pageIndex]

    LaunchedEffect(pageIndex, soundEnabled) {
        if (soundEnabled) {
            onSpeak(page.voiceText)
        }
    }

    DisposableEffect(Unit) {
        onDispose { onStopSpeak() }
    }

    BackHandler {
        onStopSpeak()
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicNavy.copy(alpha = 0.72f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = maxWidth >= 560.dp
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = if (isLandscape) 680.dp else 520.dp)
                    .fillMaxWidth()
                    .testTag("tutorial_overlay")
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Nasıl Oynanır? (${pageIndex + 1}/3)",
                            style = MaterialTheme.typography.titleMedium,
                            color = SkyHorizon
                        )
                        IconButton(
                            onClick = { onSpeak(page.voiceText) },
                            modifier = Modifier.testTag("tutorial_replay_voice")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = "Sesli anlatımı tekrar dinle",
                                tint = CosmicNavy
                            )
                        }
                    }

                    if (isLandscape) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(0.95f)) {
                                TutorialIllustration(step = pageIndex)
                            }
                            Column(
                                modifier = Modifier.weight(1.15f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = page.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = CosmicNavy,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = page.body,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        TutorialIllustration(step = pageIndex)
                        Text(
                            text = page.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = CosmicNavy,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = page.body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Page dots
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(tutorialPages.size) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == pageIndex) 14.dp else 10.dp)
                                    .background(
                                        color = if (idx == pageIndex) SunnyGold else SkyHorizon.copy(alpha = 0.3f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (pageIndex > 0) {
                            OutlinedButton(
                                onClick = { pageIndex-- },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("tutorial_prev_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Geri", style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        Button(
                            onClick = {
                                if (pageIndex < tutorialPages.lastIndex) {
                                    pageIndex++
                                } else {
                                    onStopSpeak()
                                    onFinish()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (pageIndex == tutorialPages.lastIndex) EmeraldGrass else SkyHorizon
                            ),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(52.dp)
                                .testTag("tutorial_next_button")
                        ) {
                            Text(
                                text = if (pageIndex == tutorialPages.lastIndex) "Anladım, Başla!" else "İleri",
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (pageIndex < tutorialPages.lastIndex) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialIllustration(step: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .background(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFD5EFFF), Color(0xFFF3FAFF))
                ),
                shape = RoundedCornerShape(22.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            when (step) {
                0 -> {
                    // Joystick ring & arrows
                    drawCircle(CosmicNavy.copy(alpha = 0.16f), 46.dp.toPx(), Offset(cx - 56.dp.toPx(), cy))
                    drawCircle(SkyHorizon, 22.dp.toPx(), Offset(cx - 46.dp.toPx(), cy - 10.dp.toPx()))
                    drawCircle(SunnyGold, 14.dp.toPx(), Offset(cx - 46.dp.toPx(), cy - 10.dp.toPx()))
                    // Dash pill
                    drawCircle(BerryPurple, 28.dp.toPx(), Offset(cx + 64.dp.toPx(), cy))
                    drawCircle(Color.White, 28.dp.toPx(), Offset(cx + 64.dp.toPx(), cy), style = Stroke(3.dp.toPx()))
                }
                1 -> {
                    // Mushroom trampoline + bounce arc + big jump button
                    drawCircle(CoralAction, 34.dp.toPx(), Offset(cx - 60.dp.toPx(), cy))
                    drawCircle(Color.White, 34.dp.toPx(), Offset(cx - 60.dp.toPx(), cy), style = Stroke(3.dp.toPx()))
                    // Trampoline cap
                    drawOval(
                        color = CoralAction,
                        topLeft = Offset(cx + 22.dp.toPx(), cy + 16.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size(68.dp.toPx(), 24.dp.toPx())
                    )
                    // Bounce arc
                    val arcPath = Path().apply {
                        moveTo(cx + 56.dp.toPx(), cy + 14.dp.toPx())
                        quadraticTo(cx + 76.dp.toPx(), cy - 52.dp.toPx(), cx + 96.dp.toPx(), cy - 18.dp.toPx())
                    }
                    drawPath(arcPath, SkyHorizon, style = Stroke(width = 4.dp.toPx()))
                }
                else -> {
                    // 3 Golden stars & green checkpoint flag
                    val offsets = listOf(-68.dp.toPx(), -18.dp.toPx(), 32.dp.toPx())
                    offsets.forEachIndexed { idx, ox ->
                        val sc = if (idx == 1) 24.dp.toPx() else 18.dp.toPx()
                        val sy = cy - (if (idx == 1) 14.dp.toPx() else 0f)
                        drawStarShape(Offset(cx + ox, sy), sc, SunnyGold)
                    }
                    // Flag pole + pennant
                    val fx = cx + 82.dp.toPx()
                    drawLine(CosmicNavy, Offset(fx, cy - 34.dp.toPx()), Offset(fx, cy + 36.dp.toPx()), strokeWidth = 5.dp.toPx())
                    val flagPath = Path().apply {
                        moveTo(fx, cy - 34.dp.toPx())
                        lineTo(fx + 32.dp.toPx(), cy - 22.dp.toPx())
                        lineTo(fx, cy - 10.dp.toPx())
                        close()
                    }
                    drawPath(flagPath, EmeraldGrass)
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStarShape(
    center: Offset,
    outerR: Float,
    color: Color
) {
    val innerR = outerR * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val angle = -Math.PI / 2.0 + i * Math.PI / 5.0
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}
