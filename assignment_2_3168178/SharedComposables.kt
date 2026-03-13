package com.example.assignment_2_3168178

import android.location.Location
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
// https://developer.android.com/reference/kotlin/androidx/compose/ui/input/pointer
import androidx.compose.ui.unit.IntSize
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.detectTapGestures

// MAIN COMPASS DISPLAY COMPOSABLE
@Composable
fun WaypointDisplay(
    modifier: Modifier = Modifier,
    rotationDegrees: Float,
    waypointBearing: Float? = null,
    userLatitude: Double = 0.0,
    userLongitude: Double = 0.0,
    waypoints: List<String> = emptyList(),
    selectedWaypointIndex: Int? = null,
    onWaypointSelected: (Int) -> Unit = {}
) {
    var scaleMeters by remember { mutableFloatStateOf(500f) }

    // zoom handling
    val transformState = rememberTransformableState { zoomChange, _, _ ->
        scaleMeters = (scaleMeters / zoomChange).coerceIn(500f, 2000f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(16.dp)

            // pinch-to-zoom handler
            .transformable(transformState)

            // Tap detection (separate, no conflict)
            .pointerInput(waypoints, scaleMeters) {
                detectTapGestures { tapOffset ->
                    val tappedIndex = findTappedWaypoint(
                        offset = tapOffset,
                        size = size,
                        userLatitude = userLatitude,
                        userLongitude = userLongitude,
                        waypoints = waypoints,
                        scaleMeters = scaleMeters
                    )
                    tappedIndex?.let(onWaypointSelected)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        CompassCanvas(
            rotationDegrees = rotationDegrees,
            waypointBearing = waypointBearing,
            userLatitude = userLatitude,
            userLongitude = userLongitude,
            waypoints = waypoints,
            scaleMeters = scaleMeters,
            selectedWaypointIndex = selectedWaypointIndex,
            modifier = Modifier.fillMaxSize()
        )

        WaypointBearingInfo(
            waypointBearing = waypointBearing,
            rotationDegrees = rotationDegrees
        )
    }
}
    @Composable
fun CompassCanvas(
    rotationDegrees: Float,
    waypointBearing: Float? = null,
    userLatitude: Double,
    userLongitude: Double,
    waypoints: List<String>,
    scaleMeters: Float,
    selectedWaypointIndex: Int? = null,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {

        Canvas(modifier = Modifier.fillMaxSize()) {

            val cx = size.width / 2f
            val cy = size.height / 2f
            val radiusPx = min(size.width, size.height) / 2f

            val outerRingRadius = radiusPx - 20f
            val innerHoleRadius = radiusPx - 100f
            val waypointRadius = radiusPx - 100f
            val metersToPx = waypointRadius / scaleMeters

            // STATIC inner donut hole

            drawCircle(
                color = Color.Black,
                radius = innerHoleRadius,
                center = Offset(cx, cy)
            )


            // ROTATING COMPASS RING ONLY

            rotate(rotationDegrees, pivot = Offset(cx, cy)) {

                drawCircle(
                    color = Color.LightGray,
                    radius = outerRingRadius,
                    center = Offset(cx, cy)
                )

                drawCircle(
                    color = Color.Black,
                    radius = innerHoleRadius,
                    center = Offset(cx, cy)
                )
            }


            //  STATIC WAYPOINT DOTS
            waypoints.forEachIndexed { index, wp ->
                drawWaypointDot(
                    waypointString = wp,
                    centerX = cx,
                    centerY = cy,
                    metersToPx = metersToPx,
                    userLat = userLatitude,
                    userLon = userLongitude,
                    isSelected = (index == selectedWaypointIndex),
                    scaleMeters = scaleMeters
                )
            }


            // NEEDLE ROTATES TOWARD WAYPOINT (RELATIVE BEARING)
            if (waypointBearing != null) {
                rotate(waypointBearing, pivot = Offset(cx, cy)) {
                    drawLine(
                        color = Color.Blue,
                        start = Offset(cx, cy),
                        end = Offset(cx, cy - waypointRadius),
                        strokeWidth = 6f
                    )
                }
            }
        }
        // ROTATING LABELS (N/E/S/W)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .rotate(rotationDegrees)
        ) {
            Text("N", Modifier.align(Alignment.TopCenter).offset(y = 12.dp), color = Color.Blue)
            Text("S", Modifier.align(Alignment.BottomCenter).offset(y = (-12).dp))
            Text("E", Modifier.align(Alignment.CenterEnd).offset(x = (-12).dp))
            Text("W", Modifier.align(Alignment.CenterStart).offset(x = 12.dp))
        }
    }
}
// WAYPOINT DRAWING FUNCTIONS
private fun DrawScope.drawWaypointDot(
    waypointString: String,
    centerX: Float,
    centerY: Float,
    metersToPx: Float,
    userLat: Double,
    userLon: Double,
    isSelected: Boolean,
    scaleMeters: Float
) {
    val parts = waypointString.split(",")
    if (parts.size != 2) return

    val wpLat = parts[0].toDoubleOrNull() ?: return
    val wpLon = parts[1].toDoubleOrNull() ?: return

    val results = FloatArray(2)
    Location.distanceBetween(userLat, userLon, wpLat, wpLon, results)

    val distance = results[0]
    var bearing = results[1]

    if (distance > scaleMeters) return  // Only draw inside range
    if (bearing < 0) bearing += 360f

    // Waypoints are STATIC // no rotation correction

    val rad = Math.toRadians(bearing.toDouble())
    val x = (distance * metersToPx * sin(rad)).toFloat()
    val y = -(distance * metersToPx * cos(rad)).toFloat()


    drawCircle(
        color = if (isSelected) Color.Green else Color.Red,
        radius = 14f,
        center = Offset(centerX + x, centerY + y)
    )
}

// WAYPOINT INFO OVERLAY
//Displays bearing and relative direction to selected waypoint
@Composable
fun WaypointBearingInfo(
    waypointBearing: Float?,
    rotationDegrees: Float
) {
    if (waypointBearing == null) return

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(bottom = 40.dp)
    ) {
        BearingText(waypointBearing)
        DirectionText(waypointBearing, rotationDegrees)
    }
}

@Composable
fun BearingText(bearing: Float) {
    Text(
        text = "Waypoint: ${"%.1f".format(bearing)}",
        color = Color.LightGray,
        fontSize = 14.sp
    )
}
@Composable
fun DirectionText(waypointBearing: Float, rotationDegrees: Float) {
    val relativeBearing = (waypointBearing - rotationDegrees + 360) % 360
    val direction = calculateDirection(relativeBearing)

    Text(
        text = direction,
        color = Color.Green,
        fontSize = 14.sp
    )
}

// Converts relative bearing to cardinal direction text
private fun calculateDirection(relativeBearing: Float): String {
    return when {
        relativeBearing < 45 || relativeBearing >= 315 -> "Front"    // 0° = Front
        relativeBearing < 135 -> "Right"                              // 90° = Right
        relativeBearing < 225 -> "Behind"                             // 180° = Behind
        else -> "Left"                                                // 270° = Left
    }
}
// UI HELPER COMPOSABLE
@Composable
fun ShowWhyNotificationNeeded(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Location Permission") },
        text = { Text("Enable permissions.") },
        confirmButton = {
            TextButton(onClick = { onDismiss() }) {
                Text("Dismiss")
            }
        }
    )
}

