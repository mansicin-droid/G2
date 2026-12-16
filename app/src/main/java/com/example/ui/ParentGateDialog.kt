package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import kotlin.random.Random

@Composable
fun ParentGateDialog(
    purposeText: String,
    onApproved: () -> Unit,
    onDismiss: () -> Unit
) {
    val pair = remember {
        val a = Random.nextInt(4, 9)
        val b = Random.nextInt(4, 9)
        a to b
    }
    val expected = pair.first * pair.second
    var answerText by remember { mutableStateOf("") }
    var wrongAttempt by remember { mutableStateOf(false) }

    fun submit() {
        val parsed = answerText.trim().toIntOrNull()
        if (parsed == expected) {
            onApproved()
        } else {
            wrongAttempt = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("parent_gate_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SkyHorizon.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = CosmicNavy,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(30.dp)
                    )
                }

                Text(
                    text = "Ebeveyn Kapısı",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CosmicNavy
                )
                Text(
                    text = purposeText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "${pair.first} × ${pair.second} = ?",
                        style = MaterialTheme.typography.headlineLarge,
                        color = CosmicNavy,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }

                OutlinedTextField(
                    value = answerText,
                    onValueChange = {
                        answerText = it.filter { ch -> ch.isDigit() }.take(3)
                        wrongAttempt = false
                    },
                    label = { Text("Sonucu yazın") },
                    singleLine = true,
                    isError = wrongAttempt,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parent_gate_input")
                )

                if (wrongAttempt) {
                    Text(
                        text = "Yanlış cevap, lütfen tekrar deneyin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoralAction
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("parent_gate_cancel")
                    ) {
                        Text("Vazgeç", style = MaterialTheme.typography.titleMedium)
                    }
                    Button(
                        onClick = { submit() },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(54.dp)
                            .testTag("parent_gate_confirm")
                    ) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Onayla", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}
