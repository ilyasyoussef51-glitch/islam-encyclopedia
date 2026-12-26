package com.islamencyclopedia.app.domain

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

enum class TajweedRule(
    val labelAr: String,
    val lightColor: Color,
    val darkColor: Color
) {
    MADD_6(
        labelAr = "مد مشبع 6 حركات",
        lightColor = Color(0xFFA91447),
        darkColor = Color(0xFFF06292)
    ),
    MADD_2_4_6(
        labelAr = "مد 2 أو 4 أو 6 جوازاً",
        lightColor = Color(0xFFD96B00),
        darkColor = Color(0xFFFFB74D)
    ),
    MADD_2(
        labelAr = "مد حركتين",
        lightColor = Color(0xFFC99000),
        darkColor = Color(0xFFFFD54F)
    ),
    GHUNNAH_IKHFA(
        labelAr = "إخفاء، ومواقع الغنة (حركتين)",
        lightColor = Color(0xFF18864B),
        darkColor = Color(0xFF66BB6A)
    ),
    IDGHAM_SILENT(
        labelAr = "إدغام، وما لا يُلفظ",
        lightColor = Color(0xFF8A9298),
        darkColor = Color(0xFF90A4AE)
    ),
    TAFKHEEM(
        labelAr = "تفخيم",
        lightColor = Color(0xFF134E8E),
        darkColor = Color(0xFF64B5F6)
    ),
    QALQALAH(
        labelAr = "قلقلة",
        lightColor = Color(0xFF1696D2),
        darkColor = Color(0xFF4FC3F7)
    );

    fun colorFor(isDark: Boolean): Color = if (isDark) darkColor else lightColor
}

/**
 * Pure Kotlin offline colorizer for KFGQPC Warsh v10 Quran text matching the
 * Dar Al-Maarifah color-coded Tajweed Mushaf legend.
 *
 * Operates strictly on grapheme clusters (base char + combining marks) so Arabic
 * ligatures and diacritics are never split across SpanStyle boundaries.
 */
object WarshTajweedColorizer {

    private const val FATHA = '\u064E'
    private const val DAMMA = '\u064F'
    private const val KASRA = '\u0650'
    private const val SHADDA = '\u0651'
    private const val SUKUN = '\u0652'
    private const val MADDAH_ABOVE = '\u0653'
    private const val INVERTED_DAMMA = '\u0657' // KFGQPC Warsh open tanween fath
    private const val SUBSCRIPT_ALEF = '\u0656' // KFGQPC Warsh open tanween kasr
    private const val FATHA_TWO_DOTS = '\u065E' // KFGQPC Warsh open tanween damm
    private const val FATHATAN = '\u064B'
    private const val KASRATAN = '\u064D'
    private const val DAMMATAN = '\u064C'
    private const val SUPERSCRIPT_ALEF = '\u0670'
    private const val SILENT_ZERO = '\u06DF'
    private const val SMALL_HIGH_MEEM = '\u06E2'
    private const val SMALL_WAW = '\u06E5'
    private const val SMALL_YEH = '\u06E6'
    private const val WASL_DOT = '\u06EC'
    private const val SMALL_STOP_SAD = '\u06D6'
    private const val LOW_STOP = '\u06EA'
    private const val HAMZA_ABOVE = '\u0654'
    private const val HAMZA_BELOW = '\u0655'
    private const val SMALL_HIGH_YEH = '\u06E7'
    private const val SMALL_HIGH_NOON = '\u06E8'

    private val HEAVY_LETTERS = setOf('خ', 'ص', 'ض', 'غ', 'ط', 'ق', 'ظ')
    private val QALQALAH_LETTERS = setOf('ق', 'ط', 'ب', 'ج', 'د')
    private val IDGHAM_NO_GHUNNAH_NEXT = setOf('ل', 'ر')
    private val LONG_VOWELS = setOf('ا', 'و', 'ي', 'ى', 'ے')
    private val WARSH_OPEN_TANWEEN = setOf(INVERTED_DAMMA, SUBSCRIPT_ALEF, FATHA_TWO_DOTS, FATHATAN, KASRATAN, DAMMATAN)
    private val STANDALONE_VOWELS = setOf(FATHA, DAMMA, KASRA)
    private val LAM_MUGHALLAZAH_PREV = setOf('ص', 'ط', 'ظ')

    private data class Cluster(
        val start: Int,
        val end: Int,
        val base: Char,
        val marks: String
    ) {
        val isWhitespace: Boolean get() = base.isWhitespace()
        val isDigit: Boolean get() = base in '\u0660'..'\u0669' || base.isDigit()
        val hasMaddah: Boolean get() = MADDAH_ABOVE in marks
        val hasShadda: Boolean get() = SHADDA in marks
        val hasSukun: Boolean get() = SUKUN in marks
        val hasFatha: Boolean get() = FATHA in marks
        val hasDamma: Boolean get() = DAMMA in marks
        val hasKasra: Boolean get() = KASRA in marks
        val hasAnyShortVowel: Boolean get() = hasFatha || hasDamma || hasKasra
        val hasOpenTanween: Boolean get() = marks.any { it in WARSH_OPEN_TANWEEN }
        val hasSuperscriptAlef: Boolean get() = SUPERSCRIPT_ALEF in marks
        val hasIqlabMeem: Boolean get() = SMALL_HIGH_MEEM in marks
        val hasSilentMark: Boolean get() = WASL_DOT in marks || SILENT_ZERO in marks
        val hasSmallMaddLetter: Boolean get() = SMALL_WAW in marks || SMALL_YEH in marks
    }

