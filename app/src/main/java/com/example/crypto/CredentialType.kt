package com.example.crypto

enum class CredentialType(val label: String) {
    PIN("PIN"),
    PASSWORD("Password"),
    PATTERN("Pattern")
}

object CredentialUtils {
    const val PATTERN_PREFIX = "PATTERN:"

    fun patternToString(nodes: List<Int>): String {
        return "$PATTERN_PREFIX${nodes.joinToString("-")}"
    }

    fun stringToPattern(str: String): List<Int> {
        if (!str.startsWith(PATTERN_PREFIX)) return emptyList()
        return str.removePrefix(PATTERN_PREFIX)
            .split("-")
            .mapNotNull { it.toIntOrNull() }
    }

    fun isPattern(str: String): Boolean = str.startsWith(PATTERN_PREFIX)
}
