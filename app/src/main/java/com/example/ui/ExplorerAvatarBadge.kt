package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExplorerCharacter
import com.example.data.ExplorerHat
import com.example.data.ExplorerOutfit
import com.example.data.GameSettings
import com.example.data.PetCompanion
import com.example.face.OnDeviceFaceProcessor
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.SunnyGold

@Composable
fun rememberSavedFaceBitmap(settings: GameSettings): Bitmap? {
    val context = LocalContext.current
    return remember(settings.hasCustomFace, settings.customFaceVersion) {
        if (settings.hasCustomFace) OnDeviceFaceProcessor.loadSavedFaceBitmap(context) else null
    }
}

@Composable
fun ExplorerAvatarBadge(
    settings: GameSettings,
    size: Dp = 64.dp,
    showPetBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val customBitmap = rememberSavedFaceBitmap(settings)
    val character = settings.character
    val outfit = settings.outfit
    val hat = settings.hat
    val pet = settings.pet

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(outfit.primaryColor.copy(alpha = 0.20f))
                .border(3.dp, outfit.primaryColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (customBitmap != null) {
                Image(
                    bitmap = customBitmap.asImageBitmap(),
                    contentDescription = "${character.displayName} yüz fotoğrafı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    val ink = Color(0xFF121D3D)
                    val strokeW = (w * 0.038f).coerceIn(1.6f, 3.6f)

                    // Tunic shoulders with gradient & ink outline
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(outfit.primaryColor, outfit.primaryColor.copy(alpha = 0.78f)),
                            startY = cy + h * 0.16f,
                            endY = h
                        ),
                        topLeft = Offset(cx - w * 0.34f, cy + h * 0.16f),
                        size = Size(w * 0.68f, h * 0.42f),
                        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
                    )
                    drawRoundRect(
                        color = ink,
                        topLeft = Offset(cx - w * 0.34f, cy + h * 0.16f),
                        size = Size(w * 0.68f, h * 0.42f),
                        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                        style = Stroke(width = strokeW)
                    )
                    // Collar accent badge
                    drawCircle(
                        color = outfit.accentColor,
                        radius = w * 0.065f,
                        center = Offset(cx, cy + h * 0.27f)
                    )

                    // Hair & Character Signature Accents
                    val hairColor = when (character) {
                        ExplorerCharacter.ELIF -> Color(0xFF4A2B1D)
                        ExplorerCharacter.MINA -> Color(0xFF7B3FA0)
                        ExplorerCharacter.ATLAS -> Color(0xFF233252)
                        ExplorerCharacter.KAAN -> Color(0xFF3A2416)
                    }
                    if (character == ExplorerCharacter.ELIF || character == ExplorerCharacter.MINA) {
                        drawCircle(hairColor, radius = w * 0.15f, center = Offset(cx - w * 0.24f, cy - h * 0.01f))
                        drawCircle(hairColor, radius = w * 0.15f, center = Offset(cx + w * 0.24f, cy - h * 0.01f))
                        drawCircle(ink, radius = w * 0.15f, center = Offset(cx - w * 0.24f, cy - h * 0.01f), style = Stroke(width = strokeW * 0.7f))
                        drawCircle(ink, radius = w * 0.15f, center = Offset(cx + w * 0.24f, cy - h * 0.01f), style = Stroke(width = strokeW * 0.7f))
                    }

                    // Shaded Head + Ink Outline
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFE9D6), Color(0xFFFFC599)),
                            center = Offset(cx - w * 0.08f, cy - h * 0.10f),
                            radius = w * 0.36f
                        ),
                        radius = w * 0.27f,
                        center = Offset(cx, cy - h * 0.03f)
                    )
                    drawCircle(
                        color = ink,
                        radius = w * 0.27f,
                        center = Offset(cx, cy - h * 0.03f),
                        style = Stroke(width = strokeW)
                    )

                    if (character == ExplorerCharacter.ATLAS) {
                        // Cool Rocket Pilot Visor with diagonal glint
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(Color(0xFF1995FF), Color(0xFF60E1FF))),
                            topLeft = Offset(cx - w * 0.21f, cy - h * 0.12f),
                            size = Size(w * 0.42f, h * 0.12f),
                            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                        )
                        drawRoundRect(
                            color = ink,
                            topLeft = Offset(cx - w * 0.21f, cy - h * 0.12f),
                            size = Size(w * 0.42f, h * 0.12f),
                            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                            style = Stroke(width = strokeW * 0.8f)
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.80f),
                            start = Offset(cx - w * 0.13f, cy - h * 0.09f),
                            end = Offset(cx - w * 0.05f, cy - h * 0.03f),
                            strokeWidth = strokeW * 0.7f,
                            cap = StrokeCap.Round
                        )
                    } else {
                        // Glossy cartoon eyes with specular highlights
                        for (dx in listOf(-0.09f, 0.09f)) {
                            val ec = Offset(cx + w * dx, cy - h * 0.055f)
                            drawCircle(Color.White, radius = w * 0.052f, center = ec)
                            drawCircle(ink, radius = w * 0.036f, center = ec)
                            drawCircle(Color.White, radius = w * 0.015f, center = Offset(ec.x - w * 0.012f, ec.y - h * 0.014f))
                        }
                    }
                    // Rosy cheeks & happy smile
                    drawCircle(Color(0xFFFF8F96).copy(alpha = 0.65f), radius = w * 0.042f, center = Offset(cx - w * 0.15f, cy + h * 0.03f))
                    drawCircle(Color(0xFFFF8F96).copy(alpha = 0.65f), radius = w * 0.042f, center = Offset(cx + w * 0.15f, cy + h * 0.03f))
                    drawArc(
                        color = ink,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(cx - w * 0.08f, cy + h * 0.01f),
                        size = Size(w * 0.16f, h * 0.09f),
                        style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
                    )

                    // Crisp Outlined Hat Overlay
                    when (hat) {
                        ExplorerHat.EXPLORER_CAP -> {
                            drawRoundRect(
                                color = Color(0xFFFFA928),
                                topLeft = Offset(cx - w * 0.28f, cy - h * 0.36f),
                                size = Size(w * 0.56f, h * 0.20f),
                                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                            )
                            drawRoundRect(
                                color = ink,
                                topLeft = Offset(cx - w * 0.28f, cy - h * 0.36f),
                                size = Size(w * 0.56f, h * 0.20f),
                                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                                style = Stroke(width = strokeW * 0.85f)
                            )
                            // Front visor brim
                            drawRoundRect(
                                color = Color(0xFFE57F00),
                                topLeft = Offset(cx - w * 0.22f, cy - h * 0.21f),
                                size = Size(w * 0.44f, h * 0.06f),
                                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                            )
                        }
                        ExplorerHat.STAR_CROWN -> {
                            val crownPath = Path().apply {
                                moveTo(cx - w * 0.25f, cy - h * 0.20f)
                                lineTo(cx - w * 0.23f, cy - h * 0.36f)
                                lineTo(cx - w * 0.10f, cy - h * 0.27f)
                                lineTo(cx, cy - h * 0.39f)
                                lineTo(cx + w * 0.10f, cy - h * 0.27f)
                                lineTo(cx + w * 0.23f, cy - h * 0.36f)
                                lineTo(cx + w * 0.25f, cy - h * 0.20f)
                                close()
                            }
                            drawPath(crownPath, color = SunnyGold)
                            drawPath(crownPath, color = ink, style = Stroke(width = strokeW * 0.85f, join = StrokeJoin.Round))
                            drawCircle(Color(0xFF39D7FF), radius = w * 0.036f, center = Offset(cx, cy - h * 0.26f))
                        }
                        ExplorerHat.AVIATOR -> {
                            drawRoundRect(
                                color = Color(0xFF399BFF),
                                topLeft = Offset(cx - w * 0.28f, cy - h * 0.35f),
                                size = Size(w * 0.56f, h * 0.18f),
                                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                            )
                            drawRoundRect(
                                color = ink,
                                topLeft = Offset(cx - w * 0.28f, cy - h * 0.35f),
                                size = Size(w * 0.56f, h * 0.18f),
                                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                                style = Stroke(width = strokeW * 0.85f)
                            )
                            // Twin aviator goggles on forehead
                            for (gx in listOf(-0.11f, 0.11f)) {
                                drawCircle(Color(0xFFEAF7FF), radius = w * 0.07f, center = Offset(cx + w * gx, cy - h * 0.23f))
                                drawCircle(ink, radius = w * 0.07f, center = Offset(cx + w * gx, cy - h * 0.23f), style = Stroke(width = strokeW * 0.7f))
                            }
                        }
                        ExplorerHat.NONE -> {
                            drawArc(
                                color = hairColor,
                                startAngle = 185f,
                                sweepAngle = 170f,
                                useCenter = true,
                                topLeft = Offset(cx - w * 0.27f, cy - h * 0.32f),
                                size = Size(w * 0.54f, h * 0.28f)
                            )
                            drawArc(
                                color = ink,
                                startAngle = 185f,
                                sweepAngle = 170f,
                                useCenter = false,
                                topLeft = Offset(cx - w * 0.27f, cy - h * 0.32f),
                                size = Size(w * 0.54f, h * 0.28f),
                                style = Stroke(width = strokeW * 0.85f)
                            )
                        }
                    }
                }
            }
        }

        if (showPetBadge && pet != PetCompanion.NONE) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                Text(
                    text = pet.emoji,
                    fontSize = if (size >= 60.dp) 16.sp else 12.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}
