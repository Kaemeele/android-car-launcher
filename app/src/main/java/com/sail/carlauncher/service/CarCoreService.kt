package com.sail.carlauncher.service

import android.Manifest
import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sail.carlauncher.data.location.GpsTelemetrySource
import com.sail.carlauncher.data.location.TelemetryState
import com.sail.carlauncher.data.obd.MockObdSource
import com.sail.carlauncher.data.obd.ObdData
import com.sail.carlauncher.data.obd.ObdSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

class VehicleBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_POWER_CONNECTED) {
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
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private lateinit var gpsSource: GpsTelemetrySource
    private lateinit var obdSource: ObdSource

    private val _telemetry = MutableStateFlow(TelemetryState())
    val telemetry: StateFlow<TelemetryState> = _telemetry.asStateFlow()

    val obdData: StateFlow<ObdData>
        get() = obdSource.obdData

    private val _speedLimitKmh = MutableStateFlow(100)

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_ON) {
                serviceScope.launch {
                    applyTimeBasedBrightness()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        gpsSource = GpsTelemetrySource(this)
        obdSource = MockObdSource()

        registerScreenReceiver()
        startForegroundSafely()
        startTelemetryCollection()
        obdSource.start(serviceScope, null)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val trigger = intent?.getStringExtra("trigger_action")
        if (trigger == Intent.ACTION_BOOT_COMPLETED || trigger == Intent.ACTION_POWER_CONNECTED) {
            serviceScope.launch {
                applyTimeBasedBrightness()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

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
            }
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
                val hasLoc = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
                if (hasLoc) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                    )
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
    }
}
