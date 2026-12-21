package org.fossify.gallery.helpers

import kotlin.math.log2
import kotlin.math.roundToInt

/**
 * Lightweight, fully on-device strength estimate for a new vault secret.
 *
 * Uses character-class entropy plus penalties for dictionary words, repeats, sequences and
 * keyboard walks, but intentionally small: no dictionary
 * file, no native code, no network. The result is guidance for the person choosing a password -
 * the real offline brute-force resistance comes from Argon2 and the chosen unlock-time target.
 */
object VaultPasswordStrength {
    enum class Level {
        /** Displayed as "Very weak" / "Çok zayıf". */
        BAD,
        /** Displayed as "Weak" / "Zayıf". */
        POOR,
        /** Displayed as "Fair" / "Orta" (score 40..59). */
        WEAK,
        /** Displayed as "Strong" / "Güçlü". */
        GOOD,
        /** Displayed as "Very strong" / "Çok güçlü". */
        EXCELLENT;

        /** True only for tiers the strength bar presents as weak (Very weak / Weak). */
        val isWeak: Boolean
            get() = this == BAD || this == POOR
    }

    data class Result(val score: Int, val level: Level)

    /** Short, high-frequency passwords only. BIP-39-style wordlists are deliberately random and are NOT weak passwords. */
    private val COMMON = listOf(
        "123456", "123456789", "12345678", "1234567890", "qwerty", "qwerty123", "qwertyuiop",
        "password", "password1", "passw0rd", "p@ssw0rd", "letmein", "iloveyou", "admin", "admin123",
        "welcome", "welcome1", "monkey", "dragon", "sunshine", "princess", "football", "baseball",
        "trustno1", "master", "secret", "abc123", "abcd1234", "1q2w3e4r", "1qaz2wsx", "zaq12wsx",
        "qazwsx", "asdfgh", "asdf1234", "zxcvbnm", "1234qwer", "changeme", "computer", "internet",
        "service", "default", " guest", "test", "test123", "user", "user123", "root", "toor",
        // Türkçe yaygın olanlar
        "parola", "parola123", "sifre", "şifre", "sifre123", "şifre123", "kasa", "kasaparola",
        "guvenli", "güvenli", "hatirlamiyorum", "hatırlamıyorum", "bilmem", "parolam", "sifrem",
        "şifrem", "123456a", "qwertytr", "turkiye", "türkiye", "istanbul", "ankara", "izmir",
        "ataturk", "atatürk", "mustafa", "kemal", "fenerbahce", "fenerbahçe", "galatasaray",
        "besiktas", "beşiktaş", "trabzonspor", "bjk", "gs", "fb", "asik", "aşık", "sevdigim",
        "sevdiğim", "hayat", "yil2024", "yıl2024", "2024", "2025", "2026"
    ).map { it.trim() }.toHashSet()

    private val COMMON_PINS = setOf(
        "0000", "1111", "2222", "3333", "4444", "5555", "6666", "7777", "8888", "9999",
        "1234", "4321", "123456", "654321", "112233", "121212", "010203", "102030",
        "000000", "111111", "123123", "2580", "159753", "1478963", "2000", "1990", "2001"
    )

    fun evaluate(secret: CharArray, isPin: Boolean): Result {
        if (secret.isEmpty()) return Result(0, Level.BAD)
        return if (isPin) evaluatePin(secret) else evaluatePassword(secret)
    }

    private fun evaluatePin(chars: CharArray): Result {
        var bits = chars.size * log2(10.0)
        if (chars.all { it == chars[0] }) {
            bits = bits.coerceAtMost(2.0)
        } else if (COMMON_PINS.any { matchesExact(chars, it) }) {
            bits = bits.coerceAtMost(4.0)
        } else if (isDigitSequence(chars)) {
            bits = bits.coerceAtMost(6.0)
        } else if (containsYear(chars)) {
            bits -= 5.0
        }
        // 12 haneli tam rastgele PIN ~40 bit; 80+ = çok güçlü eşiğine ancak uzun PIN'ler ulaşır.
        val score = (bits * 2.0).roundToInt().coerceIn(0, 100)
        return Result(score, levelOf(score))
    }

    private fun evaluatePassword(chars: CharArray): Result {
        val charset = estimateCharset(chars)
        var bits = chars.size * log2(charset.toDouble())
        val normalized = normalize(chars)
        try {
            bits = applyPasswordPenalties(normalized, chars.size, bits)
        } finally {
            normalized.fill('\u0000')
        }

        val score = bits.roundToInt().coerceIn(0, 100)
        return Result(score, levelOf(score))
    }

    private fun estimateCharset(chars: CharArray): Int {
        var charset = 0
        if (chars.any { it.isLowerCase() }) charset += 26
        if (chars.any { it.isUpperCase() }) charset += 26
        if (chars.any { it.isDigit() }) charset += 10
        if (chars.any { !it.isLetterOrDigit() }) charset += 32
        return if (charset == 0) 26 else charset
    }

