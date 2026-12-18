package com.example.ui

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ExplorerCharacter
import com.example.data.ExplorerHat
import com.example.data.GameSettings
import com.example.data.PetCompanion
import com.example.face.OnDeviceFaceProcessor
import com.example.ui.theme.SunnyGold

@DrawableRes
fun characterPortraitRes(character: ExplorerCharacter): Int = when (character) {
    ExplorerCharacter.KAAN -> R.drawable.img_char_kaan_1797603437500
    ExplorerCharacter.ELIF -> R.drawable.img_char_elif_1797603437438
    ExplorerCharacter.ATLAS -> R.drawable.img_char_atlas_1797603438769
    ExplorerCharacter.MINA -> R.drawable.img_char_mina_1797603440626
}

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
                .background(
                    Brush.radialGradient(
                        colors = listOf(outfit.accentColor.copy(alpha = 0.25f), outfit.primaryColor.copy(alpha = 0.38f))
                    )
                )
                .border(3.dp, outfit.primaryColor, CircleShape)
                .padding(2.dp)
                .clip(CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.90f), CircleShape),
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
                Image(
                    painter = painterResource(id = characterPortraitRes(character)),
                    contentDescription = "${character.displayName} 4 yaş kâşif portresi",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (size >= 54.dp && hat != ExplorerHat.NONE) {
            val hatIcon = when (hat) {
                ExplorerHat.EXPLORER_CAP -> "🧢"
                ExplorerHat.STAR_CROWN -> "👑"
                ExplorerHat.AVIATOR -> "🥽"
                ExplorerHat.NONE -> ""
            }
            if (hatIcon.isNotEmpty()) {
                Surface(
                    shape = CircleShape,
                    color = SunnyGold.copy(alpha = 0.95f),
                    shadowElevation = 2.dp,
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = hatIcon,
                        fontSize = if (size >= 60.dp) 13.sp else 11.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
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