    private fun isCombiningMark(c: Char): Boolean {
        val cat = Character.getType(c)
        return cat == Character.NON_SPACING_MARK.toInt() ||
            cat == Character.COMBINING_SPACING_MARK.toInt() ||
            c == SUPERSCRIPT_ALEF ||
            c == SMALL_STOP_SAD ||
            c == SILENT_ZERO ||
            c == SMALL_HIGH_MEEM ||
            c == SMALL_WAW ||
            c == SMALL_YEH ||
            c == WASL_DOT ||
            c == LOW_STOP ||
            c == HAMZA_ABOVE ||
            c == HAMZA_BELOW ||
            c == SMALL_HIGH_YEH ||
            c == SMALL_HIGH_NOON
    }

    private fun parseClusters(text: String): List<Cluster> {
        val list = ArrayList<Cluster>(text.length / 2)
        var i = 0
        while (i < text.length) {
            val start = i
            val base = text[i]
            i++
            val marks = StringBuilder()
            while (i < text.length && isCombiningMark(text[i])) {
                marks.append(text[i])
                i++
            }
            list.add(Cluster(start, i, base, marks.toString()))
        }
        return list
    }

    /**
     * Pure Kotlin rule classifier returning (start, end, TajweedRule) spans.
     * Separated from Compose Color so unit tests run cleanly without Android runtime.
     */
    fun classifyRules(text: String): List<Triple<Int, Int, TajweedRule>> {
        val clusters = parseClusters(text)
        val result = ArrayList<Triple<Int, Int, TajweedRule>>(clusters.size / 2)

        fun nextLetterIndex(fromIdx: Int): Int {
            var j = fromIdx + 1
            while (j < clusters.size) {
                val c = clusters[j]
                if (!c.isWhitespace && !c.isDigit && !c.hasSilentMark) return j
                j++
            }
            return -1
        }

        fun prevLetterIndex(fromIdx: Int): Int {
            var j = fromIdx - 1
            while (j >= 0) {
                val c = clusters[j]
                if (!c.isWhitespace && !c.isDigit) return j
                j--
            }
            return -1
        }

        // Locate index of the last non-whitespace, non-digit Arabic letter cluster (for Madd Arid lil-Sukun)
        var lastLetterIdx = -1
        for (k in clusters.indices.reversed()) {
            if (!clusters[k].isWhitespace && !clusters[k].isDigit) {
                lastLetterIdx = k
                break
            }
        }

        for (i in clusters.indices) {
            val c = clusters[i]
            if (c.isWhitespace || c.isDigit) continue

            val nextIdx = nextLetterIndex(i)
            val nextBase = if (nextIdx >= 0) clusters[nextIdx].base else '\u0000'
            val prevIdx = prevLetterIndex(i)
            val prevCluster = if (prevIdx >= 0) clusters[prevIdx] else null

            // 1. Madd Mushabba' 6 harakat (any cluster bearing Maddah Above U+0653)
            if (c.hasMaddah) {
                result.add(Triple(c.start, c.end, TajweedRule.MADD_6))
                continue
            }

            // 2. Silent / Wasl dot / rounded zero
            if (c.hasSilentMark) {
                result.add(Triple(c.start, c.end, TajweedRule.IDGHAM_SILENT))
                continue
            }

            // 3. Iqlab small high meem -> green ghunnah
            if (c.hasIqlabMeem) {
                result.add(Triple(c.start, c.end, TajweedRule.GHUNNAH_IKHFA))
                continue
            }

            // 4. Noon / Meem with Shadda -> green ghunnah (2 harakat)
            if ((c.base == 'ن' || c.base == 'م') && c.hasShadda) {
                result.add(Triple(c.start, c.end, TajweedRule.GHUNNAH_IKHFA))
                continue
            }

            // 5. Open / regular Tanween -> Gray if before ل/ر, else Green ghunnah/ikhfa
            if (c.hasOpenTanween) {
                if (nextBase in IDGHAM_NO_GHUNNAH_NEXT) {
                    result.add(Triple(c.start, c.end, TajweedRule.IDGHAM_SILENT))
                } else {
                    result.add(Triple(c.start, c.end, TajweedRule.GHUNNAH_IKHFA))
                }
                continue
            }

            // 6. Bare Noon (no vowel, no sukun, no shadda) -> Idgham/Ikhfa
            if (c.base == 'ن' && !c.hasAnyShortVowel && !c.hasSukun && !c.hasShadda) {
                if (nextBase in IDGHAM_NO_GHUNNAH_NEXT) {
                    result.add(Triple(c.start, c.end, TajweedRule.IDGHAM_SILENT))
                } else {
                    result.add(Triple(c.start, c.end, TajweedRule.GHUNNAH_IKHFA))
                }
                continue
            }

            // 7. Bare Meem followed by ب or م -> Ikhfa Shafawi / Idgham Mithlayn (green ghunnah)
            if (c.base == 'م' && !c.hasAnyShortVowel && !c.hasSukun && !c.hasShadda && (nextBase == 'ب' || nextBase == 'م')) {
                result.add(Triple(c.start, c.end, TajweedRule.GHUNNAH_IKHFA))
                continue
            }

            // 8. Madd al-Badal (2, 4, or 6 harakat — Orange) in Warsh:
            //    ء + vowel followed by matching long vowel (ا/و/ي) without Maddah
            if (c.base in LONG_VOWELS && !c.hasAnyShortVowel && !c.hasSukun && !c.hasShadda && prevCluster != null) {
                val isBadal = (prevCluster.base == 'ء' && prevCluster.hasAnyShortVowel) ||
                    (prevCluster.base == 'أ' && prevCluster.hasFatha && c.base == 'ا') ||
                    (prevCluster.base == 'إ' && prevCluster.hasKasra && (c.base == 'ي' || c.base == 'ے')) ||
                    (prevCluster.base == 'أ' && prevCluster.hasDamma && c.base == 'و')
                if (isBadal) {
                    result.add(Triple(c.start, c.end, TajweedRule.MADD_2_4_6))
                    continue
                }
                // Madd Arid lil-Sukun: long vowel right before the final letter of the ayah
                if (i == lastLetterIdx - 1 || (lastLetterIdx >= 0 && i == lastLetterIdx - 2 && clusters[i + 1].isWhitespace)) {
                    result.add(Triple(c.start, c.end, TajweedRule.MADD_2_4_6))
                    continue
                }
                // Check if prev letter is bare-vowel-matched silent long vowel right before last consonant
                val nextNonWs = nextLetterIndex(i)
                if (nextNonWs == lastLetterIdx) {
                    result.add(Triple(c.start, c.end, TajweedRule.MADD_2_4_6))
                    continue
                }
            }

            // 9. Madd 2 harakat (superscript alef, small waw, small yeh without maddah)
            if (c.hasSuperscriptAlef || c.hasSmallMaddLetter) {
                // Also handle Warsh Madd Badal on superscript alef after hamza (e.g., ءَٰ)
                if (prevCluster != null && prevCluster.base == 'ء' && c.hasSuperscriptAlef) {
                    result.add(Triple(c.start, c.end, TajweedRule.MADD_2_4_6))
                } else {
                    result.add(Triple(c.start, c.end, TajweedRule.MADD_2))
                }
                continue
            }

            // 10. Qalqalah (ق ط ب ج د with Sukun)
            if (c.base in QALQALAH_LETTERS && c.hasSukun) {
                result.add(Triple(c.start, c.end, TajweedRule.QALQALAH))
                continue
            }

            // 11. Heavy letters (Tafkheem)
            if (c.base in HEAVY_LETTERS) {
                result.add(Triple(c.start, c.end, TajweedRule.TAFKHEEM))
                continue
            }

            // 12. Warsh Lam Mughallazah: ل with Fatha preceded by ص/ط/ظ with Fatha or Sukun
            if (c.base == 'ل' && c.hasFatha && prevCluster != null &&
                prevCluster.base in LAM_MUGHALLAZAH_PREV && (prevCluster.hasFatha || prevCluster.hasSukun)
            ) {
                result.add(Triple(c.start, c.end, TajweedRule.TAFKHEEM))
                continue
            }
        }
        return result
    }

    /**
     * Converts KFGQPC Warsh text into a styled AnnotatedString with color-coded Tajweed
     * and tinted Arabic-Indic ayah-end digits.
     */
    fun colorize(
        text: String,
        isDark: Boolean,
        enabled: Boolean = true
    ): AnnotatedString {
        if (!enabled || text.isEmpty()) return AnnotatedString(text)

        val ayahNumColor = if (isDark) Color(0xFF66BB9A) else Color(0xFF156E4D)
        val rules = classifyRules(text)

        return buildAnnotatedString {
            append(text)
            for ((start, end, rule) in rules) {
                if (start in 0 until end && end <= text.length) {
                    addStyle(
                        style = SpanStyle(color = rule.colorFor(isDark)),
                        start = start,
                        end = end
                    )
                }
            }
            // Tint trailing Arabic-Indic ayah digits in muted emerald
            var d = text.length
            while (d > 0 && text[d - 1] in '\u0660'..'\u0669') {
                d--
            }
            if (d < text.length) {
                addStyle(
                    style = SpanStyle(color = ayahNumColor),
                    start = d,
                    end = text.length
                )
            }
        }
    }
}
