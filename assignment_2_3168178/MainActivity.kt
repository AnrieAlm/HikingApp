//Name: Anriel Almeida
//Student Number: 3168178
package com.example.assignment_2_3168178

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
//waypoint list
import androidx.compose.runtime.mutableStateListOf
import java.io.File
import java.io.BufferedReader
import java.io.FileReader
import java.io.BufferedWriter
import java.io.FileWriter
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.mutableFloatStateOf


//NEW HELPER - Uses Location.distanceBetween
//Returns Pair<distance in meters, bearing in degrees>
fun distanceAndBearing(
    userLat: Double,
    userLon: Double,
    wpLat: Double,
    wpLon: Double
): Pair<Float, Float> {
    val results = FloatArray(2)
    Location.distanceBetween(userLat, userLon, wpLat, wpLon, results)

    val distance = results[0]  // meters
    var bearing = results[1]   // degrees (-180 to 180)

    // Normalize bearing to 0-360
    if (bearing < 0) bearing += 360

    return distance to bearing
}

@SuppressLint("MutableCollectionMutableState")
class MainActivity : ComponentActivity(), SensorEventListener {

    // Compass Rotation Vector Sensor
    private var rotationDegrees by mutableFloatStateOf(0f)
    private var rotation by mutableStateOf("Rotation vector: N/A")
    private lateinit var sensorManager: SensorManager

    // GPS Location Tracking
    private var latitude by mutableStateOf("Latitude: N/A")
    private var longitude by mutableStateOf("Longitude: N/A")
    private var requestedGPS by mutableStateOf(false)
    private var deniedGPS by mutableStateOf(false)
    private var startedTracking by mutableStateOf(false)
    private lateinit var locationManager: LocationManager
    private var waypointBearing by mutableStateOf<Float?>(null)
    private var selectedWaypointIndex by mutableStateOf<Int?>(null) // choosing wp
    private var showClearDialog by mutableStateOf(false) // for clear dialog
    // for waypoints
    private var waypoints by mutableStateOf(mutableStateListOf<String>())
    private var distanceToWaypoint by mutableStateOf("-- m")

