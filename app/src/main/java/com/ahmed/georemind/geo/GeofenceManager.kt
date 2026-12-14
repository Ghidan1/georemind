package com.ahmed.georemind.geo

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.ahmed.georemind.data.GeoDatabase
import com.ahmed.georemind.data.Place
import com.ahmed.georemind.data.TriggerType
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object GeofenceManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun hasFineLocation(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun hasBackgroundLocation(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    fun hasCoarseOnly(context: Context): Boolean =
        !hasFineLocation(context) &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, GeofenceReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(context, 7001, intent, flags)
    }

    private fun transitionTypes(place: Place): Int = when (place.trigger) {
        TriggerType.ENTER -> Geofence.GEOFENCE_TRANSITION_ENTER
        TriggerType.EXIT -> Geofence.GEOFENCE_TRANSITION_EXIT
        TriggerType.BOTH ->
            Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT
    }

    /** Register (or re-register) one place. No-op without fine location. */
    @SuppressLint("MissingPermission")
    fun register(context: Context, place: Place) {
        if (!hasFineLocation(context)) return
        val geofence = Geofence.Builder()
            .setRequestId(place.id.toString())
            .setCircularRegion(place.latitude, place.longitude, place.radiusMeters)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            // Also listen for EXIT on ENTER places so the passing-by filter can
            // cancel a drive-past notification. The receiver ignores unwanted exits.
            .setTransitionTypes(
                transitionTypes(place) or Geofence.GEOFENCE_TRANSITION_EXIT
            )
            .setNotificationResponsiveness(30_000)
            .build()
        val initial = when (place.trigger) {
            TriggerType.EXIT -> 0
            else -> GeofencingRequest.INITIAL_TRIGGER_ENTER
        }
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(initial)
            .addGeofence(geofence)
            .build()
        LocationServices.getGeofencingClient(context)
            .addGeofences(request, pendingIntent(context))
    }

    fun unregister(context: Context, placeId: Long) {
        LocationServices.getGeofencingClient(context)
            .removeGeofences(listOf(placeId.toString()))
    }

    /** Re-register every active place. Called on app start and after boot. */
    fun registerAll(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                GeoDatabase.get(appContext).placeDao().activePlaces()
                    .forEach { register(appContext, it) }
            }
        }
    }
}
