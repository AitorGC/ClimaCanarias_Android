package com.example

import com.example.data.DustGridPoint
import com.example.data.TideInfo
import com.example.data.TideTrend
import com.example.data.WindGridPoint
import com.example.data.computeCurrentTideState
import com.example.data.interpolateDustAt
import com.example.data.interpolateWindAt
import com.example.util.CanaryMapProjection
import com.example.util.MapCameraPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InteractiveMapsTest {

    @Test
    fun projection_roundTrip_isAccurateAcrossAllIslands() {
        val landmarks = listOf(
            "Gran Canaria" to (28.140 to -15.415),
            "Tenerife" to (28.468 to -16.245),
            "Lanzarote" to (28.958 to -13.545),
            "Fuerteventura" to (28.498 to -13.855),
            "La Palma" to (28.678 to -17.764),
            "La Gomera" to (28.091 to -17.109),
            "El Hierro" to (27.783 to -17.899),
            "La Graciosa" to (29.250 to -13.505)
        )

        for ((name, latLon) in landmarks) {
            val (lat, lon) = latLon
            val (x, y) = CanaryMapProjection.latLonToMap(lat, lon)
            assertTrue("$name x=$x out of map bounds", x in 0f..CanaryMapProjection.MAP_WIDTH)
            assertTrue("$name y=$y out of map bounds", y in 0f..CanaryMapProjection.MAP_HEIGHT)

            val (backLat, backLon) = CanaryMapProjection.mapToLatLon(x, y)
            assertEquals("$name round-trip lat mismatch", lat, backLat, 1e-3)
            assertEquals("$name round-trip lon mismatch", lon, backLon, 1e-3)
        }
    }

    @Test
    fun degToCardinal_handlesBoundariesAndWrapAround() {
        assertEquals("N", CanaryMapProjection.degToCardinal(0.0))
        assertEquals("N", CanaryMapProjection.degToCardinal(359.5))
        assertEquals("N", CanaryMapProjection.degToCardinal(360.0))
        assertEquals("NE", CanaryMapProjection.degToCardinal(45.0))
        assertEquals("E", CanaryMapProjection.degToCardinal(90.0))
        assertEquals("S", CanaryMapProjection.degToCardinal(180.0))
        assertEquals("SO", CanaryMapProjection.degToCardinal(225.0))
        assertEquals("O", CanaryMapProjection.degToCardinal(270.0))
        assertEquals("NNO", CanaryMapProjection.degToCardinal(338.0))
    }

    @Test
    fun beaufortAndCalimaClassifiers_returnExpectedLevels() {
        assertEquals(0, CanaryMapProjection.beaufortForKmh(0.2).level)
        assertEquals(4, CanaryMapProjection.beaufortForKmh(24.0).level)
        assertEquals(7, CanaryMapProjection.beaufortForKmh(55.0).level)
        assertEquals(12, CanaryMapProjection.beaufortForKmh(130.0).level)

        assertEquals(0, CanaryMapProjection.classifyCalima(10.0, 15.0).severity)
        assertEquals(1, CanaryMapProjection.classifyCalima(35.0, 20.0).severity)
        assertEquals(2, CanaryMapProjection.classifyCalima(80.0, 40.0).severity)
        assertEquals(3, CanaryMapProjection.classifyCalima(150.0, 100.0).severity)
        assertEquals(4, CanaryMapProjection.classifyCalima(280.0, 260.0).severity)
    }

    @Test
    fun interpolateWindAt_averages350And10DegreesToNorth_neverSouth() {
        val west = WindGridPoint(
            lat = 28.0,
            lon = -16.0,
            mapX = 400f,
            mapY = 250f,
            windSpeeds = listOf(20.0),
            windDirections = listOf(350.0),
            windGusts = listOf(30.0)
        )
        val east = WindGridPoint(
            lat = 28.0,
            lon = -15.0,
            mapX = 560f,
            mapY = 250f,
            windSpeeds = listOf(20.0),
            windDirections = listOf(10.0),
            windGusts = listOf(34.0)
        )

        val mid = interpolateWindAt(28.0, -15.5, listOf(west, east), hourIndex = 0)
        assertEquals(20.0, mid.speedKmh, 0.2)
        assertEquals(32.0, mid.gustKmh, 0.2)
        // Distance to 0°/360° must be tiny (< 1°), definitely NOT ~180°
        val distToNorth = minOf(mid.directionDeg, 360.0 - mid.directionDeg)
        assertTrue("Expected wind angle near 0°, got ${mid.directionDeg}", distToNorth < 1.0)
    }

    @Test
    fun interpolateDustAt_exactHitReturnsExactValues() {
        val gc = DustGridPoint("GC", 27.95, -15.58, 520f, 320f, listOf(95.0), listOf(110.0))
        val tf = DustGridPoint("TF", 28.30, -16.52, 380f, 240f, listOf(25.0), listOf(35.0))
        val exact = interpolateDustAt(27.95, -15.58, listOf(gc, tf), 0)
        assertEquals(95.0, exact.dustUgM3, 0.01)
        assertEquals(110.0, exact.pm10UgM3, 0.01)
    }

    @Test
    fun computeCurrentTideState_detectsRisingFallingAndExtrema() {
        val tides = listOf(
            TideInfo("03:00", 0.45, "bajamar", "IHM"),
            TideInfo("09:15", 2.15, "pleamar", "IHM"),
            TideInfo("15:30", 0.55, "bajamar", "IHM"),
            TideInfo("21:45", 2.05, "pleamar", "IHM")
        )

        // 06:00 -> halfway rising between 03:00 (0.45m) and 09:15 (2.15m)
        val rising = computeCurrentTideState(tides, 6.0f)
        assertEquals(TideTrend.RISING, rising.trend)
        assertEquals("09:15", rising.nextPleamarTime)
        assertEquals("15:30", rising.nextBajamarTime)
        assertTrue("Expected rising height between 1.0 and 1.6m, got ${rising.currentHeightMeters}", rising.currentHeightMeters in 1.0..1.6)
        assertEquals(49, rising.curvePoints.size)

        // 12:30 -> falling between 09:15 (2.15m) and 15:30 (0.55m)
        val falling = computeCurrentTideState(tides, 12.5f)
        assertEquals(TideTrend.FALLING, falling.trend)
        assertEquals("21:45", falling.nextPleamarTime)
        assertEquals("15:30", falling.nextBajamarTime)

        // 09:10 -> near pleamar
        val high = computeCurrentTideState(tides, 9f + 10f / 60f)
        assertEquals(TideTrend.HIGH, high.trend)
        assertNotNull(high.nextPleamarHeight)

        // 15:25 -> near bajamar
        val low = computeCurrentTideState(tides, 15f + 25f / 60f)
        assertEquals(TideTrend.LOW, low.trend)
    }

    @Test
    fun cameraPreset_matchesIslandNamesAccurately() {
        assertTrue(MapCameraPreset.PROV_LP.matchesIsland("Gran Canaria"))
        assertTrue(MapCameraPreset.PROV_LP.matchesIsland("Lanzarote"))
        assertTrue(MapCameraPreset.PROV_LP.matchesIsland("Fuerteventura"))
        assertTrue(!MapCameraPreset.PROV_LP.matchesIsland("Tenerife"))
        assertTrue(MapCameraPreset.PROV_TF.matchesIsland("La Palma"))
        assertTrue(MapCameraPreset.PROV_TF.matchesIsland("El Hierro"))
        assertTrue(MapCameraPreset.ALL.matchesIsland("La Gomera"))
    }
}
