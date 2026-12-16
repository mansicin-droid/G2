package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameSettings
import com.example.social.BlockedEntry
import com.example.social.FriendEntry
import com.example.social.FriendPairing
import com.example.social.QrCodeHelper
import com.example.social.SafeCatalog
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SunnyGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FriendsTabContent(
    settings: GameSettings,
    friends: List<FriendEntry>,
    blockedUsers: List<BlockedEntry>,
    pairings: List<FriendPairing>,
    previewedPairing: FriendPairing?,
    onCreateQrCode: () -> Unit,
    onCreateAnimalCode: () -> Unit,
    onLookupAnimalCode: (String) -> Unit,
    onQrCodeScanned: (String) -> Unit,
    onConfirmJoinRequest: () -> Unit,
    onDismissPreviewedPairing: () -> Unit,
    onApprovePairing: (FriendPairing) -> Unit,
    onCancelPairing: (String) -> Unit,
    onInviteFriend: (FriendEntry) -> Unit,
    onOpenChat: (FriendEntry) -> Unit,
    onDeleteOrBlockFriend: (FriendEntry, Boolean) -> Unit,
    onUnblockUser: (BlockedEntry) -> Unit,
    onCheckOnlineStatus: suspend (String) -> Boolean,
    onRequireParentGate: (purpose: String, onApproved: () -> Unit) -> Unit
) {
    var addPanelVisible by remember { mutableStateOf(false) }
    var scannerOpen by remember { mutableStateOf(false) }
    val selectedAnimals = remember { mutableStateListOf<String>() }
    val onlineMap = remember { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(friends) {
        for (f in friends) {
            onlineMap[f.friendUid] = onCheckOnlineStatus(f.friendUid)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Parent-gated Add Friend card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Arkadaş Ekle", style = MaterialTheme.typography.titleLarge, color = CosmicNavy)
                        Text(
                            text = "Yalnızca QR kod veya 3 hayvan resmi kodu ile, iki taraflı ebeveyn onayıyla.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            if (addPanelVisible) {
                                addPanelVisible = false
                            } else {
                                onRequireParentGate("Arkadaş ekleme bölümünü açmak için ebeveyn onayı gerekiyor.") {
                                    addPanelVisible = true
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SkyHorizon),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("toggle_add_friend_button")
                    ) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (addPanelVisible) "Gizle" else "Ekle")
                    }
                }

                if (addPanelVisible) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onCreateQrCode,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("create_qr_code_button")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("QR Oluştur")
                        }
                        Button(
                            onClick = { scannerOpen = true },
                            colors = ButtonDefaults.buttonColors(containerColor = BerryPurple),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("scan_qr_code_button")
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("QR Tara")
                        }
                    }

                    OutlinedButton(
                        onClick = onCreateAnimalCode,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_animal_code_button")
                    ) {
                        Icon(Icons.Rounded.Pets, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Uzaktaki Arkadaş İçin 3 Hayvan Kodu Oluştur (5 dk)")
                    }

                    // Active pairing codes created by this parent
                    val activePairings = pairings.filter { it.status != "completed" }
                    activePairings.forEach { pairing ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SunnyGold.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (pairing.status == "awaiting_creator") {
                                    Text(
                                        text = "${pairing.joinerNickname ?: "Bir kâşif"} arkadaş olmak istiyor!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = CosmicNavy
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onApprovePairing(pairing) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("approve_pairing_button")
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Ebeveyn Onayla")
                                        }
                                        OutlinedButton(
                                            onClick = { onCancelPairing(pairing.id) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Reddet")
                                        }
                                    }
                                } else {
                                    if (pairing.codeType == "qr") {
                                        val qrPayload = QrCodeHelper.encodePayload(pairing.id)
                                        val bmp = remember(qrPayload) { QrCodeHelper.generateQrBitmap(qrPayload, 420) }
                                        Text(
                                            text = "Tek Kullanımlık QR Kodu (5 dk): $qrPayload",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CosmicNavy
                                        )
                                        if (bmp != null) {
                                            Box(
                                                modifier = Modifier.fillMaxWidth(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "Arkadaş QR Kodu",
                                                    modifier = Modifier.size(180.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        val animals = SafeCatalog.parseAnimalCodeId(pairing.id)
                                        Text(
                                            text = "3 Hayvan Kodun (5 dk, tek kullanımlık):",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CosmicNavy
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            animals.forEach { a ->
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = a.badgeColor.copy(alpha = 0.25f)
                                                ) {
                                                    Text(
                                                        text = "${a.emoji} ${a.label}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onCancelPairing(pairing.id) },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Kodu İptal Et")
                                    }
                                }
                            }
                        }
                    }

                    // Enter friend's 3-animal code
                    Text(
                        text = "Arkadaşının 3 Hayvan Kodunu Gir (Kalan deneme: ${(5 - settings.failedAnimalAttempts).coerceIn(0, 5)}):",
                        style = MaterialTheme.typography.titleMedium,
                        color = CosmicNavy
                    )
                    if (selectedAnimals.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedAnimals.forEach { id ->
                                val item = SafeCatalog.animalById(id)
                                if (item != null) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = SkyHorizon.copy(alpha = 0.14f)) {
                                        Text(
                                            text = "${item.emoji} ${item.label}",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SafeCatalog.ANIMAL_CATALOG.forEach { animal ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    if (selectedAnimals.size < 3) {
                                        selectedAnimals.add(animal.id)
                                    }
                                },
                                label = { Text("${animal.emoji} ${animal.label}") },
                                modifier = Modifier.testTag("animal_chip_${animal.id}")
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { selectedAnimals.clear() },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Temizle")
                        }
                        Button(
                            onClick = {
                                if (selectedAnimals.size == 3) {
                                    val codeId = "AN_${selectedAnimals[0]}_${selectedAnimals[1]}_${selectedAnimals[2]}"
                                    onLookupAnimalCode(codeId)
                                    selectedAnimals.clear()
                                }
                            },
                            enabled = selectedAnimals.size == 3,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("submit_animal_code_button")
                        ) {
                            Text("Kodu Gönder")
                        }
                    }

                    // Previewed pairing confirmation (side 2 parent check)
                    if (previewedPairing != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = EmeraldGrass.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${previewedPairing.creatorNickname} ile arkadaşlık isteği gönderilsin mi?",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CosmicNavy
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onDismissPreviewedPairing,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Text("İptal")
                                    }
                                    Button(
                                        onClick = onConfirmJoinRequest,
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("confirm_send_friend_request")
                                    ) {
                                        Text("Evet, Gönder")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Approved Friends list
        Text(
            text = "Onaylı Arkadaşlar (${friends.size})",
            style = MaterialTheme.typography.titleLarge,
            color = CosmicNavy
        )
        if (friends.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Henüz onaylı arkadaşın yok. Yukarıdan ebeveyn onayıyla QR veya 3 hayvan koduyla ekleyebilirsin.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            friends.forEach { friend ->
                val avatar = SafeCatalog.avatarById(friend.avatarId)
                val isOnline = onlineMap[friend.friendUid] == true
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("friend_card_${friend.friendUid}")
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = avatar.accentColor.copy(alpha = 0.22f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(avatar.badgeEmoji, fontSize = 24.sp)
                                    }
                                }
                                Column {
                                    Text(friend.nickname, style = MaterialTheme.typography.titleLarge, color = CosmicNavy)
                                    Text(
                                        text = if (isOnline) "● Çevrimiçi" else "○ Çevrimdışı",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isOnline) EmeraldGrass else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        onRequireParentGate("${friend.nickname} kişisini silmek için ebeveyn onayı gerekiyor.") {
                                            onDeleteOrBlockFriend(friend, false)
                                        }
                                    },
                                    modifier = Modifier.testTag("delete_friend_${friend.friendUid}")
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Arkadaşı Sil", tint = CoralAction)
                                }
                                IconButton(
                                    onClick = {
                                        onRequireParentGate("${friend.nickname} kişisini engellemek için ebeveyn onayı gerekiyor.") {
                                            onDeleteOrBlockFriend(friend, true)
                                        }
                                    },
                                    modifier = Modifier.testTag("block_friend_${friend.friendUid}")
                                ) {
                                    Icon(Icons.Rounded.Block, contentDescription = "Engelle", tint = CoralAction)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onInviteFriend(friend) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("invite_friend_${friend.friendUid}")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Oyuna Davet Et")
                            }
                            OutlinedButton(
                                onClick = { onOpenChat(friend) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("chat_friend_${friend.friendUid}")
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sohbet")
                            }
                        }
                    }
                }
            }
        }

        if (blockedUsers.isNotEmpty()) {
            Text(
                text = "Engellenenler (${blockedUsers.size})",
                style = MaterialTheme.typography.titleMedium,
                color = CosmicNavy
            )
            blockedUsers.forEach { b ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CoralAction.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(b.nickname, style = MaterialTheme.typography.bodyLarge, color = CosmicNavy)
                        OutlinedButton(
                            onClick = {
                                onRequireParentGate("Engeli kaldırmak için ebeveyn onayı gerekiyor.") {
                                    onUnblockUser(b)
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Engeli Kaldır")
                        }
                    }
                }
            }
        }
    }

    if (scannerOpen) {
        QrScannerDialog(
            onCodeScanned = { codeId ->
                scannerOpen = false
                onQrCodeScanned(codeId)
            },
            onDismiss = { scannerOpen = false }
        )
    }
}
