package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ExplorerCharacter
import com.example.data.ExplorerHat
import com.example.data.ExplorerOutfit
import com.example.data.GameSettings
import com.example.data.PetCompanion
import com.example.face.FaceProcessResult
import com.example.face.OnDeviceFaceProcessor
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SunnyGold
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterStudioDialog(
    settings: GameSettings,
    onUpdateAppearance: (charId: String, outfitId: String, hatId: String, petId: String) -> Unit,
    onCustomFaceUpdated: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var faceGateOpen by remember { mutableStateOf(false) }
    var faceToolsUnlocked by remember { mutableStateOf(false) }
    var cameraCaptureOpen by remember { mutableStateOf(false) }
    var processingFace by remember { mutableStateOf(false) }
    var faceStatusMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            processingFace = true
            faceStatusMessage = null
            scope.launch {
                when (val result = OnDeviceFaceProcessor.detectCropAndSaveFromUri(context, uri)) {
                    is FaceProcessResult.Success -> {
                        onCustomFaceUpdated(true)
                        faceStatusMessage = "Yüzün cihazda algılandı ve karaktere yerleştirildi!"
                    }
                    is FaceProcessResult.Failure -> {
                        faceStatusMessage = result.reasonTr
                    }
                }
                processingFace = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .testTag("character_studio_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ExplorerAvatarBadge(settings = settings, size = 60.dp)
                        Column {
                            Text(
                                text = "Kâşifini ve Dostunu Seç",
                                style = MaterialTheme.typography.headlineMedium,
                                color = CosmicNavy
                            )
                            Text(
                                text = "Tüm oyun modlarında aynı kâşif ve evcil dostun seninle!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("studio_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }

                HorizontalDivider()

                // Character selection (4 Cute 4-Year-Old Heroes with unique Special Skills)
                Text("1. Kâşifini Seç (4 Kahraman • Özel Yetenekli)", style = MaterialTheme.typography.titleMedium, color = CosmicNavy)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExplorerCharacter.entries.forEach { ch ->
                        val selected = settings.character == ch
                        val accentColor = when (ch) {
                            ExplorerCharacter.KAAN -> SkyHorizon
                            ExplorerCharacter.ELIF -> CoralAction
                            ExplorerCharacter.ATLAS -> SunnyGold
                            ExplorerCharacter.MINA -> BerryPurple
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shadowElevation = if (selected) 5.dp else 1.dp,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) accentColor else Color.LightGray.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    onUpdateAppearance(ch.id, settings.selectedOutfitId, settings.selectedHatId, settings.selectedPetId)
                                }
                                .testTag("char_chip_${ch.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Image(
                                        painter = painterResource(id = characterPortraitRes(ch)),
                                        contentDescription = "${ch.displayName} portresi",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .border(2.5.dp, accentColor, CircleShape)
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Seçili",
                                            tint = EmeraldGrass,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .background(Color.White, CircleShape)
                                        )
                                    }
                                }
                                Text(
                                    text = ch.displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CosmicNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ch.skillEmoji} ${ch.subtitle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SunnyGold.copy(alpha = 0.20f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${settings.character.skillEmoji} Özel Yetenek — ${settings.character.skillName}: ${settings.character.skillDescription}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CosmicNavy,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                // Outfit selection
                Text("2. Kıyafet Rengi", style = MaterialTheme.typography.titleMedium, color = CosmicNavy)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExplorerOutfit.entries.forEach { outfit ->
                        FilterChip(
                            selected = settings.outfit == outfit,
                            onClick = {
                                onUpdateAppearance(settings.selectedCharacterId, outfit.id, settings.selectedHatId, settings.selectedPetId)
                            },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(outfit.primaryColor)
                                    )
                                    Text(outfit.displayName)
                                }
                            },
                            modifier = Modifier.testTag("outfit_chip_${outfit.id}")
                        )
                    }
                }

                // Hat selection
                Text("3. Şapka", style = MaterialTheme.typography.titleMedium, color = CosmicNavy)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExplorerHat.entries.forEach { hat ->
                        FilterChip(
                            selected = settings.hat == hat,
                            onClick = {
                                onUpdateAppearance(settings.selectedCharacterId, settings.selectedOutfitId, hat.id, settings.selectedPetId)
                            },
                            label = { Text(hat.displayName) },
                            modifier = Modifier.testTag("hat_chip_${hat.id}")
                        )
                    }
                }

                // Pet Companion selection
                Text("4. Evcil Dost (Gizli Eşyaları Gösterir)", style = MaterialTheme.typography.titleMedium, color = CosmicNavy)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PetCompanion.entries.forEach { pet ->
                        FilterChip(
                            selected = settings.pet == pet,
                            onClick = {
                                onUpdateAppearance(settings.selectedCharacterId, settings.selectedOutfitId, settings.selectedHatId, pet.id)
                            },
                            label = { Text("${pet.emoji} ${pet.displayName}") },
                            modifier = Modifier.testTag("pet_chip_${pet.id}")
                        )
                    }
                }
                Text(
                    text = settings.pet.perkText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldGrass
                )

                HorizontalDivider()

                // Parent-gated On-Device Face Insertion ("Kendi Yüzün")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SkyHorizon.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Face, contentDescription = null, tint = BerryPurple)
                                Column {
                                    Text("Kendi Yüzün (Cihaz İçi ML Kit)", style = MaterialTheme.typography.titleMedium, color = CosmicNavy)
                                    Text(
                                        text = "Fotoğraf internete yüklenmez. Diğer oyuncular yalnızca hazır avatarı görür.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (!faceToolsUnlocked) {
                                Button(
                                    onClick = { faceGateOpen = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = BerryPurple),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.height(48.dp).testTag("unlock_face_gate_button")
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ebeveyn İzniyle Aç")
                                }
                            }
                        }

                        if (faceToolsUnlocked) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !processingFace,
                                    colors = ButtonDefaults.buttonColors(containerColor = SkyHorizon),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("pick_face_gallery_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Galeriden Seç")
                                }
                                Button(
                                    onClick = { cameraCaptureOpen = true },
                                    enabled = !processingFace,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("capture_face_camera_button")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Kamerayla Çek")
                                }
                            }
                        }

                        if (settings.hasCustomFace) {
                            OutlinedButton(
                                onClick = {
                                    OnDeviceFaceProcessor.deleteSavedFace(context)
                                    onCustomFaceUpdated(false)
                                    faceStatusMessage = "Kayıtlı yüz fotoğrafı cihazdan silindi."
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_face_button")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = CoralAction)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Yüz Fotoğrafını Sil", color = CoralAction)
                            }
                        }

                        if (processingFace) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text("Yüz cihazda algılanıyor...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (faceStatusMessage != null) {
                            Text(
                                text = faceStatusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CosmicNavy
                            )
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("studio_done_button")
                ) {
                    Text("Hazır!", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }

    if (faceGateOpen) {
        ParentGateDialog(
            purposeText = "Karaktere kendi yüzünü eklemek için ebeveyn onayı gerekiyor.",
            onApproved = {
                faceGateOpen = false
                faceToolsUnlocked = true
            },
            onDismiss = { faceGateOpen = false }
        )
    }

    if (cameraCaptureOpen) {
        FaceCameraCaptureDialog(
            onBitmapCaptured = { bmp ->
                cameraCaptureOpen = false
                processingFace = true
                faceStatusMessage = null
                scope.launch {
                    when (val result = OnDeviceFaceProcessor.detectCropAndSaveFromBitmap(context, bmp)) {
                        is FaceProcessResult.Success -> {
                            onCustomFaceUpdated(true)
                            faceStatusMessage = "Yüzün kameradan yakalandı ve karaktere yerleştirildi!"
                        }
                        is FaceProcessResult.Failure -> {
                            faceStatusMessage = result.reasonTr
                        }
                    }
                    processingFace = false
                }
            },
            onDismiss = { cameraCaptureOpen = false }
        )
    }
}

