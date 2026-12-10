
package com.motobox.gpspro

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), LocationListener {

    // Ultra mode: request a 250 ms interval. Actual GPS delivery depends on device hardware and signal.
    private companion object {
        const val GPS_UPDATE_INTERVAL_MS = 250L
    }

    private lateinit var locationManager: LocationManager

    private lateinit var speedText: TextView
    private lateinit var maxText: TextView
    private lateinit var avgText: TextView
    private lateinit var distanceText: TextView
    private lateinit var accuracyText: TextView
    private lateinit var statusText: TextView

    private var tracking = false
    private var lastLocation: Location? = null

    private var currentSpeed = 0f
    private var maxSpeed = 0f
    private var totalDistance = 0f
    private var elapsedBeforePause = 0L
    private var sessionStart = 0L

    private val green = Color.rgb(0, 255, 130)
    private val white = Color.WHITE
    private val dark = Color.rgb(12, 16, 18)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        locationManager =
            getSystemService(Context.LOCATION_SERVICE) as LocationManager

        createDashboard()
        updateDashboard()
    }

    private fun createDashboard() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(20, 12, 20, 12)
            setBackgroundColor(dark)
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(18, 0, 0, 0)
        }

        val title = makeText(
            "MOTOBOX GPS PRO",
            20f,
            green
        )

        val speedLabel = makeText(
            "GPS SPEED",
            15f,
            white
        )

        speedText = makeText(
            "0",
            92f,
            green
        )

        val unit = makeText(
            "KM/H",
            19f,
            white
        )

        statusText = makeText(
            "GPS BELUM AKTIF",
            13f,
            Color.YELLOW
        )

        left.addView(title)
        left.addView(speedLabel)
        left.addView(speedText)
        left.addView(unit)
        left.addView(statusText)

        val metricsTitle = makeText(
            "PERFORMANCE DATA",
            16f,
            green
        )

        maxText = makeText("0 km/h", 20f, white)
        avgText = makeText("0 km/h", 20f, white)
        distanceText = makeText("0.00 km", 20f, white)
        accuracyText = makeText("--", 16f, white)

        right.addView(metricsTitle)
        right.addView(makeText("MAX SPEED", 12f, green))
        right.addView(maxText)
        right.addView(makeText("AVERAGE SPEED", 12f, green))
        right.addView(avgText)
        right.addView(makeText("DISTANCE", 12f, green))
        right.addView(distanceText)
        right.addView(makeText("GPS ACCURACY", 12f, green))
        right.addView(accuracyText)

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val startButton = makeButton("START")
        val pauseButton = makeButton("PAUSE")
        val resetButton = makeButton("RESET")

        startButton.setOnClickListener {
            startTracking()
        }

        pauseButton.setOnClickListener {
            pauseTracking()
        }

        resetButton.setOnClickListener {
            resetTracking()
        }

        buttons.addView(startButton)
        buttons.addView(pauseButton)
        buttons.addView(resetButton)

        left.addView(buttons)

        root.addView(
            left,
            LinearLayout.LayoutParams(0, -1, 1.4f)
        )

        root.addView(
            right,
            LinearLayout.LayoutParams(0, -1, 1f)
        )

        setContentView(root)
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            setPadding(4, 4, 4, 4)
        }
    }

    private fun makeButton(value: String): Button {
        return Button(this).apply {
            text = value
            textSize = 11f
            isAllCaps = true
            setTextColor(green)
            setBackgroundColor(Color.rgb(35, 45, 42))
        }
    }

    private fun startTracking() {

        if (!hasGPSPermission()) {
            requestPermissions(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                100
            )
            return
        }

        if (!locationManager.isProviderEnabled(
                LocationManager.GPS_PROVIDER
            )
        ) {
            statusText.text = "AKTIFKAN GPS HP"
            return
        }

        if (tracking) return

        tracking = true
        lastLocation = null
        sessionStart = SystemClock.elapsedRealtime()

        statusText.text = "MENCARI SINYAL GPS..."

        try {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                GPS_UPDATE_INTERVAL_MS,
                0f,
                this
            )
        } catch (e: SecurityException) {
            statusText.text = "IZIN GPS DITOLAK"
            tracking = false
        }
    }

    private fun pauseTracking() {

        tracking = false
        elapsedBeforePause +=
            SystemClock.elapsedRealtime() - sessionStart

        locationManager.removeUpdates(this)

        lastLocation = null
        statusText.text = "PENGUKURAN DIJEDA"
    }

    private fun resetTracking() {

        tracking = false
        locationManager.removeUpdates(this)

        currentSpeed = 0f
        maxSpeed = 0f
        totalDistance = 0f
        elapsedBeforePause = 0L
        sessionStart = 0L

        lastLocation = null

        statusText.text = "SIAP MEMULAI"
        updateDashboard()
    }

    private fun hasGPSPermission(): Boolean {
        return checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
        checkSelfPermission(
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == 100) {
            if (hasGPSPermission()) {
                startTracking()
            } else {
                statusText.text = "IZIN GPS DIPERLUKAN"
            }
        }
    }

    override fun onLocationChanged(location: Location) {

        if (!tracking) return

        val previous = lastLocation

        if (previous != null) {

            val delta = previous.distanceTo(location)

            if (delta >= 0f && delta < 100f) {
                totalDistance += delta
            }
        }

        val speed = if (location.hasSpeed()) {
            location.speed * 3.6f
        } else {
            0f
        }

        currentSpeed = speed.coerceAtLeast(0f)

        if (currentSpeed > maxSpeed) {
            maxSpeed = currentSpeed
        }

        lastLocation = Location(location)

        statusText.text = "GPS TERHUBUNG"

        accuracyText.text =
            if (location.hasAccuracy()) {
                "± ${location.accuracy.toInt()} meter"
            } else {
                "--"
            }

        updateDashboard()
    }

    override fun onProviderDisabled(provider: String) {
        if (provider == LocationManager.GPS_PROVIDER) {
            statusText.text = "GPS DIMATIKAN"
        }
    }

    override fun onProviderEnabled(provider: String) {
        if (provider == LocationManager.GPS_PROVIDER) {
            statusText.text = "GPS AKTIF"
        }
    }

    private fun updateDashboard() {

        speedText.text = String.format(
            Locale.US,
            "%.0f",
            currentSpeed
        )

        maxText.text = String.format(
            Locale.US,
            "%.1f km/h",
            maxSpeed
        )

        val elapsed = if (tracking) {
            elapsedBeforePause +
                SystemClock.elapsedRealtime() - sessionStart
        } else {
            elapsedBeforePause
        }

        val average = if (elapsed > 0L) {
            (totalDistance / 1000f) /
                (elapsed / 3600000f)
        } else {
            0f
        }

        avgText.text = String.format(
            Locale.US,
            "%.1f km/h",
            average
        )

        distanceText.text = String.format(
            Locale.US,
            "%.2f km",
            totalDistance / 1000f
        )
    }

    override fun onDestroy() {
        locationManager.removeUpdates(this)
        super.onDestroy()
    }
}
