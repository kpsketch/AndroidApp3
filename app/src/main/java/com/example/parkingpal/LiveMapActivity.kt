package com.example.parkingpal

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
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
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

class LiveMapActivity : AppCompatActivity() {

    // Map objects
    private lateinit var mapView: MapView
    private var mapLibreMap: MapLibreMap? = null

    // Markers
    private var userMarker: Marker? = null
    private var parkingMarker: Marker? = null

    // Screen controls
    private lateinit var locationText: TextView
    private lateinit var backButton: Button

    // Android location service
    private lateinit var locationManager: LocationManager

    // Saved parking coordinates
    private var savedLatitude: Double? = null
    private var savedLongitude: Double? = null

    // Latest GPS location received
    private var latestLocation: Location? = null

    // Prevent markers from being created before map style is ready
    private var isMapStyleReady = false

    // Same SharedPreferences name used in MainActivity
    private val preferencesName = "ParkingPalPreferences"

    // Handles location permission result
    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val fineLocationGranted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

            val coarseLocationGranted =
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (fineLocationGranted || coarseLocationGranted) {

                startLocationUpdates()

            } else {

                Toast.makeText(
                    this,
                    "Location permission is required.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    // Receives continuous location updates
    private val locationListener =
        object : LocationListener {

            override fun onLocationChanged(location: Location) {

                latestLocation = location

                updateLocationInformation(location)

                if (isMapStyleReady) {
                    updateMapMarkers(location)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize MapLibre before using MapView
        MapLibre.getInstance(this)

        setContentView(R.layout.activity_live_map)

        mapView = findViewById(R.id.mapView)
        locationText = findViewById(R.id.locationText)
        backButton = findViewById(R.id.backButton)

        locationManager =
            getSystemService(LOCATION_SERVICE) as LocationManager

        // Load the saved parked-car location
        loadSavedParkingSpot()

        // Initialize MapView
        mapView.onCreate(savedInstanceState)

        // Wait until the map is ready
        mapView.getMapAsync { map ->

            mapLibreMap = map

            // Load the demo MapLibre style
            map.setStyle(
                "https://demotiles.maplibre.org/style.json"
            ) {

                isMapStyleReady = true

                // Default starting camera position
                map.cameraPosition =
                    CameraPosition.Builder()
                        .target(
                            LatLng(
                                43.4516,
                                -80.4925
                            )
                        )
                        .zoom(10.0)
                        .build()

                // If GPS already returned a location,
                // display markers immediately
                latestLocation?.let { location ->
                    updateMapMarkers(location)
                }
            }
        }

        // Return to the main ParkingPal screen
        backButton.setOnClickListener {
            finish()
        }

        checkLocationPermission()
    }

    // Loads saved parking coordinates from SharedPreferences
    private fun loadSavedParkingSpot() {

        val preferences =
            getSharedPreferences(
                preferencesName,
                Context.MODE_PRIVATE
            )

        val latitudeString =
            preferences.getString(
                "savedLatitude",
                null
            )

        val longitudeString =
            preferences.getString(
                "savedLongitude",
                null
            )

        savedLatitude =
            latitudeString?.toDoubleOrNull()

        savedLongitude =
            longitudeString?.toDoubleOrNull()
    }

    // Checks whether location permission has been granted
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

        if (
            finePermission == PackageManager.PERMISSION_GRANTED ||
            coarsePermission == PackageManager.PERMISSION_GRANTED
        ) {

            startLocationUpdates()

        } else {

            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Starts continuous GPS or network location updates
    private fun startLocationUpdates() {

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

        if (
            finePermission != PackageManager.PERMISSION_GRANTED &&
            coarsePermission != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        try {

            if (
                locationManager.isProviderEnabled(
                    LocationManager.GPS_PROVIDER
                )
            ) {

                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    1f,
                    locationListener
                )

                locationText.text =
                    "Waiting for GPS location..."

            } else if (
                locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER
                )
            ) {

                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    1000L,
                    1f,
                    locationListener
                )

                locationText.text =
                    "Waiting for network location..."

            } else {

                locationText.text =
                    "Location services are disabled"
            }

        } catch (_: SecurityException) {

            Toast.makeText(
                this,
                "Unable to access location.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Updates the text displayed at the bottom of the map
    private fun updateLocationInformation(
        location: Location
    ) {

        val parkingLat = savedLatitude
        val parkingLng = savedLongitude

        if (
            parkingLat != null &&
            parkingLng != null
        ) {

            val parkingLocation =
                Location("parking").apply {
                    latitude = parkingLat
                    longitude = parkingLng
                }

            val distanceMeters =
                location.distanceTo(parkingLocation)

            val distanceValue =
                if (distanceMeters < 1000) {

                    "%.0f m".format(
                        distanceMeters
                    )

                } else {

                    "%.2f km".format(
                        distanceMeters / 1000
                    )
                }

            locationText.text =
                "You: %.5f, %.5f\n" +
                        "Parked Car: %.5f, %.5f\n" +
                        "Distance: %s"
                            .format(
                                location.latitude,
                                location.longitude,
                                parkingLat,
                                parkingLng,
                                distanceValue
                            )

        } else {

            locationText.text =
                "You: %.5f, %.5f\nNo parking spot saved"
                    .format(
                        location.latitude,
                        location.longitude
                    )
        }
    }

    // Updates both the current-location marker
    // and the parked-car marker
    private fun updateMapMarkers(
        location: Location
    ) {

        if (!isMapStyleReady) {
            return
        }

        val map =
            mapLibreMap ?: return

        val userLatLng =
            LatLng(
                location.latitude,
                location.longitude
            )

        // Remove previous current-location marker
        userMarker?.let {
            map.removeMarker(it)
        }

        // Add current-location marker
        userMarker =
            map.addMarker(
                MarkerOptions()
                    .position(userLatLng)
                    .title("You")
                    .snippet(
                        "Current location: %.5f, %.5f"
                            .format(
                                location.latitude,
                                location.longitude
                            )
                    )
            )

        val parkingLat = savedLatitude
        val parkingLng = savedLongitude

        if (
            parkingLat != null &&
            parkingLng != null
        ) {

            val parkingLatLng =
                LatLng(
                    parkingLat,
                    parkingLng
                )

            // Remove previous parked-car marker
            parkingMarker?.let {
                map.removeMarker(it)
            }

            // Add parked-car marker
            parkingMarker =
                map.addMarker(
                    MarkerOptions()
                        .position(parkingLatLng)
                        .title("Parked Car")
                        .snippet(
                            "Saved parking spot: %.5f, %.5f"
                                .format(
                                    parkingLat,
                                    parkingLng
                                )
                        )
                )

            // Fit both locations inside the visible map area
            val bounds =
                LatLngBounds.Builder()
                    .include(userLatLng)
                    .include(parkingLatLng)
                    .build()

            map.animateCamera(
                CameraUpdateFactory.newLatLngBounds(
                    bounds,
                    120,
                    180,
                    120,
                    420
                )
            )

        } else {

            // If no parking location exists,
            // only focus on the current location
            map.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    userLatLng,
                    15.0
                )
            )
        }
    }

    // Stops location updates when leaving this screen
    private fun stopLocationUpdates() {

        try {

            locationManager.removeUpdates(
                locationListener
            )

        } catch (_: Exception) {

            // No action needed if updates were already stopped
        }
    }

    override fun onStart() {
        super.onStart()
        mapView.onStart()
    }

    override fun onResume() {
        super.onResume()

        mapView.onResume()

        // Reload the saved parking spot
        // in case it changed on the main screen
        loadSavedParkingSpot()

        if (
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {

            startLocationUpdates()
        }
    }

    override fun onPause() {
        super.onPause()

        stopLocationUpdates()
        mapView.onPause()
    }

    override fun onStop() {
        super.onStop()
        mapView.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }

    override fun onDestroy() {
        super.onDestroy()

        stopLocationUpdates()
        mapView.onDestroy()
    }

    override fun onSaveInstanceState(
        outState: Bundle
    ) {

        super.onSaveInstanceState(
            outState
        )

        mapView.onSaveInstanceState(
            outState
        )
    }
}