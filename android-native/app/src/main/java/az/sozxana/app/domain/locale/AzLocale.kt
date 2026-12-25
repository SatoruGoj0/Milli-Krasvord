package az.sozxana.app.domain.locale

import az.sozxana.app.domain.model.Direction
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

object AzLocale {
    val ALPHABET_UPPER: List<String> = listOf(
        "A", "B", "C", "Ç", "D", "E", "Ə", "F",
        "G", "Ğ", "H", "X", "I", "İ", "J", "K",
        "Q", "L", "M", "N", "O", "Ö", "P", "R",
        "S", "Ş", "T", "U", "Ü", "V", "Y", "Z"
    )

    val ALPHABET_LOWER: List<String> = listOf(
        "a", "b", "c", "ç", "d", "e", "ə", "f",
        "g", "ğ", "h", "x", "ı", "i", "j", "k",
        "q", "l", "m", "n", "o", "ö", "p", "r",
        "s", "ş", "t", "u", "ü", "v", "y", "z"
    )

    val LETTER_SET: Set<String> = ALPHABET_UPPER.toSet()

    val KEYBOARD_ROWS: List<List<String>> = listOf(
        listOf("Q", "Ü", "E", "R", "T", "Y", "U", "İ", "O", "P", "Ö", "Ğ"),
        listOf("A", "S", "D", "F", "G", "H", "J", "K", "L", "I", "Ə"),
        listOf("Z", "X", "C", "V", "B", "N", "M", "Ç", "Ş")
    )

    private val AZ_LOCALE: Locale = Locale.forLanguageTag("az-AZ")
    private val BAKU_ZONE: ZoneId = ZoneId.of("Asia/Baku")

    private val MONTHS_AZ = listOf(
        "yanvar", "fevral", "mart", "aprel", "may", "iyun",
        "iyul", "avqust", "sentyabr", "oktyabr", "noyabr", "dekabr"
    )

    fun toAzUpper(input: String): String {
        val nfc = Normalizer.normalize(input, Normalizer.Form.NFC)
        val sb = StringBuilder(nfc.length)
        for (ch in nfc) {
            when (ch) {
                'i' -> sb.append('İ')
                'ı' -> sb.append('I')
                'ə' -> sb.append('Ə')
                'ğ' -> sb.append('Ğ')
                'ş' -> sb.append('Ş')
                'ç' -> sb.append('Ç')
                'ö' -> sb.append('Ö')
                'ü' -> sb.append('Ü')
                else -> sb.append(ch.toString().uppercase(AZ_LOCALE))
            }
        }
        return Normalizer.normalize(sb.toString(), Normalizer.Form.NFC)
    }

    fun toAzLower(input: String): String {
        val nfc = Normalizer.normalize(input, Normalizer.Form.NFC)
        val sb = StringBuilder(nfc.length)
        for (ch in nfc) {
            when (ch) {
                'İ' -> sb.append('i')
                'I' -> sb.append('ı')
                'Ə' -> sb.append('ə')
                'Ğ' -> sb.append('ğ')
                'Ş' -> sb.append('ş')
                'Ç' -> sb.append('ç')
                'Ö' -> sb.append('ö')
                'Ü' -> sb.append('ü')
                else -> sb.append(ch.toString().lowercase(AZ_LOCALE))
            }
        }
        return Normalizer.normalize(sb.toString(), Normalizer.Form.NFC)
    }

    fun isAzLetter(ch: String): Boolean {
        if (ch.isEmpty()) return false
        val upper = toAzUpper(ch)
        return upper.length == 1 && upper in LETTER_SET
    }

    fun isValidAzWord(word: String): Boolean {
        if (word.isEmpty()) return false
        val upper = toAzUpper(word)
        return upper.all { it.toString() in LETTER_SET }
    }

    fun normalizeAnswer(raw: String): String {
        val upper = toAzUpper(raw)
        val sb = StringBuilder(upper.length)
        for (ch in upper) {
            val s = ch.toString()
            if (s in LETTER_SET) sb.append(s)
        }
        return sb.toString()
    }

    fun splitLetters(word: String): List<String> = toAzUpper(word).map { it.toString() }

    fun formatTimer(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hrs > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatBakuDate(instant: Instant = Instant.now()): String =
        instant.atZone(BAKU_ZONE).toLocalDate().toString()

    fun formatBakuReadableDate(instant: Instant = Instant.now()): String {
        val d = instant.atZone(BAKU_ZONE).toLocalDate()
        val month = MONTHS_AZ.getOrElse(d.monthValue - 1) { "" }
        return "${d.dayOfMonth} $month ${d.year}"
    }

    fun previousDateKey(ymd: String): String =
        LocalDate.parse(ymd).minusDays(1).toString()

    fun directionLabelAz(direction: Direction): String = when (direction) {
        Direction.RIGHT -> "Sağa"
        Direction.LEFT -> "Sola"
        Direction.DOWN -> "Aşağı"
        Direction.UP -> "Yuxarı"
    }

    fun fnvHash(str: String): Long {
        var h = 2166136261L
        for (ch in str) {
            h = h xor ch.code.toLong()
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        return h
    }
}
