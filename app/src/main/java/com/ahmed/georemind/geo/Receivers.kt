package com.ahmed.georemind.geo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.ahmed.georemind.data.GeoDatabase
import com.ahmed.georemind.data.TriggerType
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** Receives geofence transitions from Play Services. */
class GeofenceReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        val transition = event.geofenceTransition
        if (transition != Geofence.GEOFENCE_TRANSITION_ENTER &&
            transition != Geofence.GEOFENCE_TRANSITION_EXIT
        ) return
        val ids = event.triggeringGeofences
            ?.mapNotNull { it.requestId.toLongOrNull() }
            .orEmpty()
        if (ids.isEmpty()) return

        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = GeoDatabase.get(appContext)
                val now = System.currentTimeMillis()
                for (id in ids) {
                    val place = db.placeDao().placeById(id) ?: continue
                    if (!place.isActive) continue

                    if (transition == Geofence.GEOFENCE_TRANSITION_EXIT &&
                        NotifyLogic.shouldCancelEnterOnExit(
                            place.triggerType, place.lastEnterNotifiedAt, now
                        )
                    ) {
                        // Drove/walked past within a minute — withdraw the alert.
                        Notifier.cancel(appContext, place.id)
                        continue
                    }

                    val wanted = when (place.trigger) {
                        TriggerType.ENTER -> transition == Geofence.GEOFENCE_TRANSITION_ENTER
                        TriggerType.EXIT -> transition == Geofence.GEOFENCE_TRANSITION_EXIT
                        TriggerType.BOTH -> true
                    }
                    if (!wanted) continue
                    if (!NotifyLogic.shouldNotify(place.lastNotifiedAt, now, isSnooze = false)) {
                        continue
                    }

                    val items = db.itemDao().pendingItems(place.id)
                    Notifier.show(appContext, place, items, transition)
                    if (transition == Geofence.GEOFENCE_TRANSITION_ENTER) {
                        db.placeDao().setLastEnterNotified(place.id, now)
                    } else {
                        db.placeDao().setLastNotified(place.id, now)
                    }
                    if (!place.recurring) {
                        // One-shot: pause after firing (snooze still re-notifies).
                        db.placeDao().setActive(place.id, false)
                        GeofenceManager.unregister(appContext, place.id)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Handles the تم / بعد ساعة / المرة الجاية notification actions. */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val placeId = intent.getLongExtra(Notifier.EXTRA_PLACE_ID, -1L)
        if (placeId < 0) return
        val transition = intent.getIntExtra(
            Notifier.EXTRA_TRANSITION, Geofence.GEOFENCE_TRANSITION_ENTER
        )
        val appContext = context.applicationContext
        Notifier.cancel(appContext, placeId)

        when (intent.action) {
            Notifier.ACTION_DONE -> {
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        GeoDatabase.get(appContext).itemDao().markAllDone(placeId)
                    } finally {
                        pending.finish()
                    }
                }
            }
            Notifier.ACTION_SNOOZE -> {
                val request = OneTimeWorkRequestBuilder<SnoozeWorker>()
                    .setInitialDelay(NotifyLogic.SNOOZE_MS, TimeUnit.MILLISECONDS)
                    .setInputData(
                        workDataOf(
                            Notifier.EXTRA_PLACE_ID to placeId,
                            Notifier.EXTRA_TRANSITION to transition
                        )
                    )
                    .addTag("snooze-$placeId")
                    .build()
                WorkManager.getInstance(appContext).enqueue(request)
            }
            Notifier.ACTION_NEXT_TIME -> Unit // dismiss only; cooldown already recorded
        }
    }
}

/** Re-registers all active geofences after reboot / app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            GeofenceManager.registerAll(context)
        }
    }
}
