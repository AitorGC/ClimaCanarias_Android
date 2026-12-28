package com.example

import com.example.receiver.DailyAlarmReceiver
import com.example.repository.DailyWeatherNotificationSettings
import com.example.service.DailyWeatherNotificationWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DailyWeatherNotificationTest {

    @Test
    fun computeNextAlarmTargetSchedulesTodayOrTomorrowCorrectly() {
        val morningNow = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 3, 7, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val sameDayTarget = DailyAlarmReceiver.computeNextAlarmTargetMillis(
            nowMillis = morningNow,
            hour = 8,
            minute = 0,
            forceNextDay = false
        )
        val sameDayCal = Calendar.getInstance().apply { timeInMillis = sameDayTarget }
        assertEquals(3, sameDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, sameDayCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, sameDayCal.get(Calendar.MINUTE))

        // If alarm fires 20 seconds early (07:59:40) with forceNextDay = true, must schedule for Dec 4
        val slightlyEarlyNow = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 3, 7, 59, 40)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val nextDayTarget = DailyAlarmReceiver.computeNextAlarmTargetMillis(
            nowMillis = slightlyEarlyNow,
            hour = 8,
            minute = 0,
            forceNextDay = true
        )
        val nextDayCal = Calendar.getInstance().apply { timeInMillis = nextDayTarget }
        assertEquals(4, nextDayCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, nextDayCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, nextDayCal.get(Calendar.MINUTE))
    }

    @Test
    fun shouldSendForTimeAndDayDeduplicatesAndRespectsDaysAndEarlyBackup() {
        // Thursday Dec 3, 2026 -> dayOfWeek = 4 (Thursday)
        val thursdayAt0801 = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 3, 8, 1, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val todayKey = DailyWeatherNotificationWorker.formatDateKey(thursdayAt0801)

        val settings = DailyWeatherNotificationSettings(
            enabled = true,
            hour = 8,
            minute = 0,
            daysOfWeek = setOf(1, 2, 3, 4, 5) // Mon..Fri
        )

        // Normal eligible execution
        assertTrue(
            DailyWeatherNotificationWorker.shouldSendForTimeAndDay(
                nowMillis = thursdayAt0801,
                settings = settings,
                triggeredByAlarm = true,
                lastSentDate = null
            )
        )

        // Already sent today -> deduplicate
        assertFalse(
            DailyWeatherNotificationWorker.shouldSendForTimeAndDay(
                nowMillis = thursdayAt0801,
                settings = settings,
                triggeredByAlarm = false,
                lastSentDate = todayKey
            )
        )

        // Weekend disabled -> skip
        val saturdayAt0801 = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 5, 8, 1, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertFalse(
            DailyWeatherNotificationWorker.shouldSendForTimeAndDay(
                nowMillis = saturdayAt0801,
                settings = settings,
                triggeredByAlarm = true,
                lastSentDate = null
            )
        )

        // Periodic backup firing 2 hours early (06:00 for 08:00) -> skip
        val thursdayAt0600 = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 3, 6, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertFalse(
            DailyWeatherNotificationWorker.shouldSendForTimeAndDay(
                nowMillis = thursdayAt0600,
                settings = settings,
                triggeredByAlarm = false,
                lastSentDate = null
            )
        )

        // Periodic backup firing within 15-minute window (07:50 for 08:00) -> allow
        val thursdayAt0750 = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 3, 7, 50, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertTrue(
            DailyWeatherNotificationWorker.shouldSendForTimeAndDay(
                nowMillis = thursdayAt0750,
                settings = settings,
                triggeredByAlarm = false,
                lastSentDate = null
            )
        )
    }

    @Test
    fun scheduleSignatureIsOrderIndependentAndDetectsTimeChanges() {
        val sigA = DailyWeatherNotificationWorker.computeScheduleSignature(
            DailyWeatherNotificationSettings(enabled = true, hour = 8, minute = 0, daysOfWeek = setOf(5, 1, 3))
        )
        val sigB = DailyWeatherNotificationWorker.computeScheduleSignature(
            DailyWeatherNotificationSettings(enabled = true, hour = 8, minute = 0, daysOfWeek = setOf(1, 3, 5))
        )
        val sigChanged = DailyWeatherNotificationWorker.computeScheduleSignature(
            DailyWeatherNotificationSettings(enabled = true, hour = 9, minute = 30, daysOfWeek = setOf(1, 3, 5))
        )

        assertEquals(sigA, sigB)
        assertNotEquals(sigA, sigChanged)
    }
}