// Save Waypoint Button - only shows when tracking
@Composable
fun SaveWaypointButton(
    startedTracking: Boolean,
    latitude: String,
    longitude: String,
    onSaveWaypoint: (String, String) -> Unit
) {
    if (startedTracking && latitude != "Latitude: N/A") {
        Button(onClick = {
            try {
                val cleanLat = latitude.replace("Latitude: ", "").toDouble()
                val cleanLon = longitude.replace("Longitude: ", "").toDouble()
                onSaveWaypoint(cleanLat.toString(), cleanLon.toString())
            } catch (e: NumberFormatException) {
                e.printStackTrace()
            }
        }) {
            Text("Save Waypoint")
        }
    }
}

// Clear Waypoints Button
@Composable
fun ClearWaypointsButton(
    onClearClick: () -> Unit
) {
    Button(onClick = onClearClick) {
        Text("Clear All Waypoints")
    }
}

// Clear Waypoints Confirmation Dialog
@Composable
fun ClearWaypointsDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Waypoints?") },
        text = { Text("This will delete all saved waypoints.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Clear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// Waypoint List Item with Tap/Long-Press
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WaypointListItem(
    index: Int,
    waypoint: String,
    isSelected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val parts = waypoint.split(",")
    if (parts.size == 2) {
        Text(
            text = "${index + 1}. Lat: ${parts[0]}, Lon: ${parts[1]}",
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isSelected) Color.LightGray else Color.Transparent)
                .combinedClickable(
                    onClick = onTap,
                    onLongClick = onLongPress
                )
                .padding(16.dp)
        )
    }
}

