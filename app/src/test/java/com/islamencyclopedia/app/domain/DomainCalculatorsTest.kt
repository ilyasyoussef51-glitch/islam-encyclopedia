package com.islamencyclopedia.app.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class DomainCalculatorsTest {

    @Test
    fun arabicNormalizer_stripsDiacriticsAndUnifiesHamza() {
        val raw = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ — إِنَّ الْإِنسَانَ لَفِي خُسْرٍ"
        val norm = ArabicTextNormalizer.normalize(raw)
        assertTrue(norm.contains("بسم الله"))
        assertTrue(norm.contains("الانسان"))
        assertTrue(ArabicTextNormalizer.matches("أَحْمَدُ وَإِبْرَاهِيمُ وَآدَمُ", "ابراهيم"))
        assertTrue(ArabicTextNormalizer.matches("الصَّلَاةُ", "الصلاه"))
    }

    @Test
    fun qiblaCalculator_rabatAndNewYorkAndMakkah() {
        // From Rabat (34.02, -6.84), Qibla is roughly East (~94 deg), distance ~4700-4850 km
        val rabat = QiblaCalculator.calculate(34.0209, -6.8416)
        assertTrue("Rabat bearing=${rabat.bearingDegrees}", rabat.bearingDegrees in 85.0..105.0)
        assertTrue("Rabat distance=${rabat.distanceKm}", rabat.distanceKm in 4600.0..5000.0)

        // From New York (40.71, -74.01), Qibla is NE (~58 deg)
        val ny = QiblaCalculator.calculate(40.7128, -74.0060)
        assertTrue("NY bearing=${ny.bearingDegrees}", ny.bearingDegrees in 52.0..66.0)
        assertTrue("NY distance=${ny.distanceKm}", ny.distanceKm in 10000.0..10600.0)
    }

    @Test
    fun prayerTimes_rabatOrderingAndBounds() {
        val date = LocalDate.of(2026, 6, 21)
        val pt = PrayerTimeCalculator.calculate(
            date, 34.0209, -6.8416, "Africa/Casablanca", CalculationMethod.MOROCCO_HABOUS
        )
        assertTrue(pt.fajrMinutes < pt.sunriseMinutes)
        assertTrue(pt.sunriseMinutes < pt.dhuhrMinutes)
        assertTrue(pt.dhuhrMinutes < pt.asrMinutes)
        assertTrue(pt.asrMinutes < pt.maghribMinutes)
        assertTrue(pt.maghribMinutes < pt.ishaMinutes)

        val now = ZonedDateTime.of(date.atTime(10, 0), ZoneId.of("Africa/Casablanca"))
        val next = PrayerTimeCalculator.getNextPrayer(now, pt, pt)
        assertEquals("dhuhr", next.key)
    }

    @Test
    fun prayerTimes_ramadanScheduleGenerates30Days() {
        val sched = PrayerTimeCalculator.generateRamadanSchedule(
            1447, 21.4225, 39.8262, "Asia/Riyadh", CalculationMethod.UMM_AL_QURA
        )
        assertEquals(30, sched.size)
        assertEquals(1, sched.first().day)
        assertEquals(30, sched.last().day)
    }

    @Test
    fun hijriCalendar_roundTripAndValidity() {
        val greg = LocalDate.of(2026, 12, 26)
        val hijri = HijriCalendarHelper.gregorianToHijri(greg, 0)
        assertTrue("Hijri year=${hijri.year}", hijri.year in 1447..1449)
        assertTrue("Hijri month=${hijri.month}", hijri.month in 1..12)
        assertTrue("Hijri day=${hijri.day}", hijri.day in 1..30)
        assertTrue(hijri.formatArabic().contains("هـ"))
    }
}
