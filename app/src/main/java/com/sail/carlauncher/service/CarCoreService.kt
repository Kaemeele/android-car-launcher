package com.sail.carlauncher.service

import android.Manifest
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.session.MediaSessionManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sail.carlauncher.data.location.GpsTelemetrySource
import com.sail.carlauncher.data.location.TelemetryState
import com.sail.carlauncher.data.obd.Elm327Client
import com.sail.carlauncher.data.obd.MockObdSource
import com.sail.carlauncher.data.obd.ObdData
import com.sail.carlauncher.data.obd.ObdSource
import com.sail.carlauncher.ui.dashboard.MediaNotificationListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

data class GeofenceZone(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float = 120f
)

class VehicleBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_POWER_CONNECTED ||
            action == "android.bluetooth.device.action.ACL_CONNECTED"
        ) {
            val serviceIntent = Intent(context, CarCoreService::class.java).apply {
                putExtra("trigger_action", action)
            }
            try {
                ContextCompat.startForegroundService(context, serviceIntent)
            } catch (_: Exception) {
            }
        }
    }
}

class CarCoreService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): CarCoreService = this@CarCoreService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var gpsSource: GpsTelemetrySource
    private lateinit var obdSource: ObdSource
    private lateinit var audioManager: AudioManager

    private val _telemetry = MutableStateFlow(TelemetryState())
    val telemetry: StateFlow<TelemetryState> = _telemetry.asStateFlow()

    val obdData: StateFlow<ObdData>
        get() = obdSource.obdData

    private val _speedLimitKmh = MutableStateFlow(100)
    val speedLimitKmh: StateFlow<Int> = _speedLimitKmh.asStateFlow()

    private var activeGeofenceId: String? = null
    private val geofences = mutableListOf<GeofenceZone>()
    private var lastSpeedAlertTimestamp = 0L

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_ON) {
                applyTimeBasedBrightness()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        gpsSource = GpsTelemetrySource(this)
        obdSource = if (USE_MOCK_OBD) MockObdSource() else Elm327Client(this)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        registerScreenReceiver()
        startForegroundSafely()
        startTelemetryCollection()
        obdSource.start(serviceScope, DEFAULT_ELM327_MAC)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val trigger = intent?.getStringExtra("trigger_action")
        if (trigger == Intent.ACTION_BOOT_COMPLETED || trigger == Intent.ACTION_POWER_CONNECTED) {
            applyTimeBasedBrightness()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    fun setSpeedLimit(limitKmh: Int) {
        _speedLimitKmh.value = limitKmh
    }

    fun updateGeofences(zones: List<GeofenceZone>) {
        geofences.clear()
        geofences.addAll(zones)
    }

    fun applyDayNightBrightness(isDay: Boolean) {
        if (!Settings.System.canWrite(this)) return
        Settings.System.putInt(
            contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        )
        Settings.System.putInt(
            contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            if (isDay) 230 else 45
        )
    }

    private fun applyTimeBasedBrightness() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        applyDayNightBrightness(hour in 7..19)
    }

    private fun startTelemetryCollection() {
        serviceScope.launch {
            gpsSource.observeTelemetry { _speedLimitKmh.value }.collect { state ->
                _telemetry.value = state
                evaluateGeofences(state)
                evaluateSpeedAlert(state)
            }
        }
    }

    private fun evaluateSpeedAlert(state: TelemetryState) {
        if (!state.isSpeedLimitExceeded) return
        val now = System.currentTimeMillis()
        if (now - lastSpeedAlertTimestamp > 10_000L) {
            lastSpeedAlertTimestamp = now
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
        }
    }

    private fun evaluateGeofences(state: TelemetryState) {
        if (state.latitude == 0.0 && state.longitude == 0.0) return
        val result = FloatArray(1)
        val matched = geofences.firstOrNull { zone ->
            Location.distanceBetween(
                state.latitude,
                state.longitude,
                zone.latitude,
                zone.longitude,
                result
            )
            result[0] <= zone.radiusMeters
        }

        if (matched != null && matched.id != activeGeofenceId) {
            activeGeofenceId = matched.id
            executeArrivalPowerSaving()
        } else if (matched == null) {
            activeGeofenceId = null
        }
    }

    private fun executeArrivalPowerSaving() {
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
        pauseActiveMediaSession()
        applyDayNightBrightness(isDay = false)
    }

    private fun pauseActiveMediaSession() {
        try {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val listener = ComponentName(this, MediaNotificationListener::class.java)
            val controllers = msm.getActiveSessions(listener)
            controllers.firstOrNull()?.transportControls?.pause()
        } catch (_: SecurityException) {
        }
    }

    private fun registerScreenReceiver() {
        val filter = IntentFilter(Intent.ACTION_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenReceiver, filter)
        }
    }

    private fun startForegroundSafely() {
        val channelId = "car_core_channel"
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            channelId,
            "Telemetría Vehicular",
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Sail Car Launcher")
            .setContentText("Telemetría GPS y OBD2 activos")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                var typeMask = 0
                val hasLoc = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                val hasBt = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
                if (hasLoc) typeMask = typeMask or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                if (hasBt) typeMask = typeMask or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                if (typeMask != 0) {
                    startForeground(NOTIFICATION_ID, notification, typeMask)
                } else {
                    stopSelf()
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: SecurityException) {
            stopSelf()
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                stopSelf()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: IllegalArgumentException) {
        }
        obdSource.stop()
        serviceScope.cancel()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val USE_MOCK_OBD = true
        private const val DEFAULT_ELM327_MAC = "00:1D:A5:00:00:01"
    }
}
