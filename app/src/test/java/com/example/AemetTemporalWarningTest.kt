package com.example

import com.example.data.AemetWarningDomainData
import com.example.util.CanaryIslandDetector
import com.example.util.WarningTemporalStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AemetTemporalWarningTest {

    private val sdf = SimpleDateFormat("HH:mm dd-MM-yyyy", Locale.getDefault())

    @Test
    fun testActiveWarning() {
        val now = Calendar.getInstance()
        val startCal = (now.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, -2) }
        val endCal = (now.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, 4) }

        val warning = AemetWarningDomainData(
            fechaInicio = sdf.format(startCal.time),
            fechaFin = sdf.format(endCal.time),
            nivel = "Naranja",
            fenomeno = "Viento",
            ambitoGeografico = "Tenerife - Norte",
            descripcion = "Rachas de hasta 90 km/h"
        )

        assertTrue(CanaryIslandDetector.isWarningActive(warning))
        assertFalse(CanaryIslandDetector.isWarningUpcoming(warning))
        assertFalse(CanaryIslandDetector.isWarningExpired(warning))
        assertTrue(CanaryIslandDetector.isWarningRelevant(warning))

        val info = CanaryIslandDetector.getWarningTemporalInfo(warning)
        assertEquals(WarningTemporalStatus.ACTIVE, info.status)
        assertEquals("EN CURSO", info.badgeText)
        assertFalse(info.isFuture)
    }

    @Test
    fun testTomorrowUpcomingWarning() {
        val now = Calendar.getInstance()
        val startCal = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.HOUR_OF_DAY, 12)
        }

        val warning = AemetWarningDomainData(
            fechaInicio = sdf.format(startCal.time),
            fechaFin = sdf.format(endCal.time),
            nivel = "Amarillo",
            fenomeno = "Costeros",
            ambitoGeografico = "Gran Canaria - Este",
            descripcion = "Mar combinada del norte de 4 metros"
        )

        assertFalse(CanaryIslandDetector.isWarningActive(warning))
        assertTrue(CanaryIslandDetector.isWarningUpcoming(warning))
        assertFalse(CanaryIslandDetector.isWarningExpired(warning))
        assertTrue(CanaryIslandDetector.isWarningRelevant(warning))

        val info = CanaryIslandDetector.getWarningTemporalInfo(warning)
        assertEquals(WarningTemporalStatus.TOMORROW, info.status)
        assertTrue(info.badgeText.startsWith("MAÑANA"))
        assertTrue(info.isFuture)
    }

    @Test
    fun testExpiredWarning() {
        val now = Calendar.getInstance()
        val startCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -2) }
        val endCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }

        val warning = AemetWarningDomainData(
            fechaInicio = sdf.format(startCal.time),
            fechaFin = sdf.format(endCal.time),
            nivel = "Amarillo",
            fenomeno = "Lluvias",
            ambitoGeografico = "La Palma",
            descripcion = "Precipitación acumulada"
        )

        assertFalse(CanaryIslandDetector.isWarningActive(warning))
        assertFalse(CanaryIslandDetector.isWarningUpcoming(warning))
        assertTrue(CanaryIslandDetector.isWarningExpired(warning))
        assertFalse(CanaryIslandDetector.isWarningRelevant(warning))

        val info = CanaryIslandDetector.getWarningTemporalInfo(warning)
        assertTrue(info.isExpired)
        assertEquals("FINALIZADO", info.badgeText)
    }
}
