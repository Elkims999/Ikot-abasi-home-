package com.example

import com.example.data.SeedCatalog
import com.example.geo.IkotAbasiGeofence
import com.example.model.CurrencyDisplay
import com.example.model.formatCurrency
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
}
