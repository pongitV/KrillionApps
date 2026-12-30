package com.krillion.maps.data

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.krillion.maps.model.LiveLocationState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Rastreador GPS + bussola nativo do Android (LocationManager + LocationManagerCompat + SensorManager).
 * Zero Google Play Services.
 */
class MapsLocationTracker(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val _state = MutableStateFlow(LiveLocationState())
    val state: StateFlow<LiveLocationState> = _state.asStateFlow()

    private val _locationEnabled = MutableStateFlow(isLocationServiceEnabled())
    val locationEnabled: StateFlow<Boolean> = _locationEnabled.asStateFlow()

    @Volatile
    private var tracking = false
    private var receiverRegistered = false
    private val activeSignals = mutableListOf<CancellationSignal>()

    private val rotationMatrix = FloatArray(9)
    private val remappedRotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var isPhoneUpright = false
    private var lastGpsBearing: Float? = null
    private var lastGpsSpeedMs: Float = 0f
    private var lastFixTimeMs: Long = 0L
    private var lastFixAccuracy: Float = Float.MAX_VALUE

    private val providersReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val enabled = isLocationServiceEnabled()
            _locationEnabled.value = enabled
            if (tracking && enabled && hasLocationPermission()) {
                attachLocationProviders()
                requestImmediateFix()
            }
        }
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            applyLocation(location)
        }

        @Deprecated("Deprecated in Android API")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) {
            _locationEnabled.value = isLocationServiceEnabled()
            if (tracking && hasLocationPermission()) {
                attachLocationProviders()
                requestImmediateFix()
            }
        }

        override fun onProviderDisabled(provider: String) {
            _locationEnabled.value = isLocationServiceEnabled()
        }
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            // Prioriza o rumo real do GPS quando em movimento (> 1.4 m/s)
            if (lastGpsSpeedMs > 1.4f && lastGpsBearing != null) return
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val pitchDeg = abs(Math.toDegrees(orientationAngles[1].toDouble()))
            if (pitchDeg > 55.0) {
                isPhoneUpright = true
            } else if (pitchDeg < 40.0) {
                isPhoneUpright = false
            }
            if (isPhoneUpright) {
                SensorManager.remapCoordinateSystem(
                    rotationMatrix,
                    SensorManager.AXIS_X,
                    SensorManager.AXIS_Z,
                    remappedRotationMatrix,
                )
                SensorManager.getOrientation(remappedRotationMatrix, orientationAngles)
            }
            val azimuthDeg = ((Math.toDegrees(orientationAngles[0].toDouble()).toFloat()) + 360f) % 360f
            val cur = _state.value
            val delta = shortestAngleDelta(cur.bearingDeg, azimuthDeg)
            if (abs(delta) > 1.0f) {
                val smoothed = (cur.bearingDeg + delta * 0.28f + 360f) % 360f
                _state.value = cur.copy(bearingDeg = smoothed)
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            android.Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationServiceEnabled(): Boolean {
        val lm = locationManager ?: return false
        return runCatching { LocationManagerCompat.isLocationEnabled(lm) }.getOrElse {
            runCatching {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            }.getOrDefault(false)
        }
    }

    fun start() {
        _locationEnabled.value = isLocationServiceEnabled()
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
                addAction(LocationManager.MODE_CHANGED_ACTION)
            }
            runCatching {
                ContextCompat.registerReceiver(
                    appContext,
                    providersReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                receiverRegistered = true
            }
        }
        if (!hasLocationPermission()) return
        if (!tracking) {
            tracking = true
            sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let { rotSensor ->
                runCatching {
                    sensorManager?.registerListener(sensorListener, rotSensor, SensorManager.SENSOR_DELAY_UI)
                }
            }
        }
        attachLocationProviders()
        requestImmediateFix()
    }

    fun refreshState() {
        val enabled = isLocationServiceEnabled()
        _locationEnabled.value = enabled
        if (hasLocationPermission() && enabled) {
            if (!tracking) {
                start()
            } else {
                attachLocationProviders()
                requestImmediateFix()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun attachLocationProviders() {
        val lm = locationManager ?: return
        if (!hasLocationPermission()) return

        // Remove registros antigos antes de re-anexar para evitar duplicidade
        runCatching { lm.removeUpdates(locationListener) }

        val activeProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }
        val lastKnownProviders = activeProviders + LocationManager.PASSIVE_PROVIDER

        val now = System.currentTimeMillis()
        var freshestRecent: Location? = null
        var bestFallback: Location? = null

        lastKnownProviders.forEach { provider ->
            runCatching {
                val last = lm.getLastKnownLocation(provider) ?: return@runCatching
                if (bestFallback == null || last.time > bestFallback!!.time) {
                    bestFallback = last
                }
                if ((now - last.time) <= RECENT_FIX_MAX_AGE_MS) {
                    val cur = freshestRecent
                    if (cur == null || last.time > cur.time) {
                        freshestRecent = last
                    }
                }
            }
        }
        (freshestRecent ?: bestFallback)?.let { applyLocation(it) }

        activeProviders.forEach { provider ->
            runCatching {
                if (lm.isProviderEnabled(provider)) {
                    lm.requestLocationUpdates(
                        provider,
                        1000L,
                        0f,
                        locationListener,
                        Looper.getMainLooper(),
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun requestImmediateFix() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val lm = locationManager ?: return
        if (!hasLocationPermission() || !isLocationServiceEnabled()) return

        cancelPendingSignals()
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }
        val executor = ContextCompat.getMainExecutor(appContext)
        providers.forEach { provider ->
            runCatching {
                if (lm.isProviderEnabled(provider)) {
                    val signal = CancellationSignal()
                    synchronized(activeSignals) { activeSignals.add(signal) }
                    lm.getCurrentLocation(provider, signal, executor) { loc ->
                        if (loc != null) applyLocation(loc)
                    }
                }
            }
        }
    }

    fun stop() {
        cancelPendingSignals()
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(providersReceiver) }
            receiverRegistered = false
        }
        if (tracking) {
            tracking = false
            runCatching { locationManager?.removeUpdates(locationListener) }
            runCatching { sensorManager?.unregisterListener(sensorListener) }
        }
    }

    private fun cancelPendingSignals() {
        synchronized(activeSignals) {
            activeSignals.forEach { runCatching { it.cancel() } }
            activeSignals.clear()
        }
    }

    private fun applyLocation(loc: Location) {
        val prev = _state.value
        val fixTime = if (loc.time > 0L) loc.time else System.currentTimeMillis()
        val accuracy = if (loc.hasAccuracy()) loc.accuracy else 100f
        if (prev.hasFix) {
            val isMuchNewer = fixTime - lastFixTimeMs > 12_000L
            val isComparableAccuracy = accuracy <= lastFixAccuracy * 2.5f + 25f
            if (!isMuchNewer && !isComparableAccuracy) return
        }
        lastFixTimeMs = fixTime
        lastFixAccuracy = accuracy

        val speedMs = if (loc.hasSpeed()) loc.speed.coerceAtLeast(0f) else 0f
        lastGpsSpeedMs = speedMs
        val bearing = if (loc.hasBearing() && speedMs > 1.2f) {
            lastGpsBearing = loc.bearing
            loc.bearing
        } else {
            prev.bearingDeg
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

    companion object {
        private const val RECENT_FIX_MAX_AGE_MS = 30L * 60L * 1000L
    }
}