    private fun applyPasswordPenalties(normalized: CharArray, rawLen: Int, initialBits: Double): Double {
        var bits = initialBits
        if (normalized.size in 1..32 && COMMON.any { matchesExact(normalized, it) }) {
            bits = bits.coerceAtMost(8.0)
        } else if (COMMON.any { it.length >= 5 && containsSubstring(normalized, it) }) {
            bits -= 10.0
        }

        val longestRun = longestRepeatedRun(normalized)
        if (longestRun >= 3) bits -= (longestRun - 2) * 3.0

        if (hasSequence(normalized, 3)) bits -= 8.0
        if (hasKeyboardWalk(normalized)) bits -= 12.0
        if (containsYear(normalized)) bits -= 6.0
        if (rawLen < 8) bits = bits.coerceAtMost(22.0)

        // Sözlükeli dizilimleri cezalandır: bir sözlük kelimesi ~10-12 bit olarak ele alınır.
        // "doğru at yem" gibi 2-3 kelimelik passphrase'ler saf karakter entropisiyle
        // "çok güçlü" görünür; gerçekte çok daha zayıftır. Kelime benzeri harf bloklarını
        // ~12 bit + uzunluk fazlası ile sınırlayarak gerçekçi hale getiriyoruz.
        forEachWordRunLength(normalized) { wordLen ->
            if (wordLen >= 3) {
                val raw = wordLen * log2(26.0)
                val capped = 12.0 + maxOf(0, wordLen - 6) * 1.5
                bits -= maxOf(0.0, raw - capped)
            }
        }
        return bits
    }

    // Eşik mantığı: 80 bit ve üzeri "çok güçlü".
    private fun levelOf(score: Int) = when {
        score <= 0 -> Level.BAD
        score < 40 -> Level.POOR
        score < 60 -> Level.WEAK
        score < 80 -> Level.GOOD
        else -> Level.EXCELLENT
    }

    private fun normalize(chars: CharArray): CharArray = CharArray(chars.size) { idx ->
        when (val lower = chars[idx].lowercaseChar()) {
            '@' -> 'a'
            '0' -> 'o'
            '1' -> 'l'
            '3' -> 'e'
            '5' -> 's'
            '7' -> 't'
            '$' -> 's'
            '!' -> 'i'
            else -> lower
        }
    }

    private fun isDigitSequence(chars: CharArray): Boolean {
        if (chars.size < 3 || chars.any { !it.isDigit() }) return false
        val step = chars[1] - chars[0]
        if (step == 0) return false
        return (1 until chars.size).all { chars[it] - chars[it - 1] == step }
    }

    private fun hasSequence(chars: CharArray, minLength: Int): Boolean {
        var run = 1
        for (i in 1 until chars.size) {
            val diff = chars[i].code - chars[i - 1].code
            run = if (diff == 1 || diff == -1) run + 1 else 1
            if (run >= minLength) return true
        }
        return false
    }

    private fun hasKeyboardWalk(chars: CharArray): Boolean {
        val walks = listOf("qwerty", "qwert", "asdf", "zxcv", "1qaz", "2wsx", "qazwsx", "1q2w3e")
        val trWalks = listOf("qwerty", "ğüio", "asdf", "şdfg", "zxcv", "cvbn")
        return (walks + trWalks).any { walk -> containsSubstring(chars, walk) }
    }
}

private const val YEAR_TOKEN_LEN = 4
private const val YEAR_TENS_OFFSET = 2
private const val YEAR_ONES_OFFSET = 3
private const val TURKISH_LOWERCASE_LETTERS = "çğıöşü"

private fun longestRepeatedRun(chars: CharArray): Int {
    var best = 1
    var current = 1
    for (i in 1 until chars.size) {
        current = if (chars[i] == chars[i - 1]) current + 1 else 1
        best = maxOf(best, current)
    }
    return best
}

private fun matchesExact(chars: CharArray, target: String): Boolean {
    if (chars.size != target.length) return false
    for (i in chars.indices) {
        if (chars[i] != target[i]) return false
    }
    return true
}

private fun containsSubstring(chars: CharArray, needle: String): Boolean {
    if (needle.isEmpty() || needle.length > chars.size) return false
    val lastStart = chars.size - needle.length
    for (start in 0..lastStart) {
        var matched = true
        for (j in needle.indices) {
            if (chars[start + j] != needle[j]) {
                matched = false
                break
            }
        }
        if (matched) return true
    }
    return false
}

private fun containsYear(chars: CharArray): Boolean {
    if (chars.size < YEAR_TOKEN_LEN) return false
    for (i in 0..chars.size - YEAR_TOKEN_LEN) {
        val isPrefix = (chars[i] == '1' && chars[i + 1] == '9') ||
            (chars[i] == '2' && chars[i + 1] == '0')
        if (isPrefix && chars[i + YEAR_TENS_OFFSET].isDigit() && chars[i + YEAR_ONES_OFFSET].isDigit()) {
            return true
        }
    }
    return false
}

private fun isWordChar(ch: Char): Boolean = ch in 'a'..'z' || ch in TURKISH_LOWERCASE_LETTERS

private inline fun forEachWordRunLength(chars: CharArray, onRun: (Int) -> Unit) {
    var runLen = 0
    for (ch in chars) {
        if (isWordChar(ch)) {
            runLen++
        } else if (runLen > 0) {
            onRun(runLen)
            runLen = 0
        }
    }
    if (runLen > 0) {
        onRun(runLen)
    }
}
