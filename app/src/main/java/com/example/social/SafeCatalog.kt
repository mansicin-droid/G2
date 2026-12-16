package com.example.social

import androidx.compose.ui.graphics.Color

data class AvatarOption(
    val id: String,
    val label: String,
    val badgeEmoji: String,
    val accentColor: Color
)

data class AnimalCodeItem(
    val id: String,
    val label: String,
    val emoji: String,
    val badgeColor: Color
)

object SafeCatalog {

    val PRESET_NICKNAMES: List<String> = listOf(
        "Cesur Kartal",
        "Hızlı Tilki",
        "Yıldız Gezgini",
        "Neşeli Panda",
        "Bulut Kâşifi",
        "Gökkuşağı Pilotu",
        "Orman Dostu",
        "Zümrüt Kaptan",
        "Minik Astronot",
        "Parlak Kuyruk"
    )

    val AVATARS: List<AvatarOption> = listOf(
        AvatarOption("avatar_kaan", "Kâşif Kaan", "🧭", Color(0xFF2B8DFF)),
        AvatarOption("avatar_yildiz", "Yıldız Kâşifi", "⭐", Color(0xFFFFB300)),
        AvatarOption("avatar_tilki", "Orman Tilkisi", "🦊", Color(0xFFFF7043)),
        AvatarOption("avatar_panda", "Uzay Pandası", "🐼", Color(0xFF4CAF50)),
        AvatarOption("avatar_baykus", "Bilge Baykuş", "🦉", Color(0xFF7E57C2)),
        AvatarOption("avatar_bot", "Robo Kâşif", "🤖", Color(0xFF00ACC1))
    )

    fun avatarById(id: String): AvatarOption =
        AVATARS.firstOrNull { it.id == id } ?: AVATARS.first()

    val ANIMAL_CATALOG: List<AnimalCodeItem> = listOf(
        AnimalCodeItem("kedi", "Kedi", "🐱", Color(0xFFFFB74D)),
        AnimalCodeItem("kopek", "Köpek", "🐶", Color(0xFFA1887F)),
        AnimalCodeItem("tilki", "Tilki", "🦊", Color(0xFFFF7043)),
        AnimalCodeItem("baykus", "Baykuş", "🦉", Color(0xFF9575CD)),
        AnimalCodeItem("kurbaga", "Kurbağa", "🐸", Color(0xFF66BB6A)),
        AnimalCodeItem("tavsan", "Tavşan", "🐰", Color(0xFFF48FB1)),
        AnimalCodeItem("panda", "Panda", "🐼", Color(0xFF78909C)),
        AnimalCodeItem("aslan", "Aslan", "🦁", Color(0xFFFFCA28)),
        AnimalCodeItem("penguen", "Penguen", "🐧", Color(0xFF4FC3F7)),
        AnimalCodeItem("koala", "Koala", "🐨", Color(0xFF90A4AE)),
        AnimalCodeItem("ari", "Arı", "🐝", Color(0xFFFFD54F)),
        AnimalCodeItem("balina", "Balina", "🐳", Color(0xFF42A5F5))
    )

    fun animalById(id: String): AnimalCodeItem? =
        ANIMAL_CATALOG.firstOrNull { it.id == id }

    fun parseAnimalCodeId(codeId: String): List<AnimalCodeItem> {
        if (!codeId.startsWith("AN_")) return emptyList()
        return codeId.removePrefix("AN_").split("_").mapNotNull(::animalById)
    }

    val QUICK_EMOJIS: List<String> = listOf("👋", "🚀", "⭐", "🎉", "🚩", "😄", "👍", "❤️")

    val PRESET_PHRASES: List<String> = listOf(
        "Merhaba dostum! 👋",
        "Haydi adaya uçalım! 🚀",
        "Harika atlayış! ⭐",
        "Beni bekle, geliyorum! 🏃",
        "Çok iyi oynadın! 🎉",
        "Bayrağa ulaştım! 🚩",
        "Tekrar oynayalım mı? 🌟",
        "Görüşürüz kâşif! 👋"
    )
}
