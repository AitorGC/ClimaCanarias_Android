package com.example

import com.example.data.GobCanEmergencyDeclaration
import com.example.data.GobCanEmergencyLevel
import com.example.repository.GobCanEmergencyRepository
import com.example.util.AemetZoneDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GobCanAlertsLifecycleAndZoneTest {

    @Test
    fun testZoneMatchingForLocation() {
        val cumbresTenerifeAlert = GobCanEmergencyDeclaration(
            id = 13115L,
            title = "Declaración de alerta por vientos en Cumbres de Tenerife",
            level = GobCanEmergencyLevel.ALERTA,
            plan = "PEFMA",
            dateIso = "2026-02-12T10:00:00Z",
            formattedDate = "12/02/2026 10:00",
            summary = "Vientos huracanados en cumbres",
            webUrl = "https://112canarias.com",
            affectedIslands = listOf("Tenerife"),
            affectedZones = listOf(AemetZoneDetector.ZONE_TF_CUMBRES),
            isActive = true
        )

        // Vilaflor y Teide están en Cumbres de Tenerife
        assertTrue(
            "Vilaflor debe verse afectada por aviso de Cumbres de Tenerife",
            AemetZoneDetector.doesGobCanAlertAffectLocation(cumbresTenerifeAlert, "Vilaflor", 28.16, -16.63)
        )
        assertTrue(
            "Teide debe verse afectado por aviso de Cumbres de Tenerife",
            AemetZoneDetector.doesGobCanAlertAffectLocation(cumbresTenerifeAlert, "Teide", 28.27, -16.64)
        )

        // Santa Cruz de Tenerife está en Área Metropolitana, no en Cumbres
        assertFalse(
            "Santa Cruz de Tenerife no debe verse afectada por aviso restringido a Cumbres",
            AemetZoneDetector.doesGobCanAlertAffectLocation(cumbresTenerifeAlert, "Santa Cruz de Tenerife", 28.46, -16.25)
        )

        // Gran Canaria es otra isla
        assertFalse(
            "Las Palmas de Gran Canaria no debe verse afectada por aviso de Tenerife",
            AemetZoneDetector.doesGobCanAlertAffectLocation(cumbresTenerifeAlert, "Las Palmas de Gran Canaria", 28.12, -15.43)
        )
    }

    @Test
    fun testArchipelagoWideAlertAffectsAllLocations() {
        val archipelagoAlert = GobCanEmergencyDeclaration(
            id = 13120L,
            title = "Alerta por tormentas en todo el archipiélago",
            level = GobCanEmergencyLevel.ALERTA,
            plan = "PEFMA",
            dateIso = "2026-02-12T10:00:00Z",
            formattedDate = "12/02/2026 10:00",
            summary = "Tormentas generalizadas",
            webUrl = "https://112canarias.com",
            affectedIslands = listOf("Archipiélago"),
            affectedZones = emptyList(),
            isActive = true
        )

        assertTrue(AemetZoneDetector.doesGobCanAlertAffectLocation(archipelagoAlert, "Valverde", 27.80, -17.91))
        assertTrue(AemetZoneDetector.doesGobCanAlertAffectLocation(archipelagoAlert, "Arrecife", 28.96, -13.54))
        assertTrue(AemetZoneDetector.doesGobCanAlertAffectLocation(archipelagoAlert, "Las Palmas de Gran Canaria", 28.12, -15.43))
        assertTrue(AemetZoneDetector.doesGobCanAlertAffectLocation(archipelagoAlert, "Santa Cruz de Tenerife", 28.46, -16.25))
    }

    @Test
    fun testExtractAffectedZonesFromTitleAndContent() {
        val repo = GobCanEmergencyRepository()

        val zones = repo.extractAffectedZones(
            title = "Declaración de alerta por viento en cumbres de Tenerife y cumbres de La Palma",
            content = "Se esperan rachas de 100 km/h en zonas altas",
            affectedIslands = listOf("Tenerife", "La Palma")
        )

        assertTrue("Debe detectar Cumbres de Tenerife", zones.contains(AemetZoneDetector.ZONE_TF_CUMBRES))
        assertTrue("Debe detectar Cumbres de La Palma", zones.contains(AemetZoneDetector.ZONE_LP_CUMBRES))
        assertFalse("No debe detectar Norte de Tenerife si no se menciona", zones.contains(AemetZoneDetector.ZONE_TF_NORTE))
    }

    @Test
    fun testLifecycleFinalizationMarksPrecedingAlertsInactive() {
        val repo = GobCanEmergencyRepository()
        val nowMs = System.currentTimeMillis()

        val olderActiveAlert = GobCanEmergencyDeclaration(
            id = 13115L,
            title = "Declaración de alerta máxima por viento en el archipiélago",
            level = GobCanEmergencyLevel.ALERTA_MAXIMA,
            plan = "PEFMA",
            dateIso = "2026-02-10T12:00:00Z",
            formattedDate = "10/02/2026 12:00",
            summary = "Vientos muy fuertes",
            webUrl = "https://112canarias.com/13115",
            affectedIslands = listOf("Archipiélago"),
            affectedZones = emptyList(),
            isActive = true
        )

        val newerFinalization = GobCanEmergencyDeclaration(
            id = 13128L,
            title = "El Gobierno de Canarias finaliza la alerta por viento en el archipiélago",
            level = GobCanEmergencyLevel.FINALIZACION,
            plan = "PEFMA",
            dateIso = "2026-02-11T16:00:00Z",
            formattedDate = "11/02/2026 16:00",
            summary = "Fin de la situación de alerta",
            webUrl = "https://112canarias.com/13128",
            affectedIslands = listOf("Archipiélago"),
            affectedZones = emptyList(),
            isActive = false
        )

        val processed = repo.resolveAlertsLifecycle(
            declarations = listOf(newerFinalization, olderActiveAlert),
            nowMs = nowMs
        )

        assertEquals(2, processed.size)

        val processedFinalization = processed.first { it.id == 13128L }
        assertFalse("El post de finalización debe ser inactivo", processedFinalization.isActive)
        assertTrue("El post de finalización debe tener isSupersededOrFinalized = true", processedFinalization.isSupersededOrFinalized)

        val processedOlderAlert = processed.first { it.id == 13115L }
        assertFalse("La alerta anterior de viento debe quedar inactiva al ser finalizada", processedOlderAlert.isActive)
        assertTrue("La alerta anterior de viento debe marcarse como finalizada", processedOlderAlert.isSupersededOrFinalized)
    }
}
