package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.social.ChatMessage
import com.example.social.ChatThread
import com.example.social.FriendEntry
import com.example.social.SafeCatalog
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SafeChatTabContent(
    currentUserId: String,
    freeChatEnabled: Boolean,
    friends: List<FriendEntry>,
    chatThreads: List<ChatThread>,
    selectedChat: ChatThread?,
    messages: List<ChatMessage>,
    onSelectFriendForChat: (FriendEntry) -> Unit,
    onSelectChatThread: (ChatThread) -> Unit,
    onSendMessage: (messageType: String, body: String) -> Unit
) {
    var freeInput by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Select friend thread
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Sohbet Edilecek Arkadaş", style = MaterialTheme.typography.titleLarge, color = CosmicNavy)
                if (friends.isEmpty()) {
                    Text(
                        text = "Sohbet etmek için önce Arkadaşlarım sekmesinden onaylı bir arkadaş ekleyin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        friends.forEach { friend ->
                            val active = selectedChat?.memberUids?.contains(friend.friendUid) == true
                            FilterChip(
                                selected = active,
                                onClick = {
                                    val existing = chatThreads.firstOrNull { friend.friendUid in it.memberUids }
                                    if (existing != null) onSelectChatThread(existing)
                                    else onSelectFriendForChat(friend)
                                },
                                label = { Text("${SafeCatalog.avatarById(friend.avatarId).badgeEmoji} ${friend.nickname}") }
                            )
                        }
                    }
                }
            }
        }

        if (selectedChat != null) {
            // Messages feed
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (messages.isEmpty()) {
                        Text(
                            text = "Merhaba demek için aşağıdaki hazır cümlelere veya emojilere dokun!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        messages.takeLast(25).forEach { msg ->
                            val mine = msg.senderUid == currentUserId
                            val timeText = msg.createdAt?.toDate()?.let { fmt.format(it) } ?: ""
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (mine) SkyHorizon else Color(0xFFEAF2FA)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = "${msg.senderNickname} ${if (timeText.isNotEmpty()) "• $timeText" else ""}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (mine) Color.White.copy(alpha = 0.85f) else CosmicNavy.copy(alpha = 0.7f)
                                        )
                                        Text(
                                            text = msg.body,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (mine) Color.White else CosmicNavy
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Always-on Safe Emojis & Preset Phrases
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Hızlı Emojiler", style = MaterialTheme.typography.titleMedium, color = CosmicNavy)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SafeCatalog.QUICK_EMOJIS.forEach { emoji ->
                            Button(
                                onClick = { onSendMessage("preset", emoji) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE8F4FF), contentColor = CosmicNavy),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(emoji, fontSize = 20.sp)
                            }
                        }
                    }

                    Text("Güvenli Hazır Cümleler", style = MaterialTheme.typography.titleMedium, color = CosmicNavy)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SafeCatalog.PRESET_PHRASES.forEachIndexed { idx, phrase ->
                            AssistChip(
                                onClick = { onSendMessage("preset", phrase) },
                                label = { Text(phrase) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("preset_phrase_$idx")
                            )
                        }
                    }

                    // Free-text bar (locked unless parent enabled)
                    if (freeChatEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = freeInput,
                                onValueChange = { if (it.length <= 160) freeInput = it },
                                label = { Text("Mesaj yaz (küfür/link/numara engelli)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("free_chat_input")
                            )
                            Button(
                                onClick = {
                                    onSendMessage("free_text", freeInput)
                                    freeInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("send_free_chat_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gönder")
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SkyHorizon.copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = SkyHorizon)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Serbest yazı sohbeti Ebeveyn Kontrolü'nden kapalı. Yalnızca hazır cümleler ve emojiler gönderilebilir.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CosmicNavy
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
