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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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

                    // Tunic shoulders
                    drawRoundRect(
                        color = outfit.primaryColor,
                        topLeft = Offset(cx - w * 0.34f, cy + h * 0.16f),
                        size = Size(w * 0.68f, h * 0.42f),
                        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
                    )

                    // Hair & Character Signature Accents
                    val hairColor = when (character) {
                        ExplorerCharacter.ELIF -> Color(0xFF4A2B1D)
                        ExplorerCharacter.MINA -> Color(0xFF7B3FA0)
                        ExplorerCharacter.ATLAS -> Color(0xFF233252)
                        ExplorerCharacter.KAAN -> Color(0xFF3A2416)
                    }
                    if (character == ExplorerCharacter.ELIF || character == ExplorerCharacter.MINA) {
                        drawCircle(hairColor, radius = w * 0.15f, center = Offset(cx - w * 0.24f, cy - h * 0.02f))
                        drawCircle(hairColor, radius = w * 0.15f, center = Offset(cx + w * 0.24f, cy - h * 0.02f))
                    }

                    // Head
                    drawCircle(
                        color = Color(0xFFFFD8B8),
                        radius = w * 0.27f,
                        center = Offset(cx, cy - h * 0.03f)
                    )

                    if (character == ExplorerCharacter.ATLAS) {
                        // Cool Rocket Pilot Visor
                        drawRoundRect(
                            color = Color(0xFF28B5FF),
                            topLeft = Offset(cx - w * 0.20f, cy - h * 0.11f),
                            size = Size(w * 0.40f, h * 0.11f),
                            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                        )
                    } else {
                        // Eyes & cheerful blush
                        drawCircle(CosmicNavy, radius = w * 0.036f, center = Offset(cx - w * 0.09f, cy - h * 0.05f))
                        drawCircle(CosmicNavy, radius = w * 0.036f, center = Offset(cx + w * 0.09f, cy - h * 0.05f))
                    }
                    drawCircle(Color(0xFFFF8F96), radius = w * 0.042f, center = Offset(cx - w * 0.15f, cy + h * 0.02f))
                    drawCircle(Color(0xFFFF8F96), radius = w * 0.042f, center = Offset(cx + w * 0.15f, cy + h * 0.02f))

                    // Hat overlay
                    when (hat) {
                        ExplorerHat.EXPLORER_CAP -> {
                            drawRoundRect(
                                color = Color(0xFFFFA928),
                                topLeft = Offset(cx - w * 0.28f, cy - h * 0.36f),
                                size = Size(w * 0.56f, h * 0.20f),
                                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                            )
                        }
                        ExplorerHat.STAR_CROWN -> {
                            drawRoundRect(
                                color = SunnyGold,
                                topLeft = Offset(cx - w * 0.24f, cy - h * 0.36f),
                                size = Size(w * 0.48f, h * 0.16f),
                                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                            )
                        }
                        ExplorerHat.AVIATOR -> {
                            drawRoundRect(
                                color = Color(0xFF42A5F5),
                                topLeft = Offset(cx - w * 0.28f, cy - h * 0.35f),
                                size = Size(w * 0.56f, h * 0.18f),
                                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                            )
                        }
                        ExplorerHat.NONE -> {
                            drawCircle(
                                color = hairColor,
                                radius = w * 0.22f,
                                center = Offset(cx, cy - h * 0.21f)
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
