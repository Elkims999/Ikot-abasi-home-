package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.geo.GeoPoint
import com.example.geo.IkotAbasiGeofence
import com.example.model.PropertyListing
import com.example.ui.theme.LocalIkotGlassTokens
import com.example.ui.theme.MonochromeBadge
import kotlin.math.hypot

/**
 * Interactive monochrome vector map of Ikot Abasi LGA, Akwa Ibom State.
 * Renders the 17-vertex authoritative boundary polygon, Kwa Iboe shoreline,
 * major communities, and property pins with tap-to-select support.
 */
@Composable
fun IkotAbasiMapCanvas(
    listings: List<PropertyListing> = emptyList(),
    selectedPin: GeoPoint? = null,
    selectedListingId: String? = null,
    interactivePinPicker: Boolean = false,
    height: Dp = 250.dp,
    onPinPicked: ((GeoPoint) -> Unit)? = null,
    onListingPinTapped: ((PropertyListing) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalIkotGlassTokens.current
    val textMeasurer = rememberTextMeasurer()
    val mapBg = if (tokens.isDark) Color(0xFF0E0E0E) else Color(0xFFF1F1F1)
    val gridColor = tokens.hairline.copy(alpha = 0.45f)
    val polygonFill = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f)
    val polygonStroke = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
    val riverColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f)
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary

    val minLat = 4.495
    val maxLat = 4.730
    val minLng = 7.465
    val maxLng = 7.855

    fun project(lat: Double, lng: Double, width: Float, heightPx: Float): Offset {
        val x = ((lng - minLng) / (maxLng - minLng)).toFloat() * width
        val y = (1f - ((lat - minLat) / (maxLat - minLat)).toFloat()) * heightPx
        return Offset(x, y)
    }

    fun unproject(offset: Offset, width: Float, heightPx: Float): GeoPoint {
        val lng = minLng + (offset.x / width).coerceIn(0f, 1f) * (maxLng - minLng)
        val lat = minLat + (1f - (offset.y / heightPx).coerceIn(0f, 1f)) * (maxLat - minLat)
        return GeoPoint(latitude = lat, longitude = lng)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(mapBg)
            .border(0.85.dp, tokens.glassBorder, RoundedCornerShape(20.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .testTag("ikot_abasi_map_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(listings, interactivePinPicker) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            if (interactivePinPicker && onPinPicked != null) {
                                onPinPicked(unproject(tapOffset, w, h))
                            } else if (onListingPinTapped != null && listings.isNotEmpty()) {
                                val nearest = listings.minByOrNull { item ->
                                    val p = project(item.latitude, item.longitude, w, h)
                                    hypot(p.x - tapOffset.x, p.y - tapOffset.y)
                                }
                                if (nearest != null) {
                                    val p = project(nearest.latitude, nearest.longitude, w, h)
                                    if (hypot(p.x - tapOffset.x, p.y - tapOffset.y) < 72f) {
                                        onListingPinTapped(nearest)
                                    }
                                }
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // Coordinate grid lines
                for (step in 1..5) {
                    val x = w * step / 6f
                    val y = h * step / 6f
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }

                // Kwa Iboe River & Atlantic estuary contour along southern edge
                val riverPath = Path().apply {
                    val p0 = project(4.525, 7.470, w, h)
                    val p1 = project(4.534, 7.545, w, h)
                    val p2 = project(4.516, 7.640, w, h)
                    val p3 = project(4.532, 7.750, w, h)
                    val p4 = project(4.520, 7.850, w, h)
                    moveTo(p0.x, p0.y)
                    cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
                    lineTo(p4.x, p4.y)
                }
                drawPath(
                    path = riverPath,
                    color = riverColor,
                    style = Stroke(width = 16f)
                )

                // Authoritative 17-vertex Ikot Abasi LGA Polygon
                val polyPath = Path()
                IkotAbasiGeofence.lgaPolygon.forEachIndexed { idx, pt ->
                    val offset = project(pt.latitude, pt.longitude, w, h)
                    if (idx == 0) polyPath.moveTo(offset.x, offset.y)
                    else polyPath.lineTo(offset.x, offset.y)
                }
                polyPath.close()

                drawPath(path = polyPath, color = polygonFill)
                drawPath(
                    path = polyPath,
                    color = polygonStroke,
                    style = Stroke(
                        width = 2.6f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
                    )
                )

                // Community anchor dots and labels
                IkotAbasiGeofence.communities.take(6).forEach { community ->
                    val cOffset = project(community.center.latitude, community.center.longitude, w, h)
                    drawCircle(
                        color = gridColor.copy(alpha = 0.9f),
                        radius = 4f,
                        center = cOffset
                    )
                    drawCommunityLabel(
                        textMeasurer = textMeasurer,
                        label = community.name.replace(" Waterfront", ""),
                        anchor = cOffset,
                        maxWidth = w,
                        maxHeight = h,
                        style = labelStyle
                    )
                }

                // Property pins
                listings.forEach { item ->
                    val pt = project(item.latitude, item.longitude, w, h)
                    val isSelected = item.id == selectedListingId
                    val outerRadius = if (isSelected) 16f else 11f
                    drawCircle(color = primaryColor, radius = outerRadius, center = pt)
                    drawCircle(color = onPrimaryColor, radius = outerRadius - 4.5f, center = pt)
                }

                // Interactive pin picker marker
                if (selectedPin != null) {
                    val pt = project(selectedPin.latitude, selectedPin.longitude, w, h)
                    val inside = IkotAbasiGeofence.isPointInsidePolygon(selectedPin.latitude, selectedPin.longitude)
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.22f),
                        radius = 28f,
                        center = pt
                    )
                    drawCircle(color = primaryColor, radius = 12f, center = pt)
                    if (!inside) {
                        drawLine(
                            color = onPrimaryColor,
                            start = Offset(pt.x - 5f, pt.y - 5f),
                            end = Offset(pt.x + 5f, pt.y + 5f),
                            strokeWidth = 2.5f
                        )
                        drawLine(
                            color = onPrimaryColor,
                            start = Offset(pt.x + 5f, pt.y - 5f),
                            end = Offset(pt.x - 5f, pt.y + 5f),
                            strokeWidth = 2.5f
                        )
                    } else {
                        drawCircle(color = onPrimaryColor, radius = 4.5f, center = pt)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MonochromeBadge(
                    text = "IKOT ABASI LGA BOUNDARY",
                    inverted = true
                )
                MonochromeBadge(text = IkotAbasiGeofence.ACTIVE_BOUNDARY_VERSION)
            }

            if (interactivePinPicker) {
                MonochromeBadge(
                    text = "Tap map to move pin",
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCommunityLabel(
    textMeasurer: TextMeasurer,
    label: String,
    anchor: Offset,
    maxWidth: Float,
    maxHeight: Float,
    style: androidx.compose.ui.text.TextStyle
) {
    val result = textMeasurer.measure(text = label, style = style)
    val x = (anchor.x + 8f).coerceIn(4f, (maxWidth - result.size.width - 8f).coerceAtLeast(4f))
    val y = (anchor.y - result.size.height / 2f).coerceIn(4f, (maxHeight - result.size.height - 4f).coerceAtLeast(4f))
    drawText(textLayoutResult = result, topLeft = Offset(x, y))
}
