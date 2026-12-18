package com.example.data

import androidx.compose.ui.graphics.Color

enum class ExplorerCharacter(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val skillName: String,
    val skillEmoji: String,
    val skillDescription: String
) {
    KAAN(
        id = "kaan",
        displayName = "Kaan",
        subtitle = "Cesur Gökada Kâşifi",
        skillName = "Yıldız Dalga",
        skillEmoji = "🌟",
        skillDescription = "Ekstra yüksek zıplar ve boksta şok dalgası atar."
    ),
    ELIF(
        id = "elif",
        displayName = "Elif",
        subtitle = "Yıldız Mıknatısı",
        skillName = "Işıltı Çekimi",
        skillEmoji = "🧲",
        skillDescription = "Yakındaki yıldızları çeker ve boksta hızlı seri yumruk atar."
    ),
    ATLAS(
        id = "atlas",
        displayName = "Atlas",
        subtitle = "Roket Pilotu",
        skillName = "Roket İtici",
        skillEmoji = "🚀",
        skillDescription = "Daha hızlı koşar ve boksta dev roket yumruğu savurur."
    ),
    MINA(
        id = "mina",
        displayName = "Mina",
        subtitle = "Gökkuşağı Akrobatı",
        skillName = "Gökkuşağı Kalkanı",
        skillEmoji = "🌈",
        skillDescription = "Havada süzülür ve boksta kalkanla enerjisini yeniler."
    );

    companion object {
        fun fromId(id: String): ExplorerCharacter = entries.firstOrNull { it.id == id } ?: KAAN
    }
}

enum class BoxingRival(
    val id: String,
    val displayName: String,
    val badgeText: String,
    val bodyColor: Color,
    val gloveColor: Color,
    val maxEnergy: Int,
    val attackPower: Int,
    val speedFactor: Float
) {
    ROBO_BOXER("robo", "🤖 Boksör Robo", "Başlangıç", Color(0xFF38BDF8), Color(0xFFFF6B57), 100, 9, 1.0f),
    LIGHTNING_BOT("lightning", "⚡ Şimşek Bot", "Hızlı", Color(0xFFA855F7), Color(0xFFFFC82C), 120, 11, 1.28f),
    GOLEM_BOT("golem", "🛡️ Dev Golem Bot", "Güçlü", Color(0xFF10B981), Color(0xFFFF7833), 150, 14, 0.88f)
}

enum class ExplorerOutfit(
    val id: String,
    val displayName: String,
    val primaryColor: Color,
    val accentColor: Color,
    val glR: Float,
    val glG: Float,
    val glB: Float
) {
    SKY_BLUE("sky", "Mavi Kâşif", Color(0xFF2E9BFF), Color(0xFFFFD036), 0.18f, 0.60f, 0.98f),
    EMERALD("emerald", "Zümrüt Doğa", Color(0xFF28B86A), Color(0xFFFFB74D), 0.16f, 0.74f, 0.42f),
    CORAL("coral", "Mercan Yıldız", Color(0xFFFF6A4D), Color(0xFF33B5FF), 0.98f, 0.42f, 0.30f),
    GALAXY("galaxy", "Mor Galaksi", Color(0xFF8C52FF), Color(0xFF4CE3B5), 0.56f, 0.34f, 0.96f);

    companion object {
        fun fromId(id: String): ExplorerOutfit = entries.firstOrNull { it.id == id } ?: SKY_BLUE
    }
}

enum class ExplorerHat(val id: String, val displayName: String) {
    EXPLORER_CAP("cap", "Kâşif Şapkası"),
    STAR_CROWN("crown", "Yıldız Tacı"),
    AVIATOR("aviator", "Pilot Başlığı"),
    NONE("none", "Şapkasız");

    companion object {
        fun fromId(id: String): ExplorerHat = entries.firstOrNull { it.id == id } ?: EXPLORER_CAP
    }
}

enum class PetCompanion(val id: String, val displayName: String, val emoji: String, val perkText: String) {
    ROBOT_CAT("robot_cat", "Robot Kedi", "🐱", "Gizli yıldız taşlarını radarla gösterir"),
    MINI_DRAGON("mini_dragon", "Mini Ejderha", "🐉", "Gizli hazinelere süzülerek yol gösterir"),
    NONE("none", "Dostsuz", "✨", "İstersen evcil dost seçebilirsin");