    // Location listener that will update our latitude and longitude strings
    // Location listener calculates BOTH bearing AND distance
    private val locationListener = LocationListener { location ->

        // Update location state
        latitude = "Latitude: ${location.latitude}"
        longitude = "Longitude: ${location.longitude}"

        //  AUTO-ADVANCE WAYPOINT (Task 18)
        selectedWaypointIndex?.let { idx ->
            val newIndex = checkAutoAdvanceWaypoint(
                location.latitude,
                location.longitude,
                waypoints,
                idx
            )

            if (newIndex != null) {
                selectedWaypointIndex = newIndex

                val parts = waypoints[newIndex].split(",")
                val lat = parts[0].toDouble()
                val lon = parts[1].toDouble()

                val (distance, bearing) = distanceAndBearing(
                    location.latitude,
                    location.longitude,
                    lat,
                    lon
                )

                waypointBearing = bearing
                distanceToWaypoint = "${distance.toInt()} m"
            }
        }

        //  NORMAL bearing + distance update for CURRENT waypoint
        selectedWaypointIndex?.let { idx ->
            if (idx < waypoints.size) {
                val parts = waypoints[idx].split(",")
                val lat = parts[0].toDouble()
                val lon = parts[1].toDouble()

                val (distance, bearing) = distanceAndBearing(
                    location.latitude,
                    location.longitude,
                    lat,
                    lon
                )

                waypointBearing = bearing
                distanceToWaypoint = "${distance.toInt()} m"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize Sensor Manager
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager

        // Initialize Location Manager
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        loadWaypointsFromFile()


       setContent {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // A waypoint is a specific location on Earth that you want to travel tO.
                // It has latitude and longitude

                // GPS Info Panel
                GPSInfoPanel(
                    rotation = rotation,
                    latitude = latitude,
                    longitude = longitude,
                    rotationDegrees = rotationDegrees
                )

                // Distance Display
                DistanceDisplay(
                    selectedWaypointIndex = selectedWaypointIndex,
                    distance = distanceToWaypoint
                )

                SectionDivider()

                // GPS Tracking Button
                GPSTrackingButton(
                    startedTracking = startedTracking,
                    onToggleTracking = {
                        if (startedTracking)
                            removeLocationListener()
                        else
                            addLocationListener()
                    }
                )

                SaveWaypointButton(
                    startedTracking = startedTracking,
                    latitude = latitude,
                    longitude = longitude,
                    onSaveWaypoint = { lat, lon ->
                        val waypoint = "$lat,$lon"
                        waypoints.add(waypoint)
                        saveWaypointsToFile()
                    }
                )

                ClearWaypointsButton(  // to clear pts
                    onClearClick = { showClearDialog = true }
                )

                SectionDivider()
                Spacer(modifier = Modifier.height(8.dp))

                // Compass display
                Box(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    WaypointDisplay(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        rotationDegrees = rotationDegrees,
                        waypointBearing = waypointBearing,
                        userLatitude = latitude.replace("Latitude: ", "").toDoubleOrNull() ?: 0.0,
                        userLongitude = longitude.replace("Longitude: ", "").toDoubleOrNull() ?: 0.0,
                        waypoints = waypoints,
                        selectedWaypointIndex = selectedWaypointIndex,
                        onWaypointSelected = { index ->
                            selectedWaypointIndex = index

                            val wp = waypoints[index].split(",")
                            val wpLat = wp[0].toDouble()
                            val wpLon = wp[1].toDouble()

                            val userLat = latitude.replace("Latitude: ", "").toDoubleOrNull() ?: 0.0
                            val userLon = longitude.replace("Longitude: ", "").toDoubleOrNull() ?: 0.0

                            val (distance, bearing) = distanceAndBearing(
                                userLat, userLon, wpLat, wpLon
                            )


                            waypointBearing = bearing
                            distanceToWaypoint = "${distance.toInt()} m"   // STORE AS STRING
                        }
                    )

                }

                Spacer(modifier = Modifier.height(8.dp))
                SectionDivider()

                // Dynamic scrollable list
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)  // Takes remaining space
                ) {
                    item {
                        Text(text = "Saved Waypoints:")
                    }

                    items(waypoints.size) { index ->
                        WaypointListItem(
                            index = index,
                            waypoint = waypoints[index],
                            isSelected = selectedWaypointIndex == index,
                            onTap = {
                                selectedWaypointIndex = index

                                // Calculate initial bearing when waypoint is selected
                                val waypoint = waypoints[index]
                                val parts = waypoint.split(",")
                                if (parts.size == 2) {
                                    val wpLat = parts[0].toDoubleOrNull()
                                    val wpLon = parts[1].toDoubleOrNull()

                                    val userLat = latitude.replace("Latitude: ", "").toDoubleOrNull()
                                    val userLon = longitude.replace("Longitude: ", "").toDoubleOrNull()

                                    if (wpLat != null && wpLon != null && userLat != null && userLon != null) {
                                        //  Use distanceAndBearing helper
                                        val (distance, bearing) = distanceAndBearing(
                                            userLat, userLon, wpLat, wpLon
                                        )
                                        waypointBearing = bearing
                                        distanceToWaypoint = "${distance.toInt()} m"
                                    } else {
                                        waypointBearing = null
                                        distanceToWaypoint = "-"
                                    }
                                } else {
                                    waypointBearing = null
                                    distanceToWaypoint = "-- m"
                                }
                            },
                            onLongPress = { }
                        )
                    }
                }
            }

            val permissionLauncher =
                rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
                    // check that have our permissions first. if not set the requested variable and immediately return
                    val allGranted = permissions.values.reduce { acc, granted -> acc && granted }
                    if (!allGranted) {
                        deniedGPS = true
                    }
                    requestedGPS = false
                }