@Composable
private fun FaceCameraCaptureDialog(
    onBitmapCaptured: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var useFrontCamera by remember { mutableStateOf(true) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Yüzünü Çerçeveye Yerleştir", style = MaterialTheme.typography.headlineMedium, color = CosmicNavy)

                if (hasCameraPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx -> PreviewView(ctx).also { previewViewRef = it } },
                            update = { previewView ->
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                                cameraProviderFuture.addListener(
                                    {
                                        try {
                                            val provider = cameraProviderFuture.get()
                                            val preview = Preview.Builder().build().also {
                                                it.setSurfaceProvider(previewView.surfaceProvider)
                                            }
                                            val selector = if (useFrontCamera) {
                                                CameraSelector.DEFAULT_FRONT_CAMERA
                                            } else {
                                                CameraSelector.DEFAULT_BACK_CAMERA
                                            }
                                            provider.unbindAll()
                                            provider.bindToLifecycle(lifecycleOwner, selector, preview)
                                        } catch (_: Exception) {
                                        }
                                    },
                                    ContextCompat.getMainExecutor(context)
                                )
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .size(135.dp)
                                .border(3.dp, SunnyGold, CircleShape)
                        )
                    }
                } else {
                    Text(
                        text = "Kamerayı açmak için izin gerekiyor.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Button(
                        onClick = { launcher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = SkyHorizon),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Kamera İzni Ver")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Vazgeç")
                    }
                    if (hasCameraPermission) {
                        OutlinedButton(
                            onClick = { useFrontCamera = !useFrontCamera },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (useFrontCamera) "Arka Kamera" else "Ön Kamera")
                        }
                        Button(
                            onClick = {
                                val bmp = previewViewRef?.bitmap
                                if (bmp != null) onBitmapCaptured(bmp)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                            modifier = Modifier.weight(1.2f).height(48.dp)
                        ) {
                            Text("Çek!")
                        }
                    }
                }
            }
        }
    }
}
