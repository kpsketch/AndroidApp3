package com.example.parkingpal

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt
import android.content.Intent

class MainActivity : AppCompatActivity(), SensorEventListener {

    // TextViews used to display location, distance, and direction information
    private lateinit var currentLocationText: TextView
    private lateinit var savedLocationText: TextView
    private lateinit var distanceText: TextView
    private lateinit var directionText: TextView
    private lateinit var bearingText: TextView

    // Buttons used for the main ParkingPal actions
    private lateinit var updateLocationButton: Button
    private lateinit var saveParkingButton: Button
    private lateinit var clearParkingButton: Button

    private lateinit var liveMapButton: Button

    // LocationManager is used to receive GPS/location updates
    private lateinit var locationManager: LocationManager

    // SensorManager is used to access the phone's device sensors
    private lateinit var sensorManager: SensorManager

    // Accelerometer and magnetic field sensors are used for compass direction
    private var accelerometer: Sensor? = null
    private var magneticField: Sensor? = null

    // Stores the latest accelerometer and magnetic field sensor values
    private var gravityValues: FloatArray? = null
    private var magneticValues: FloatArray? = null

    // Stores the direction the phone is currently facing
    private var currentHeading = 0f

    // Stores the user's current GPS coordinates
    private var currentLatitude: Double? = null
    private var currentLongitude: Double? = null

    // Stores the GPS coordinates where the car was parked
    private var savedLatitude: Double? = null
    private var savedLongitude: Double? = null

    // Name used for SharedPreferences storage
    private val preferencesName = "ParkingPalPreferences"

    // Handles the result of the location permission request
    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val fineLocationGranted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