            if (requestedGPS) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }

            if (deniedGPS) {
                ShowWhyNotificationNeeded {
                    deniedGPS = false
                }
            }

            // Clear Waypoints Dialog
            if (showClearDialog) {
                ClearWaypointsDialog(
                    onConfirm = {
                        waypoints = mutableStateListOf()
                        selectedWaypointIndex = null
                        waypointBearing = null
                        distanceToWaypoint = "-- m"
                        saveWaypointsToFile()
                        showClearDialog = false
                    },
                    onDismiss = {
                        showClearDialog = false
                    }
                )
            }
        }
    } // onCreate

    // Proper sensor, lifecycle management
    override fun onResume() {
        super.onResume()
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        val hasLocationPermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!hasLocationPermission) {
            removeLocationListener()   // prevents crash
            deniedGPS = true
        }
    }

    // Unregister sensor to prevent memory leak
    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    // private function that will attempt to register a location listener that will update the location of the device every 5 seconds.
    private fun addLocationListener() {
        // check that have our permissions first. if not set the requested variable and immediately return
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestedGPS = true
            return
        }

        // get access to the location manager service
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager

        // register the location listener that will update the string after every 5 seconds
        lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000, 0f, locationListener)
        startedTracking = true
    }

    // private function that will remove our location listener and will reset the strings
    private fun removeLocationListener() {
        // get access to the location manager service
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager

        // remove the listener and reset the strings
        lm.removeUpdates(locationListener)
        latitude = "Latitude: --"
        longitude = "Longitude: --"
        distanceToWaypoint = "-- m"     // Clear stale distance
        waypointBearing = null           // Remove bearing (hides needle)
        startedTracking = false
    }

    // listener that will calculate the rotation vector based on the sensor values provided
    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        // unlike the other sensors need to do a bit of work with the vector have received in order to get the orientation.
        // first thing need it to extract the rotation matrix from the vector and then using that
        // rotation matrix can determine the orientation. the rotation matrix is a 4x4 matrix as a single dimension array
        // and the orientation vector is four elements long
        val rotationMatrix = FloatArray(16)
        val orientationVector = FloatArray(4)
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        SensorManager.getOrientation(rotationMatrix, orientationVector)

        // currently the orientation values are unitless but will now convert them into degrees in order to make them
        // meaningful and much easier to interpret
        orientationVector[0] = Math.toDegrees(orientationVector[0].toDouble()).toFloat()
        orientationVector[1] = Math.toDegrees(orientationVector[1].toDouble()).toFloat()
        orientationVector[2] = Math.toDegrees(orientationVector[2].toDouble()).toFloat()
        rotationDegrees = -orientationVector[0] // Compass direction

        rotation =
            "rotation (bearing degrees) Z: %.2f°\nrotation (pitch degrees) X: %.2f°\nrotation (roll degrees) Y: %.2f°"
                .format(orientationVector[0], orientationVector[1], orientationVector[2])
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // will do nothing here for the moment
    }

    private fun loadWaypointsFromFile() {
        val file = File(filesDir, "waypoints.txt")
        if (file.exists()) {
            val list = mutableListOf<String>()
            var reader: BufferedReader? = null
            try {
                reader = BufferedReader(FileReader(file))
                var line = reader.readLine()
                while (line != null) {
                    if (line.isNotBlank()) {
                        list.add(line)
                    }
                    line = reader.readLine()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                reader?.close()
            }
            waypoints = mutableStateListOf(*list.toTypedArray())
        }
    }

    // Save waypoints to file
    private fun saveWaypointsToFile() {
        val file = File(filesDir, "waypoints.txt")
        var writer: BufferedWriter? = null
        try {
            writer = BufferedWriter(FileWriter(file))
            for (wp in waypoints) {
                writer.write("$wp\n")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            writer?.close()
        }
    }
}