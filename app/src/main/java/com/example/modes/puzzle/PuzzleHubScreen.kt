package com.example.modes.puzzle

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundEffect
import com.example.data.GameSettings
import com.example.data.PetCompanion
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SunnyGold
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.random.Random

private enum class PuzzleTab {
    MEMORY,
    SLIDER
}

private data class MemoryCard(
    val id: Int,
    val symbol: String,
    val matched: Boolean = false
)

@Composable
fun PuzzleHubScreen(
    settings: GameSettings,
    onPlaySound: (SoundEffect) -> Unit,
    onCompleted: (stars: Int) -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler { onExitToMenu() }

    var activeTab by remember { mutableStateOf(PuzzleTab.MEMORY) }
    var solvedStars by remember { mutableIntStateOf(0) }
    var showWinCard by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFCCE7FF))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_puzzle_cosmos_bg_1797601151046),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(Color(0x66192B68), Color(0x443B64B8), Color(0x771E1B52)))
                )
                .safeDrawingPadding()
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = CosmicNavy) {
                    IconButton(onClick = onExitToMenu, modifier = Modifier.testTag("puzzle_home_button")) {
                        Icon(Icons.Rounded.Home, contentDescription = "Ana Menü", tint = Color.White)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { activeTab = PuzzleTab.MEMORY; showWinCard = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activeTab == PuzzleTab.MEMORY) BerryPurple else Color.White,
                            contentColor = if (activeTab == PuzzleTab.MEMORY) Color.White else CosmicNavy
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.height(48.dp).testTag("tab_memory")
                    ) { Text("🃏 Yıldız Hafıza", style = MaterialTheme.typography.titleMedium) }

                    Button(
                        onClick = { activeTab = PuzzleTab.SLIDER; showWinCard = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (activeTab == PuzzleTab.SLIDER) SkyHorizon else Color.White,
                            contentColor = if (activeTab == PuzzleTab.SLIDER) Color.White else CosmicNavy
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.height(48.dp).testTag("tab_slider")
                    ) { Text("🧩 Kaydırmalı Bulmaca", style = MaterialTheme.typography.titleMedium) }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (activeTab == PuzzleTab.MEMORY) {
                    MemoryGamePane(
                        hasPet = settings.pet != PetCompanion.NONE,
                        petEmoji = settings.pet.emoji,
                        onPlaySound = onPlaySound,
                        onWin = { stars ->
                            solvedStars = stars
                            showWinCard = true
                            onPlaySound(SoundEffect.VICTORY)
                            onCompleted(stars)
                        }
                    )
                } else {
                    SlidingPuzzlePane(
                        hasPet = settings.pet != PetCompanion.NONE,
                        petEmoji = settings.pet.emoji,
                        onPlaySound = onPlaySound,
                        onWin = { stars ->
                            solvedStars = stars
                            showWinCard = true
                            onPlaySound(SoundEffect.VICTORY)
                            onCompleted(stars)
                        }
                    )
                }
            }
        }

        if (showWinCard) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp,
                    modifier = Modifier.widthIn(max = 400.dp).padding(16.dp).testTag("puzzle_victory_card")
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
                                    tint = if (i < solvedStars) SunnyGold else Color(0xFFD5E1EE),
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                        Text("Harika Zihin Kâşifi!", style = MaterialTheme.typography.headlineMedium, color = CosmicNavy)
                        Text("Bulmacayı tamamladın! +$solvedStars Yıldız", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { showWinCard = false },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Kapat") }
                            Button(
                                onClick = onExitToMenu,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Menü") }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun MemoryGamePane(
    hasPet: Boolean,
    petEmoji: String,
    onPlaySound: (SoundEffect) -> Unit,
    onWin: (Int) -> Unit
) {
    val symbols = remember { listOf("🌟", "🚀", "🪐", "🌈", "🍀", "🐉") }
    var cards by remember { mutableStateOf(buildShuffledCards(symbols)) }
    var firstIdx by remember { mutableIntStateOf(-1) }
    var secondIdx by remember { mutableIntStateOf(-1) }
    var moves by remember { mutableIntStateOf(0) }
    var hintIdx by remember { mutableIntStateOf(-1) }
    var won by remember { mutableStateOf(false) }

    fun reset() {
        cards = buildShuffledCards(symbols)
        firstIdx = -1
        secondIdx = -1
        moves = 0
        hintIdx = -1
        won = false
    }

    LaunchedEffect(firstIdx, secondIdx) {
        if (firstIdx >= 0 && secondIdx >= 0) {
            delay(550L)
            val c1 = cards[firstIdx]
            val c2 = cards[secondIdx]
            if (c1.symbol == c2.symbol) {
                onPlaySound(SoundEffect.PUZZLE_MATCH)
                cards = cards.mapIndexed { idx, card ->
                    if (idx == firstIdx || idx == secondIdx) card.copy(matched = true) else card
                }
                if (!won && cards.all { it.matched }) {
                    won = true
                    val stars = when {
                        moves <= 8 -> 3
                        moves <= 12 -> 2
                        else -> 1
                    }
                    onWin(stars)
                }
            }
            firstIdx = -1
            secondIdx = -1
            hintIdx = -1
        }
    }

    Row(
        modifier = Modifier.fillMaxSize().widthIn(max = 880.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 4 x 3 Card Grid
        Column(
            modifier = Modifier.weight(1.6f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (r in 0 until 3) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (c in 0 until 4) {
                        val idx = r * 4 + c
                        val card = cards[idx]
                        val revealed = card.matched || idx == firstIdx || idx == secondIdx
                        val hinted = idx == hintIdx
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = when {
                                card.matched -> EmeraldGrass.copy(alpha = 0.90f)
                                revealed -> Color.White
                                hinted -> SunnyGold
                                else -> CosmicNavy
                            },
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(
                                    width = 2.5.dp,
                                    color = when {
                                        card.matched -> Color.White
                                        hinted -> Color.White
                                        revealed -> SkyHorizon
                                        else -> SunnyGold.copy(alpha = 0.65f)
                                    },
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .testTag("memory_card_$idx")
                                .clickable(enabled = !revealed && secondIdx < 0) {
                                    onPlaySound(SoundEffect.BUTTON)
                                    if (firstIdx < 0) {
                                        firstIdx = idx
                                    } else if (idx != firstIdx) {
                                        secondIdx = idx
                                        moves++
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = if (revealed) card.symbol else "✦",
                                    fontSize = if (revealed) 34.sp else 28.sp,
                                    color = if (revealed) Color.Unspecified else SunnyGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Right Status & Pet Hint column
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.94f),
            modifier = Modifier.weight(0.75f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Yıldız Hafıza", style = MaterialTheme.typography.headlineMedium, color = CosmicNavy)
                    Text("Hamle: $moves", style = MaterialTheme.typography.titleLarge, color = BerryPurple)
                    Text(
                        text = "Eşleşen: ${cards.count { it.matched } / 2} / 6",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                if (hasPet) {
                    Button(
                        onClick = {
                            if (firstIdx >= 0) {
                                val targetSym = cards[firstIdx].symbol
                                hintIdx = cards.indexOfFirst { it.id != cards[firstIdx].id && !it.matched && it.symbol == targetSym }
                            } else {
                                hintIdx = cards.indexOfFirst { !it.matched }
                            }
                            onPlaySound(SoundEffect.STAR_SHARD)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SunnyGold, contentColor = CosmicNavy),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("$petEmoji İpucu")
                    }
                }

                OutlinedButton(
                    onClick = { reset() },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Karıştır")
                }
            }
        }
    }
}

@Composable
private fun SlidingPuzzlePane(
    hasPet: Boolean,
    petEmoji: String,
    onPlaySound: (SoundEffect) -> Unit,
    onWin: (Int) -> Unit
) {
    var board by remember { mutableStateOf(generateSolvable3x3()) }
    var moves by remember { mutableIntStateOf(0) }
    var hintedTile by remember { mutableIntStateOf(-1) }
    var won by remember { mutableStateOf(false) }

    fun reset() {
        board = generateSolvable3x3()
        moves = 0
        hintedTile = -1
        won = false
    }

    fun tryMove(index: Int) {
        if (won) return
        val emptyIdx = board.indexOf(0)
        val r1 = index / 3; val c1 = index % 3
        val r2 = emptyIdx / 3; val c2 = emptyIdx % 3
        if (abs(r1 - r2) + abs(c1 - c2) == 1) {
            val next = board.toMutableList()
            next[emptyIdx] = next[index]
            next[index] = 0
            board = next
            moves++
            hintedTile = -1
            onPlaySound(SoundEffect.BUTTON)
            if (board == listOf(1, 2, 3, 4, 5, 6, 7, 8, 0)) {
                won = true
                val stars = when {
                    moves <= 25 -> 3
                    moves <= 45 -> 2
                    else -> 1
                }
                onWin(stars)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxSize().widthIn(max = 820.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 3 x 3 Sliding Tile Board
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = CosmicNavy,
            modifier = Modifier.weight(1.2f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (r in 0 until 3) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in 0 until 3) {
                            val idx = r * 3 + c
                            val value = board[idx]
                            if (value == 0) {
                                Box(modifier = Modifier.weight(1f).fillMaxHeight())
                            } else {
                                val inPlace = value == idx + 1
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = when {
                                        value == hintedTile -> SunnyGold
                                        inPlace -> EmeraldGrass
                                        else -> SkyHorizon
                                    },
                                    shadowElevation = 5.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .border(2.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                                        .testTag("slider_tile_$value")
                                        .clickable { tryMove(idx) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = "$value",
                                            style = MaterialTheme.typography.displayMedium,
                                            color = if (value == hintedTile) CosmicNavy else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Info Column
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = 0.94f),
            modifier = Modifier.weight(0.9f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("1'den 8'e Sırala", style = MaterialTheme.typography.headlineMedium, color = CosmicNavy)
                    Text("Hamle: $moves", style = MaterialTheme.typography.titleLarge, color = SkyHorizon)
                    Text(
                        text = "Boşluğun yanındaki taşa dokun ve numaraları sıraya diz!",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                if (hasPet) {
                    Button(
                        onClick = {
                            val emptyIdx = board.indexOf(0)
                            val er = emptyIdx / 3; val ec = emptyIdx % 3
                            val neighbor = listOf(
                                (er - 1) to ec, (er + 1) to ec, er to (ec - 1), er to (ec + 1)
                            ).filter { (nr, nc) -> nr in 0..2 && nc in 0..2 }
                                .map { (nr, nc) -> board[nr * 3 + nc] }
                                .firstOrNull { it != 0 && board.indexOf(it) + 1 != it }
                                ?: board.first { it != 0 && board.indexOf(it) + 1 != it }
                            hintedTile = neighbor
                            onPlaySound(SoundEffect.STAR_SHARD)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SunnyGold, contentColor = CosmicNavy),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("$petEmoji İpucu Taşı")
                    }
                }

                OutlinedButton(
                    onClick = { reset() },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Yeni Bulmaca")
                }
            }
        }
    }
}

private fun buildShuffledCards(symbols: List<String>): List<MemoryCard> {
    val doubled = (symbols + symbols).shuffled(Random(System.nanoTime()))
    return doubled.mapIndexed { idx, sym -> MemoryCard(id = idx, symbol = sym) }
}

private fun generateSolvable3x3(): List<Int> {
    val list = mutableListOf(1, 2, 3, 4, 5, 6, 7, 8, 0)
    var emptyIdx = 8
    var prevIdx = -1
    val rng = Random(System.nanoTime())
    repeat(28) {
        val er = emptyIdx / 3; val ec = emptyIdx % 3
        val neighbors = listOf(
            (er - 1) to ec, (er + 1) to ec, er to (ec - 1), er to (ec + 1)
        ).filter { (r, c) -> r in 0..2 && c in 0..2 }
            .map { (r, c) -> r * 3 + c }
            .filter { it != prevIdx }
        val chosen = neighbors[rng.nextInt(neighbors.size)]
        list[emptyIdx] = list[chosen]
        list[chosen] = 0
        prevIdx = emptyIdx
        emptyIdx = chosen
    }
    return list
}
