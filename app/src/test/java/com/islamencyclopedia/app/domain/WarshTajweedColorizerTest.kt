package com.islamencyclopedia.app.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class WarshTajweedColorizerTest {

    @Test
    fun surahLuqman_producesAllSevenTajweedRules() {
        // Real KFGQPC Warsh v10 text for Surah Luqman (31:1-5) — page 411 (same page as reference image)
        val luqmanSample = buildString {
            append("أَلَٓمِّٓۖ تِلْكَ ءَايَٰتُ اُ۬لْكِتَٰبِ اِ۬لْحَكِيمِ\u00A0١ ")
            append("هُدىٗ وَرَحْمَةٗ لِّلْمُحْسِنِينَ\u00A0٢ ")
            append("اَ۬لذِينَ يُقِيمُونَ اَ۬لصَّلَوٰةَ وَيُوتُونَ اَ۬لزَّكَوٰةَ وَهُم بِالَاخِرَةِ هُمْ يُوقِنُونَۖ\u00A0٣ ")
            append("أُوْلَٰٓئِكَ عَلَىٰ هُدىٗ مِّن رَّبِّهِمْۖ وَأُوْلَٰٓئِكَ هُمُ اُ۬لْمُفْلِحُونَۖ\u00A0٤ ")
            append("قَبْلِكَ وَمِنَ اَ۬لنَّاسِ مَنْ يَّشْتَرِے لَهْوَ اَ۬لْحَدِيثِ لِيُضِلَّ عَن سَبِيلِ اِ۬للَّهِ بِغَيْرِ عِلْمٖ")
        }

        val rules = WarshTajweedColorizer.classifyRules(luqmanSample).map { it.third }.toSet()

        assertTrue("Expected MADD_6 (أَلَٓمِّٓ / أُوْلَٰٓئِكَ)", TajweedRule.MADD_6 in rules)
        assertTrue("Expected MADD_2_4_6 (ءَايَٰتُ)", TajweedRule.MADD_2_4_6 in rules)
        assertTrue("Expected MADD_2 (اُ۬لْكِتَٰبِ)", TajweedRule.MADD_2 in rules)
        assertTrue("Expected GHUNNAH_IKHFA (هُدىٗ وَرَحْمَةٗ / اَ۬لنَّاسِ)", TajweedRule.GHUNNAH_IKHFA in rules)
        assertTrue("Expected IDGHAM_SILENT (وَرَحْمَةٗ لِّلْمُحْسِنِينَ / اُ۬لْكِتَٰبِ)", TajweedRule.IDGHAM_SILENT in rules)
        assertTrue("Expected TAFKHEEM (اَ۬لصَّلَوٰةَ / لِيُضِلَّ)", TajweedRule.TAFKHEEM in rules)
        assertTrue("Expected QALQALAH (قَبْلِكَ)", TajweedRule.QALQALAH in rules)
    }

    @Test
    fun colorizer_neverProducesOutOfBoundsSpans() {
        val sample = "اِ۬لْحَمْدُ لِلهِ رَبِّ اِ۬لْعَٰلَمِينَ\u00A0١ اَ۬لرَّحْمَٰنِ اِ۬لرَّحِيمِ\u00A0٢"
        val spans = WarshTajweedColorizer.classifyRules(sample)
        for ((s, e, _) in spans) {
            assertTrue("Invalid span [$s, $e) for length ${sample.length}", s in 0 until e && e <= sample.length)
        }
    }
}
