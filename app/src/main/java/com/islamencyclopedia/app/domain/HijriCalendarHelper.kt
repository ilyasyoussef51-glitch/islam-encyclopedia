package com.islamencyclopedia.app.domain

import java.time.LocalDate
import kotlin.math.floor

data class HijriDate(
    val year: Int,
    val month: Int,
    val day: Int
) {
    fun monthNameArabic(): String = HijriCalendarHelper.MONTHS_AR.getOrElse(month - 1) { "" }
    fun monthNameEnglish(): String = HijriCalendarHelper.MONTHS_EN.getOrElse(month - 1) { "" }
    fun monthNameFrench(): String = HijriCalendarHelper.MONTHS_FR.getOrElse(month - 1) { "" }
    fun formatArabic(): String = "$day ${monthNameArabic()} $year هـ"
    fun formatEnglish(): String = "$day ${monthNameEnglish()} $year AH"
    fun formatFrench(): String = "$day ${monthNameFrench()} $year H"
}

data class IslamicEvent(
    val month: Int,
    val day: Int,
    val titleAr: String,
    val descriptionAr: String
)

object HijriCalendarHelper {

    val MONTHS_AR = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    val MONTHS_EN = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Thani", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    val MONTHS_FR = listOf(
        "Mouharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Joumada al-Oula", "Joumada al-Thania", "Rajab", "Cha'bane",
        "Ramadan", "Chawwal", "Dhou al-Qi'da", "Dhou al-Hijja"
    )

    val ISLAMIC_EVENTS = listOf(
        IslamicEvent(1, 1, "رأس السنة الهجرية", "بداية العام الهجري وذكرى الهجرة النبوية المباركة"),
        IslamicEvent(1, 10, "يوم عاشوراء", "يُستحب صيامه شكراً لله على نجاة موسى عليه السلام"),
        IslamicEvent(3, 12, "ذكرى المولد النبوي الشريف", "شهر ميلاد خير البشر محمد ﷺ (ربيع الأول)"),
        IslamicEvent(7, 27, "ذكرى الإسراء والمعراج", "رحلة النبي ﷺ وفرض الصلوات الخمس"),
        IslamicEvent(8, 15, "ليلة النصف من شعبان", "بوابة الاستعداد الروحي لشهر رمضان"),
        IslamicEvent(9, 1, "بداية شهر رمضان المبارك", "شهر الصيام والقرآن والتراويح"),
        IslamicEvent(9, 27, "ليلة القدر (أرجح الليالي)", "ليلة خير من ألف شهر في العشر الأواخر"),
        IslamicEvent(10, 1, "عيد الفطر المبارك", "يوم الفرح والشكر بعد إتمام الصيام"),
        IslamicEvent(12, 9, "يوم عرفة", "الركن الأعظم في الحج وصيامه يكفر سنتين لغير الحاج"),
        IslamicEvent(12, 10, "عيد الأضحى المبارك", "يوم النحر الأكبر وإحياء سنة إبراهيم عليه السلام")
    )

    /**
     * Kuwaiti / Civil tabular Gregorian -> Hijri conversion.
     */
    fun gregorianToHijri(date: LocalDate, dayOffset: Int = 0): HijriDate {
        val adjusted = date.plusDays(dayOffset.toLong())
        val jd = gregorianToJulian(adjusted.year, adjusted.monthValue, adjusted.dayOfMonth)
        return julianToHijri(jd)
    }

    fun hijriToGregorian(year: Int, month: Int, day: Int): LocalDate {
        val jd = hijriToJulian(year, month, day)
        return julianToGregorian(jd)
    }

    fun daysInHijriMonth(year: Int, month: Int): Int {
        if (month % 2 == 1) return 30
        if (month == 12 && isHijriLeapYear(year)) return 30
        return 29
    }

    fun isHijriLeapYear(year: Int): Boolean {
        val rem = ((11 * year + 14) % 30)
        return rem < 11
    }

    private fun gregorianToJulian(y: Int, m: Int, d: Int): Int {
        var yy = y
        var mm = m
        if (mm < 3) {
            yy -= 1
            mm += 12
        }
        val a = floor(yy / 100.0).toInt()
        val b = 2 - a + floor(a / 4.0).toInt()
        return floor(365.25 * (yy + 4716)).toInt() + floor(30.6001 * (mm + 1)).toInt() + d + b - 1524
    }

    private fun julianToHijri(jd: Int): HijriDate {
        var l = jd - 1948440 + 10632
        val n = floor((l - 1) / 10631.0).toInt()
        l = l - 10631 * n + 354
        val j = (floor((10985 - l) / 5316.0).toInt()) * (floor((50 * l) / 17719.0).toInt()) +
            (floor(l / 5670.0).toInt()) * (floor((43 * l) / 15238.0).toInt())
        l = l - (floor((30 - j) / 15.0).toInt()) * (floor((17719 * j) / 50.0).toInt()) -
            (floor(j / 16.0).toInt()) * (floor((15238 * j) / 43.0).toInt()) + 29
        val m = floor((24 * l) / 709.0).toInt()
        val d = l - floor((709 * m) / 24.0).toInt()
        val y = 30 * n + j - 30
        return HijriDate(y, m, d)
    }

    private fun hijriToJulian(year: Int, month: Int, day: Int): Int {
        return day +
            kotlin.math.ceil(29.5 * (month - 1)).toInt() +
            (year - 1) * 354 +
            floor((3 + 11 * year) / 30.0).toInt() +
            1948440 - 385
    }

    private fun julianToGregorian(jd: Int): LocalDate {
        var l = jd + 68569
        val n = (4 * l) / 146097
        l -= (146097 * n + 3) / 4
        val i = (4000 * (l + 1)) / 1461001
        l = l - (1461 * i) / 4 + 31
        val j = (80 * l) / 2447
        val d = l - (2447 * j) / 80
        l = j / 11
        val m = j + 2 - 12 * l
        val y = 100 * (n - 49) + i + l
        return LocalDate.of(y, m, d)
    }
}