// GPS Info Panel
@Composable
fun GPSInfoPanel(
    rotation: String,
    latitude: String,
    longitude: String,
    rotationDegrees: Float
) {
    Text(text = rotation)
    Text(text = latitude)
    Text(text = longitude)
    Text("Compass Bearing: ${"%.1f".format(rotationDegrees)}°")
}

// Distance Display
@Composable
fun DistanceDisplay(
    selectedWaypointIndex: Int?,
    distance: String
) {
    if (selectedWaypointIndex != null) {
        Text(text = "Distance: $distance")
    }
}

// GPS Tracking Button
@Composable
fun GPSTrackingButton(
    startedTracking: Boolean,
    onToggleTracking: () -> Unit
) {
    Button(onClick = onToggleTracking) {
        Text(if (startedTracking) "Stop GPS Tracking" else "Start GPS Tracking")
    }
}

// Section Divider
@Composable
fun SectionDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(Color.Gray)
    )
    Spacer(modifier = Modifier.height(8.dp))
}
private fun findTappedWaypoint(
    offset: Offset,
    size: IntSize,
    userLatitude: Double,
    userLongitude: Double,
    waypoints: List<String>,
    scaleMeters: Float
): Int? {

    val cx = size.width / 2f
    val cy = size.height / 2f

    val innerRadius = min(size.width, size.height) / 2f - 100f
    val metersToPx = innerRadius / scaleMeters

    // Convert tap to local compass coordinates
    val tapX = offset.x - cx
    val tapY = offset.y - cy

    //  Waypoints are static, NO rotation correction
    val fixedX = tapX
    val fixedY = tapY

    var bestIndex: Int? = null
    var bestDistPx = Float.MAX_VALUE

    //  SINGLE LOOP - check
    for (index in waypoints.indices) {

        val wp = waypoints[index]
        val parts = wp.split(",")

        if (parts.size != 2) continue

        val wpLat = parts[0].toDoubleOrNull() ?: continue
        val wpLon = parts[1].toDoubleOrNull() ?: continue

        val res = FloatArray(2)
        Location.distanceBetween(
            userLatitude,
            userLongitude,
            wpLat,
            wpLon,
            res
        )

        val distM = res[0]
        var bearing = res[1]

        // Skip waypoints outside current zoom
        if (distM > scaleMeters) continue

        // Normalize bearing
        if (bearing < 0) bearing += 360f

        // Convert polar to Cartesian
        val rad = Math.toRadians(bearing.toDouble())
        val wpX = (distM * metersToPx * sin(rad)).toFloat()
        val wpY = -(distM * metersToPx * cos(rad)).toFloat()

        // Distance from tap to waypoint (in pixels)
        val distPx = sqrt(
            (fixedX - wpX).pow(2) +
                    (fixedY - wpY).pow(2)
        )

        // Pick closest waypoint within tap radius
        if (distPx < 35f && distPx < bestDistPx) {
            bestDistPx = distPx
            bestIndex = index
        }
    }

    return bestIndex
}
fun checkAutoAdvanceWaypoint(
    userLat: Double,
    userLon: Double,
    waypoints: List<String>,
    currentIndex: Int?
): Int? {
    if (currentIndex == null) return null
    if (currentIndex >= waypoints.size - 1) return null  // No next waypoint

    val currentParts = waypoints[currentIndex].split(",")
    val nextParts = waypoints[currentIndex + 1].split(",")

    if (currentParts.size != 2 || nextParts.size != 2) return null

    val wLat = currentParts[0].toDoubleOrNull() ?: return null
    val wLon = currentParts[1].toDoubleOrNull() ?: return null

    val results = FloatArray(2)
    Location.distanceBetween(userLat, userLon, wLat, wLon, results)
    val distance = results[0]

    //  Auto-select next waypoint when within 10m
    return if (distance <= 10f) currentIndex + 1 else null
}
