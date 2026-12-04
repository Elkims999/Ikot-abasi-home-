package com.example

import com.example.data.AuthManager
import com.example.data.SeedCatalog
import com.example.geo.IkotAbasiGeofence
import com.example.model.CurrencyDisplay
import com.example.model.EnquiryMessage
import com.example.model.UserProfile
import com.example.model.formatCurrency
import com.example.model.safeDisplayName
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun geofenceAcceptsAllIkotAbasiCommunitiesAndSeeds() {
        IkotAbasiGeofence.communities.forEach { community ->
            val check = IkotAbasiGeofence.validateCoordinate(
                community.center.latitude,
                community.center.longitude
            )
            assertTrue("${community.name} should be inside Ikot Abasi LGA", check.isInside)
        }

        SeedCatalog.officialListings().forEach { listing ->
            val check = IkotAbasiGeofence.validateCoordinate(listing.latitude, listing.longitude)
            assertTrue("${listing.title} should be inside Ikot Abasi LGA", check.isInside)
        }
    }

    @Test
    fun geofenceRejectsOutsideLocations() {
        // Uyo (capital, outside Ikot Abasi)
        assertFalse(IkotAbasiGeofence.isPointInsidePolygon(5.0377, 7.9128))
        // Eket (neighbouring LGA)
        assertFalse(IkotAbasiGeofence.isPointInsidePolygon(4.6423, 7.9244))
        // Port Harcourt
        assertFalse(IkotAbasiGeofence.isPointInsidePolygon(4.8156, 7.0498))
    }

    @Test
    fun moveInCostAndFormattingWorkAccurately() {
        val listing = SeedCatalog.officialListings().first { it.id == "ikot_seed_02" }
        assertEquals(3010000L, listing.totalMoveInCostNgn())
        assertEquals("₦3,010,000", formatCurrency(listing.totalMoveInCostNgn(), CurrencyDisplay.NGN))
    }

    @Test
    fun safeDisplayNameEnforcesMinimumAndMaximumRuleLength() {
        assertEquals("Knart Member", safeDisplayName(null, "Knart Member"))
        assertEquals("Knart Member", safeDisplayName("   ", "Knart Member"))
        assertEquals("Knart Member", safeDisplayName("A", "Knart Member"))
        assertEquals("Ns", safeDisplayName(" Ns ", "Knart Member"))

        val longName = "X".repeat(90)
        assertEquals(60, safeDisplayName(longName).length)

        val profileMap = UserProfile(userId = "uid1", displayName = "Z").toCreateMap()
        assertEquals("Knart Member", profileMap["displayName"])
    }

    @Test
    fun timestampSortingWithConstantEpochZeroNeverViolatesTimSortContract() {
        val epochZero = Timestamp(0, 0)
        val items = (1..60).map { index ->
            EnquiryMessage(
                id = "enq_$index",
                createdAt = if (index % 3 == 0) null else Timestamp(1700000000L + index, 0)
            )
        }

        val sorted = items.sortedByDescending { it.createdAt ?: epochZero }
        assertEquals(60, sorted.size)
        // All non-null entries should precede null entries mapped to epochZero
        val firstNullIndex = sorted.indexOfFirst { it.createdAt == null }
        assertTrue(firstNullIndex > 0)
        assertTrue(sorted.drop(firstNullIndex).all { it.createdAt == null })
    }

    @Test
    fun authManagerMapsShaAndNetworkErrorsCleanly() {
        val shaError = AuthManager.mapCredentialError(IllegalStateException("10: Developer console is not set up correctly"))
        assertTrue(shaError.contains("SHA-1", ignoreCase = true))

        val api28444Error = AuthManager.mapCredentialError(IllegalStateException("Error 28444"))
        assertTrue(api28444Error.contains("SHA-1", ignoreCase = true))

        val networkError = AuthManager.mapCredentialError(RuntimeException("A network error occurred"))
        assertTrue(networkError.contains("network", ignoreCase = true))
    }
}
