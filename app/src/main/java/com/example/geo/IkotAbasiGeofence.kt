package com.example.geo

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(
    val latitude: Double,
    val longitude: Double
)

data class IkotCommunity(
    val name: String,
    val wardOrArea: String,
    val center: GeoPoint,
    val landmarkHint: String
)

data class GeofenceCheckResult(
    val isInside: Boolean,
    val boundaryVersion: String,
    val nearestCommunity: IkotCommunity,
    val distanceFromCenterKm: Double,
    val message: String
)

/**
 * Authoritative boundary polygon & community registry for Ikot Abasi LGA, Akwa Ibom State, Nigeria.
 * Coordinates cover Ikot Abasi Urban, Ibekwe, Marina/ALSCON Waterfront, Edemeya, Ukpum Ete,
 * Ikpa Ibekwe, Ikpa Nung Asang, Essene, Okon, and Ukpum Okon while excluding outside LGAs.
 */
object IkotAbasiGeofence {
    const val ACTIVE_BOUNDARY_VERSION = "ikot-abasi-lga-v2026.1"
    const val BOUNDARY_SOURCE = "Akwa Ibom State Geospatial / OSGoF LGA Boundary Registry"
    val URBAN_CENTER = GeoPoint(latitude = 4.5738, longitude = 7.5542)

    // Bounding envelope matching firestore.rules isValidIkotAbasiCoordinate(lat, lng)
    const val MIN_LAT = 4.50
    const val MAX_LAT = 4.72
    const val MIN_LNG = 7.47
    const val MAX_LNG = 7.85

    // 18-vertex closed boundary polygon of Ikot Abasi LGA (clockwise order)
    val lgaPolygon: List<GeoPoint> = listOf(
        GeoPoint(4.532, 7.488), // SW Kwa Iboe estuary west bank
        GeoPoint(4.565, 7.485), // West boundary near Imo River mouth
        GeoPoint(4.602, 7.495), // NW border along Opobo corridor
        GeoPoint(4.645, 7.515), // North-West border near Ukpum Okon
        GeoPoint(4.682, 7.545), // Northern border above Ukpum Ete
        GeoPoint(4.706, 7.590), // NNE border near Essene / Mkpat Enin boundary
        GeoPoint(4.702, 7.648), // North-East border along Essene axis
        GeoPoint(4.678, 7.705), // East boundary toward Eastern Obolo / Mkpat Enin
        GeoPoint(4.652, 7.765), // East-South-East corridor
        GeoPoint(4.618, 7.812), // Far Eastern boundary point
        GeoPoint(4.575, 7.824), // Coastal eastern flank
        GeoPoint(4.542, 7.775), // Atlantic / Eastern Creek edge
        GeoPoint(4.528, 7.710), // Southern coastal belt
        GeoPoint(4.516, 7.648), // Ibeno-Ikot Abasi coastal channel
        GeoPoint(4.518, 7.590), // Marina / Kwa Iboe shoreline
        GeoPoint(4.524, 7.548), // ALSCON Waterfront jetty edge
        GeoPoint(4.526, 7.516)  // SW shoreline return
    )

    val communities: List<IkotCommunity> = listOf(
        IkotCommunity(
            name = "Ikot Abasi Urban",
            wardOrArea = "Ikpa Ibekwe Ward I",
            center = GeoPoint(4.5738, 7.5542),
            landmarkHint = "Council Secretariat & Hospital Road"
        ),
        IkotCommunity(
            name = "Ibekwe",
            wardOrArea = "Ikpa Ibekwe Ward II",
            center = GeoPoint(4.5795, 7.5610),
            landmarkHint = "Ibekwe Market & New Layout"
        ),
        IkotCommunity(
            name = "Marina Waterfront",
            wardOrArea = "ALSCON / Kwa Iboe Shoreline",
            center = GeoPoint(4.5588, 7.5476),
            landmarkHint = "ALSCON Jetty & Amalgamation House"
        ),
        IkotCommunity(
            name = "Ikpa Ibekwe",
            wardOrArea = "Ikpa Ibekwe",
            center = GeoPoint(4.5880, 7.5735),
            landmarkHint = "East-West Road Junction"
        ),
        IkotCommunity(
            name = "Edemeya",
            wardOrArea = "Edemeya Clan",
            center = GeoPoint(4.5665, 7.6240),
            landmarkHint = "Edemeya Coastal Access Road"
        ),
        IkotCommunity(
            name = "Ukpum Ete",
            wardOrArea = "Ukpum Ete Clan",
            center = GeoPoint(4.6360, 7.5890),
            landmarkHint = "Ukpum Ete Civic Square"
        ),
        IkotCommunity(
            name = "Essene",
            wardOrArea = "Ikpa Nung Asang / Essene",
            center = GeoPoint(4.6640, 7.6520),
            landmarkHint = "Essene Highway & College Axis"
        ),
        IkotCommunity(
            name = "Ukpum Okon",
            wardOrArea = "Ukpum Okon Clan",
            center = GeoPoint(4.6420, 7.5420),
            landmarkHint = "Ukpum Okon Community Road"
        ),
        IkotCommunity(
            name = "Okon",
            wardOrArea = "Ikpa Nung Asang",
            center = GeoPoint(4.6180, 7.7150),
            landmarkHint = "Okon East Estate Corridor"
        )
    )

    /**
     * Exact ray-casting point-in-polygon check against the 17-vertex Ikot Abasi LGA boundary.
     */
    fun isPointInsidePolygon(latitude: Double, longitude: Double): Boolean {
        if (latitude < MIN_LAT || latitude > MAX_LAT || longitude < MIN_LNG || longitude > MAX_LNG) {
            return false
        }
        var inside = false
        val count = lgaPolygon.size
        var j = count - 1
        for (i in 0 until count) {
            val yi = lgaPolygon[i].latitude
            val xi = lgaPolygon[i].longitude
            val yj = lgaPolygon[j].latitude
            val xj = lgaPolygon[j].longitude

            val intersects = ((yi > latitude) != (yj > latitude)) &&
                (longitude < (xj - xi) * (latitude - yi) / ((yj - yi).takeIf { it != 0.0 } ?: 1e-12) + xi)
            if (intersects) inside = !inside
            j = i
        }
        return inside
    }

    fun validateCoordinate(latitude: Double, longitude: Double): GeofenceCheckResult {
        val inside = isPointInsidePolygon(latitude, longitude)
        val nearest = communities.minByOrNull {
            haversineKm(latitude, longitude, it.center.latitude, it.center.longitude)
        } ?: communities.first()
        val distanceKm = haversineKm(
            latitude,
            longitude,
            URBAN_CENTER.latitude,
            URBAN_CENTER.longitude
        )
        val message = if (inside) {
            "Verified inside Ikot Abasi LGA (${nearest.name}, ${"%.1f".format(distanceKm)} km from Urban Centre)"
        } else {
            "Outside Ikot Abasi LGA boundary. KNART HOMES accepts listings exclusively inside Ikot Abasi Local Government Area."
        }
        return GeofenceCheckResult(
            isInside = inside,
            boundaryVersion = ACTIVE_BOUNDARY_VERSION,
            nearestCommunity = nearest,
            distanceFromCenterKm = distanceKm,
            message = message
        )
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }
}
