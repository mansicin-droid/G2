package com.example.update

object SemVerCompare {

    fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isBlank()) return listOf(0, 0, 0)
        val parts = cleaned.split('.').mapNotNull { it.trim().toIntOrNull() }
        if (parts.isEmpty()) return listOf(0, 0, 0)
        return listOf(
            parts.getOrElse(0) { 0 },
            parts.getOrElse(1) { 0 },
            parts.getOrElse(2) { 0 }
        )
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remote = parseVersionParts(remoteTag)
        val current = parseVersionParts(currentVersion)
        for (i in 0..2) {
            if (remote[i] > current[i]) return true
            if (remote[i] < current[i]) return false
        }
        return false
    }
}