            val coarseLocationGranted =
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            // If either permission is granted, request the current location
            if (fineLocationGranted || coarseLocationGranted) {
                getCurrentLocation()
            } else {
                Toast.makeText(
                    this,
                    "Location permission is required.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    // Receives a fresh location update from the GPS provider
    private val locationListener = object : LocationListener {

        override fun onLocationChanged(location: Location) {

            // Update the app with the new GPS coordinates
            updateCurrentLocation(location)

            // Stop listening after receiving one fresh location
            locationManager.removeUpdates(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Connect the TextViews from activity_main.xml
        currentLocationText = findViewById(R.id.currentLocationText)
        savedLocationText = findViewById(R.id.savedLocationText)
        distanceText = findViewById(R.id.distanceText)
        directionText = findViewById(R.id.directionText)
        bearingText = findViewById(R.id.bearingText)

        // Connect the buttons from activity_main.xml
        updateLocationButton = findViewById(R.id.updateLocationButton)
        saveParkingButton = findViewById(R.id.saveParkingButton)
        clearParkingButton = findViewById(R.id.clearParkingButton)
        liveMapButton = findViewById(R.id.liveMapButton)

        // Get the Android location service
        locationManager =
            getSystemService(Context.LOCATION_SERVICE) as LocationManager

        // Get the Android sensor service
        sensorManager =
            getSystemService(Context.SENSOR_SERVICE) as SensorManager

        // Get the accelerometer sensor
        accelerometer =
            sensorManager.getDefaultSensor(
                Sensor.TYPE_ACCELEROMETER
            )

        // Get the magnetic field sensor
        magneticField =
            sensorManager.getDefaultSensor(
                Sensor.TYPE_MAGNETIC_FIELD
            )

        // Load a previously saved parking spot if one exists
        loadSavedParkingSpot()

        // Update the user's current GPS location
        updateLocationButton.setOnClickListener {
            checkLocationPermission()
        }

        // Save the current GPS location as the parking spot
        saveParkingButton.setOnClickListener {
            saveParkingSpot()
        }

        // Remove the stored parking location
        clearParkingButton.setOnClickListener {
            clearParkingSpot()
        }

        // Open the live map screen
        liveMapButton.setOnClickListener {
            val intent = Intent(this, LiveMapActivity::class.java)
            startActivity(intent)
        }


        // Check location permission when the app first opens
        checkLocationPermission()
    }

    // Checks whether the app has permission to access the user's location
    private fun checkLocationPermission() {

        val finePermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            )

        val coarsePermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )

        // If permission already exists, get the current location
        if (
            finePermission == PackageManager.PERMISSION_GRANTED ||
            coarsePermission == PackageManager.PERMISSION_GRANTED
        ) {
            getCurrentLocation()
        } else {

            // Ask the user for location permission
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Requests a fresh location from the GPS or network provider
    private fun getCurrentLocation() {

        val finePermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            )

        val coarsePermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )

        // Do not continue if location permission is missing
        if (
            finePermission != PackageManager.PERMISSION_GRANTED &&
            coarsePermission != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        currentLocationText.text = "Getting current location..."

        try {

            // GPS is preferred because it normally provides more accurate results
            if (
                locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER
                )
            ) {

                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    0L,
                    0f,
                    locationListener
                )

            } else if (
                locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER
                )
            ) {

                // Use network location if GPS is unavailable
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    0L,
                    0f,
                    locationListener
                )

            } else {

                currentLocationText.text =
                    "Location services are disabled"

                Toast.makeText(
                    this,
                    "Please enable location services.",
                    Toast.LENGTH_SHORT
                ).show()
            }

        } catch (_: SecurityException) {

            Toast.makeText(
                this,
                "Unable to access location.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Updates the screen when a new GPS location is received
    private fun updateCurrentLocation(location: Location) {

        // Save the current latitude and longitude
        currentLatitude = location.latitude
        currentLongitude = location.longitude

        // Display the current coordinates
        currentLocationText.text =
            "Latitude: %.5f\nLongitude: %.5f".format(
                location.latitude,
                location.longitude
            )

        // Recalculate distance and direction whenever location changes
        updateDistance()
        updateDirection()
    }

    // Saves the current location as the parked car location
    private fun saveParkingSpot() {

        val latitude = currentLatitude
        val longitude = currentLongitude

        // The app cannot save a parking spot without a current location
        if (latitude == null || longitude == null) {

            Toast.makeText(
                this,
                "Get your current location first.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // Store the current coordinates in memory
        savedLatitude = latitude
        savedLongitude = longitude

        // Open SharedPreferences so the parking spot remains after closing the app
        val preferences =
            getSharedPreferences(
                preferencesName,
                Context.MODE_PRIVATE
            )

        // Save the latitude and longitude
        preferences.edit()
            .putString(
                "savedLatitude",
                latitude.toString()
            )
            .putString(
                "savedLongitude",
                longitude.toString()
            )
            .apply()

        // Display the saved coordinates
        savedLocationText.text =
            "Latitude: %.5f\nLongitude: %.5f".format(
                latitude,
                longitude
            )

        // The user is at the car when the parking location is first saved
        distanceText.text = "0 m"

        // Update the direction information
        updateDirection()

        Toast.makeText(
            this,
            "Parking spot saved!",
            Toast.LENGTH_SHORT
        ).show()
    }

    // Loads a previously saved parking spot from SharedPreferences
    private fun loadSavedParkingSpot() {

        val preferences =
            getSharedPreferences(
                preferencesName,
                Context.MODE_PRIVATE
            )

        // Read the saved latitude
        val latitudeString =
            preferences.getString(
                "savedLatitude",
                null
            )

        // Read the saved longitude
        val longitudeString =
            preferences.getString(
                "savedLongitude",
                null
            )

        // Only continue if both saved values exist
        if (
            latitudeString != null &&
            longitudeString != null
        ) {

            savedLatitude =
                latitudeString.toDoubleOrNull()

            savedLongitude =
                longitudeString.toDoubleOrNull()

            if (
                savedLatitude != null &&
                savedLongitude != null
            ) {

                // Display the saved parking coordinates
                savedLocationText.text =
                    "Latitude: %.5f\nLongitude: %.5f".format(
                        savedLatitude,
                        savedLongitude
                    )
            }
        }
    }

    // Calculates the distance between the user and the parked car
    private fun updateDistance() {

        val currentLat = currentLatitude
        val currentLng = currentLongitude
        val parkingLat = savedLatitude
        val parkingLng = savedLongitude

        // Distance cannot be calculated until both locations are available
        if (
            currentLat == null ||
            currentLng == null ||
            parkingLat == null ||
            parkingLng == null
        ) {

            distanceText.text = "--"
            return
        }

        // Create a Location object for the user's current position
        val currentLocation =
            Location("current").apply {
                latitude = currentLat
                longitude = currentLng
            }

        // Create a Location object for the parked car
        val parkingLocation =
            Location("parking").apply {
                latitude = parkingLat
                longitude = parkingLng
            }

        // Android calculates the straight-line distance in metres
        val distanceMeters =
            currentLocation.distanceTo(parkingLocation)

        // Show metres for short distances and kilometres for longer distances
        distanceText.text =
            if (distanceMeters < 1000) {
                "%.0f m".format(distanceMeters)
            } else {
                "%.2f km".format(distanceMeters / 1000)
            }
    }

    // Calculates the compass direction and turn instruction to the parked car
    private fun updateDirection() {

        val currentLat = currentLatitude
        val currentLng = currentLongitude
        val parkingLat = savedLatitude
        val parkingLng = savedLongitude

        // Direction cannot be calculated until both locations are available
        if (
            currentLat == null ||
            currentLng == null ||
            parkingLat == null ||
            parkingLng == null
        ) {

            directionText.text = "--"
            bearingText.text = "Save a parking spot first"
            return
        }

        // Create the current user location
        val currentLocation =
            Location("current").apply {
                latitude = currentLat
                longitude = currentLng
            }

        // Create the parked car location
        val parkingLocation =
            Location("parking").apply {
                latitude = parkingLat
                longitude = parkingLng
            }

        // Calculate the bearing from the user to the car
        var bearing =
            currentLocation.bearingTo(parkingLocation)

        // Convert negative bearings into a 0 to 360 degree range
        if (bearing < 0) {
            bearing += 360
        }

        // Convert the bearing into a direction such as N, E, SW, etc.
        val compassDirection =
            getCompassDirection(bearing)

        // Calculate where the car is relative to the phone's current heading
        var relativeAngle =
            bearing - currentHeading

        if (relativeAngle < 0) {
            relativeAngle += 360
        }

        // Decide whether the user should go straight, right, left, or behind
        val turnInstruction =
            when {
                relativeAngle < 22.5 ||
                        relativeAngle >= 337.5 ->
                    "Straight Ahead"

                relativeAngle < 157.5 ->
                    "Turn Right"

                relativeAngle < 202.5 ->
                    "Behind You"

                else ->
                    "Turn Left"
            }

        // Display the compass direction and turn instruction
        directionText.text =
            "$compassDirection  $turnInstruction"

        // Display the car bearing and phone heading for testing
        bearingText.text =
            "Car bearing: ${bearing.roundToInt()}° | " +
                    "Phone heading: ${currentHeading.roundToInt()}°"
    }

    // Converts a bearing in degrees into a compass direction
    private fun getCompassDirection(
        bearing: Float
    ): String {

        return when {

            bearing >= 337.5 || bearing < 22.5 ->
                "N ↑"

            bearing < 67.5 ->
                "NE ↗"

            bearing < 112.5 ->
                "E →"

            bearing < 157.5 ->
                "SE ↘"

            bearing < 202.5 ->
                "S ↓"

            bearing < 247.5 ->
                "SW ↙"

            bearing < 292.5 ->
                "W ←"

            else ->
                "NW ↖"
        }
    }

    // Called whenever the accelerometer or magnetic field sensor changes
    override fun onSensorChanged(
        event: SensorEvent?
    ) {

        if (event == null) {
            return
        }

        // Store the latest sensor values
        when (event.sensor.type) {

            Sensor.TYPE_ACCELEROMETER -> {
                gravityValues =
                    event.values.clone()
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                magneticValues =
                    event.values.clone()
            }
        }

        val gravity = gravityValues
        val magnetic = magneticValues

        // Both sensors are required to calculate phone orientation
        if (
            gravity != null &&
            magnetic != null
        ) {

            // Rotation matrix is used to combine both sensor readings
            val rotationMatrix =
                FloatArray(9)

            // This array stores azimuth, pitch, and roll
            val orientationValues =
                FloatArray(3)

            val success =
                SensorManager.getRotationMatrix(
                    rotationMatrix,
                    null,
                    gravity,
                    magnetic
                )

            if (success) {

                // Calculate the device orientation
                SensorManager.getOrientation(
                    rotationMatrix,
                    orientationValues
                )

                // The first value is the azimuth or compass heading
                var azimuth =
                    Math.toDegrees(
                        orientationValues[0].toDouble()
                    ).toFloat()

                // Keep the heading between 0 and 360 degrees
                if (azimuth < 0) {
                    azimuth += 360
                }

                currentHeading = azimuth

                // Update the direction to the parked car
                updateDirection()
            }
        }
    }

    // Required by SensorEventListener
    override fun onAccuracyChanged(
        sensor: Sensor?,
        accuracy: Int
    ) {
        // No action is required here for this assignment
    }

    // Removes the stored parking location
    private fun clearParkingSpot() {

        // Clear the saved coordinates from memory
        savedLatitude = null
        savedLongitude = null

        val preferences =
            getSharedPreferences(
                preferencesName,
                Context.MODE_PRIVATE
            )

        // Remove the saved coordinates from SharedPreferences
        preferences.edit()
            .remove("savedLatitude")
            .remove("savedLongitude")
            .apply()

        // Reset the display
        savedLocationText.text =
            "No parking spot saved"

        distanceText.text = "--"

        directionText.text = "--"

        bearingText.text =
            "Save a parking spot first"

        Toast.makeText(
            this,
            "Parking spot cleared.",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onResume() {
        super.onResume()

        // Start listening to the accelerometer when the app is active
        accelerometer?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_UI
            )
        }

        // Start listening to the magnetic field sensor
        magneticField?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_UI
            )
        }
    }

    override fun onPause() {
        super.onPause()

        // Stop sensor updates when the app is no longer active
        // This helps reduce unnecessary battery use
        sensorManager.unregisterListener(this)

        // Also stop any remaining location updates
        try {
            locationManager.removeUpdates(
                locationListener
            )
        } catch (_: Exception) {
            // No action is required if location updates were already stopped
        }
    }
}