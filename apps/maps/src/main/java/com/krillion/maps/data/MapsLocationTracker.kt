package com.krillion.maps.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.krillion.maps.model.LiveLocationState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Rastreador GPS + bussola 100% nativo do Android (LocationManager + SensorManager).
 * Zero Google Play Services.
 */
class MapsLocationTracker(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val _state = MutableStateFlow(LiveLocationState())
    val state: StateFlow<LiveLocationState> = _state.asStateFlow()

    @Volatile
    private var tracking = false

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var lastGpsBearing: Float? = null
    private var lastGpsSpeedMs: Float = 0f

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            applyLocation(location)
        }

        @Deprecated("Deprecated in Android API")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            // Prioriza o rumo real do GPS quando em movimento (> 1.4 m/s)
            if (lastGpsSpeedMs > 1.4f && lastGpsBearing != null) return
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val azimuthDeg = ((Math.toDegrees(orientationAngles[0].toDouble()).toFloat()) + 360f) % 360f
            val cur = _state.value
            val delta = shortestAngleDelta(cur.bearingDeg, azimuthDeg)
            if (kotlin.math.abs(delta) > 1.0f) {
                val smoothed = (cur.bearingDeg + delta * 0.28f + 360f) % 360f
                _state.value = cur.copy(bearingDeg = smoothed)
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (tracking || !hasLocationPermission()) return
        val lm = locationManager ?: return
        tracking = true

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }

        var bestLast: Location? = null
        providers.forEach { p ->
            runCatching {
                if (lm.isProviderEnabled(p)) {
                    val last = lm.getLastKnownLocation(p)
                    if (last != null && (bestLast == null || last.time > bestLast!!.time)) {
                        bestLast = last
                    }
                    lm.requestLocationUpdates(p, 1000L, 1.5f, locationListener, Looper.getMainLooper())
                }
            }
        }
        bestLast?.let { applyLocation(it) }

        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let { rotSensor ->
            runCatching {
                sensorManager?.registerListener(sensorListener, rotSensor, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    fun stop() {
        if (!tracking) return
        tracking = false
        runCatching { locationManager?.removeUpdates(locationListener) }
        runCatching { sensorManager?.unregisterListener(sensorListener) }
    }

    private fun applyLocation(loc: Location) {
        val speedMs = if (loc.hasSpeed()) loc.speed.coerceAtLeast(0f) else 0f
        lastGpsSpeedMs = speedMs
        val bearing = if (loc.hasBearing() && speedMs > 1.2f) {
            lastGpsBearing = loc.bearing
            loc.bearing
        } else {
            _state.value.bearingDeg
        }
        _state.value = LiveLocationState(
            lat = loc.latitude,
            lon = loc.longitude,
            accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else 0f,
            bearingDeg = bearing,
            speedKmh = speedMs * 3.6f,
            altitudeMeters = if (loc.hasAltitude()) loc.altitude else 0.0,
            hasFix = true,
        )
    }

    private fun shortestAngleDelta(from: Float, to: Float): Float {
        var d = (to - from) % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return d
    }
}
