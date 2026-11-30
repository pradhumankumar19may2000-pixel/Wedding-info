package com.example

import com.example.core.GeoUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeddingDiscoveryLogicTest {

    @Test
    fun haversineDistance_delhiToJaipur_isReasonable() {
        val distanceKm = GeoUtils.haversineKm(28.6139, 77.2090, 26.9124, 75.7873)
        assertTrue(distanceKm in 230.0..260.0)
    }

    @Test
    fun indiaBoundsCheck_validAndInvalidCoordinates() {
        assertTrue(GeoUtils.isWithinIndiaBounds(28.6139, 77.2090))
        assertFalse(GeoUtils.isWithinIndiaBounds(51.5074, -0.1278))
    }

    @Test
    fun redactPhoneNumbers_masksIndianMobileNumbers() {
        val input = "Contact +91 98765 43210 or 9811122233 at Royal Lawn"
        val redacted = GeoUtils.redactPhoneNumbers(input)
        assertFalse(redacted.contains("98765"))
        assertFalse(redacted.contains("9811122233"))
        assertTrue(redacted.contains("Royal Lawn"))
    }

    @Test
    fun deduplicationId_normalizesVenueAndNames() {
        val id1 = GeoUtils.buildDeduplicationId("Royal Heritage Lawn", "2026-12-05", "Ananya", "Rohan", "Jaipur")
        val id2 = GeoUtils.buildDeduplicationId("royal-heritage lawn!", "2026-12-05", "ananya", "ROHAN", "jaipur")
        assertEquals(id1, id2)
    }
}