    companion object {
        fun fromId(id: String): PetCompanion = entries.firstOrNull { it.id == id } ?: ROBOT_CAT
    }
}

enum class IslandDecorType(
    val id: String,
    val displayName: String,
    val emoji: String,
    val costStars: Int,
    val accent: Color
) {
    TREE_PINE("tree_pine", "Çam Ağacı", "🌲", 0, Color(0xFF2EAD58)),
    FLOWER_RING("flower_ring", "Çiçek Kümesi", "🌸", 0, Color(0xFFFF6B9E)),
    TRAMPOLINE("trampoline", "Mantar Trambolin", "🍄", 2, Color(0xFFFF5C4D)),
    STAR_FOUNTAIN("star_fountain", "Yıldız Çeşmesi", "⛲", 3, Color(0xFF38B6FF)),
    CLOUD_BENCH("cloud_bench", "Bulut Bankı", "☁️", 2, Color(0xFF8DD7FF)),
    GLOW_LANTERN("glow_lantern", "Gökyüzü Feneri", "🏮", 4, Color(0xFFFFC93C)),
    ROCKET_MODEL("rocket_model", "Mini Roket", "🚀", 5, Color(0xFF915EFF));

    companion object {
        fun fromId(id: String): IslandDecorType? = entries.firstOrNull { it.id == id }
    }
}

data class PlacedIslandDecor(
    val slotIndex: Int,
    val typeId: String
)

enum class GameModeId(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val is3d: Boolean = false
) {
    ADVENTURE("adventure", "3D Macera", "3 Bölüm • Gökyüzü Adaları", Color(0xFF28B86A), is3d = true),
    RACE("race", "3D Yarış", "3 Etap • Engelli Parkur", Color(0xFFFF7833), is3d = true),
    FLIGHT("flight", "3D Uzay Roketi", "3 Bölüm • Galaksi Uçuşu", Color(0xFF00A8E8), is3d = true),
    MARBLE("marble", "3D Süper Top", "3 Parkur • Denge & Zıplama", Color(0xFFEC4899), is3d = true),
    BOXING("boxing", "Boks", "Yumuşak Eldivenli Çizgi Maç", Color(0xFFEF5377), is3d = false),
    SOCCER("soccer", "Futbol", "2'ye 2 Stadyum Maçı", Color(0xFF28A7F0), is3d = false),
    PUZZLE("puzzle", "Hafıza & Bulmaca", "Kart Eşleştir & Kaydır", Color(0xFF8B54FF), is3d = false),
    ISLAND("island", "Adanı Süsle", "Yıldızlarınla Ada Kur", Color(0xFFFFB72B), is3d = false)
}

data class DailyQuestSpec(
    val id: String,
    val title: String,
    val rewardStars: Int,
    val targetMode: GameModeId
)

object DailyQuestCatalog {
    private val quests = listOf(
        DailyQuestSpec("q_adventure", "İsteğe Bağlı: 3D Macera'da 1 bölüm bitir", 2, GameModeId.ADVENTURE),
        DailyQuestSpec("q_race", "İsteğe Bağlı: 3D Engelli Yarışı bitir", 2, GameModeId.RACE),
        DailyQuestSpec("q_flight", "İsteğe Bağlı: 3D Uzay Roketi ile halkalardan geç", 2, GameModeId.FLIGHT),
        DailyQuestSpec("q_marble", "İsteğe Bağlı: 3D Süper Top parkurunu tamamla", 2, GameModeId.MARBLE),
        DailyQuestSpec("q_soccer", "İsteğe Bağlı: Futbol maçında gol at", 2, GameModeId.SOCCER),
        DailyQuestSpec("q_puzzle", "İsteğe Bağlı: Hafıza veya bulmacayı çöz", 2, GameModeId.PUZZLE),
        DailyQuestSpec("q_boxing", "İsteğe Bağlı: Yumuşak eldiven boksu oyna", 2, GameModeId.BOXING),
        DailyQuestSpec("q_island", "İsteğe Bağlı: Adana yeni bir süs yerleştir", 2, GameModeId.ISLAND)
    )

    fun questForDate(dayIso: String): DailyQuestSpec {
        val hash = dayIso.fold(0) { acc, ch -> (acc * 31 + ch.code) and 0x7FFFFFFF }
        return quests[hash % quests.size]
    }
}
