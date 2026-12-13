package com.karthik.share

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Runs only while the person has sharing switched on; it publishes their current location under
 * their own code and nothing else. It never starts itself and never flips connectivity — see
 * MainActivity/KarthikShareViewModel for the toggle that starts and stops it.
 */
class KarthikShareLocationService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var fused: FusedLocationProviderClient? = null
    private var callback: LocationCallback? = null
    private var identity: KarthikIdentity? = null
    private var publishJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = KarthikIdentity(applicationContext)
        identity = id
        startForeground(KarthikShareConstants.NOTIF_ID, buildNotification())

        val client = LocationServices.getFusedLocationProviderClient(applicationContext)
        fused = client
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            KarthikShareConstants.UPDATE_INTERVAL_MS
        ).setMinUpdateIntervalMillis(2000L).build()

        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc: Location = result.lastLocation ?: return
                publishJob?.cancel()
                publishJob = scope.launch {
                    try {
                        KarthikShareRepo.publish(
                            code = id.myCode,
                            name = id.myName,
                            lat = loc.latitude,
                            lng = loc.longitude,
                            accuracy = loc.accuracy,
                            sharing = true
                        )
                    } catch (e: Exception) {
                        // network hiccup; the next fix will retry
                    }
                }
            }
        }
        callback = cb
        try {
            client.requestLocationUpdates(request, cb, mainLooper)
        } catch (e: SecurityException) {
            stopSelf()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        callback?.let { fused?.removeLocationUpdates(it) }
        val id = identity
        if (id != null) {
            // best-effort: tell viewers sharing has stopped, right away rather than waiting it out
            scope.launch {
                try {
                    KarthikShareRepo.markStopped(id.myCode)
                } catch (e: Exception) {
                    // offline; viewers will see the share go stale instead
                }
            }
        }
        scope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val openIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pending = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, KarthikShareConstants.CHANNEL_ID)
            .setContentTitle("Sharing your live location")
            .setContentText("Tap to open Karthik Share")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
