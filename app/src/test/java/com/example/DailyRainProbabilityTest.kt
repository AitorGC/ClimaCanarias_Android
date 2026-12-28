package com.example

import com.example.data.MockWeatherGenerator
import com.example.repository.WeatherRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyRainProbabilityTest {

    @Test
    fun todayIgnoresPastMorningRainAndUsesCurrentHourOnward() {
        val hourlyTimes = listOf(
            "2026-12-21T00:00",
            "2026-12-21T03:00",
            "2026-12-21T06:00",
            "2026-12-21T12:00",
            "2026-12-21T15:00",
            "2026-12-21T18:00",
            "2026-12-21T21:00"
        )
        val hourlyProbs = listOf(85, 90, 70, 15, 10, 5, 0)

        val estimate = WeatherRepository.computeDailyRainEstimate(
            targetDate = "2026-12-21",
            currentTimeIso = "2026-12-21T12:15",
            hourlyTimes = hourlyTimes,
            hourlyProbabilities = hourlyProbs,
            fallbackDailyMax = 90
        )

        assertEquals(15, estimate.probability)
        assertEquals("12:00", estimate.peakHour)
        assertTrue(estimate.isRemainingToday)
    }

    @Test
    fun todayReportsUpcomingEveningPeakAndZeroWhenRestIsDry() {
        val hourlyTimes = listOf(
            "2026-12-21T08:00",
            "2026-12-21T14:00",
            "2026-12-21T20:00",
            "2026-12-21T23:00"
        )

        val eveningRain = WeatherRepository.computeDailyRainEstimate(
            targetDate = "2026-12-21",
            currentTimeIso = "2026-12-21T14:30",
            hourlyTimes = hourlyTimes,
            hourlyProbabilities = listOf(80, 5, 65, 20),
            fallbackDailyMax = 80
        )
        assertEquals(65, eveningRain.probability)
        assertEquals("20:00", eveningRain.peakHour)
        assertTrue(eveningRain.isRemainingToday)

        val dryRest = WeatherRepository.computeDailyRainEstimate(
            targetDate = "2026-12-21",
            currentTimeIso = "2026-12-21T23:20",
            hourlyTimes = hourlyTimes,
            hourlyProbabilities = listOf(80, 40, 20, 0),
            fallbackDailyMax = 80
        )
        assertEquals(0, dryRest.probability)
        assertNull(dryRest.peakHour)
        assertTrue(dryRest.isRemainingToday)
    }

    @Test
    fun futureDayUsesFullDayHourlyDataAndFallsBackIfMissing() {
        val hourlyTimes = listOf(
            "2026-12-22T02:00",
            "2026-12-22T09:00",
            "2026-12-22T18:00"
        )
        val tomorrow = WeatherRepository.computeDailyRainEstimate(
            targetDate = "2026-12-22",
            currentTimeIso = "2026-12-21T12:15",
            hourlyTimes = hourlyTimes,
            hourlyProbabilities = listOf(55, 10, 25),
            fallbackDailyMax = 55
        )
        assertEquals(55, tomorrow.probability)
        assertEquals("02:00", tomorrow.peakHour)
        assertFalse(tomorrow.isRemainingToday)

        val fallback = WeatherRepository.computeDailyRainEstimate(
            targetDate = "2026-12-27",
            currentTimeIso = "2026-12-21T12:15",
            hourlyTimes = hourlyTimes,
            hourlyProbabilities = listOf(55, 10, 25),
            fallbackDailyMax = 40
        )
        assertEquals(40, fallback.probability)
        assertNull(fallback.peakHour)
        assertFalse(fallback.isRemainingToday)
    }

    @Test
    fun mockFallbackTodayMatchesRemainingHourlyPeak() {
        val mock = MockWeatherGenerator.generateFallbackData("La Laguna", 28.4874, -16.3159)
        val today = mock.dailyForecast.first()
        val remainingMax = mock.hourlyForecast.take(12).maxOf { it.precipitationProbability }

        assertEquals(remainingMax, today.precipitationProbability)
        assertTrue(today.isRemainingDayProbability)
    }
}
