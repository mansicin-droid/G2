package com.example.social

sealed interface ChatFilterResult {
    data class Allowed(val cleanText: String) : ChatFilterResult
    data class Blocked(val reasonTurkish: String) : ChatFilterResult
}

object ChatSafetyFilter {

    private val urlRegex = Regex(
        pattern = "(https?://|www\\.|[a-zA-Z0-9-]+\\.(com|net|org|tr|io|me|gg|xyz|app|edu|gov)\\b)",
        option = RegexOption.IGNORE_CASE
    )

    private val emailRegex = Regex(
        pattern = "[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}",
        option = RegexOption.IGNORE_CASE
    )

    private val bannedWords: Set<String> = setOf(
        "aptal", "salak", "gerizekali", "mal", "ahmak", "okuz",
        "kopek", "pislik", "lanet", "defol", "gebersin", "oldur",
        "kufur", "siktir", "amk", "aq", "orospu", "pic", "yavsak",
        "got", "bok", "serefsiz", "alcak", "hayvan", "idiot",
        "stupid", "dumb", "fuck", "shit", "bitch", "asshole", "kill"
    )

    fun evaluateFreeText(rawInput: String): ChatFilterResult {
        val trimmed = rawInput.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) {
            return ChatFilterResult.Blocked("Boş mesaj gönderilemez.")
        }
        if (trimmed.length > 160) {
            return ChatFilterResult.Blocked("Mesaj en fazla 160 karakter olabilir.")
        }
        if (urlRegex.containsMatchIn(trimmed) || emailRegex.containsMatchIn(trimmed)) {
            return ChatFilterResult.Blocked("Güvenlik için bağlantı, web adresi veya e-posta gönderilemez.")
        }
        if (containsPhoneNumber(trimmed)) {
            return ChatFilterResult.Blocked("Güvenlik için telefon numarası veya uzun sayı dizisi gönderilemez.")
        }
        if (containsProfanity(trimmed)) {
            return ChatFilterResult.Blocked("Mesajda uygunsuz kelime tespit edildi. Lütfen nazik ifadeler kullan.")
        }
        return ChatFilterResult.Allowed(trimmed)
    }

    private fun containsPhoneNumber(text: String): Boolean {
        val digitsOnly = text.filter { it.isDigit() }
        if (digitsOnly.length >= 7) return true
        val groupedPhone = Regex("(\\+?\\d[\\d\\s\\-().]{5,}\\d)")
        return groupedPhone.containsMatchIn(text)
    }

    private fun containsProfanity(text: String): Boolean {
        val normalized = normalizeTurkishLeetspeak(text)
        val tokens = normalized.split(Regex("[^a-z]+")).filter { it.isNotBlank() }
        for (token in tokens) {
            if (token in bannedWords) return true
            if (bannedWords.any { bw -> bw.length >= 4 && token.contains(bw) }) return true
        }
        val compact = normalized.replace(Regex("[^a-z]"), "")
        return bannedWords.any { bw -> bw.length >= 4 && compact.contains(bw) }
    }

    private fun normalizeTurkishLeetspeak(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.lowercase()) {
            val mapped = when (ch) {
                'ç' -> 'c'
                'ğ' -> 'g'
                'ı', 'î', 'í' -> 'i'
                'ö' -> 'o'
                'ş' -> 's'
                'ü' -> 'u'
                '0' -> 'o'
                '1', '!' -> 'i'
                '3' -> 'e'
                '4', '@' -> 'a'
                '5', '$' -> 's'
                '7' -> 't'
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }
}
