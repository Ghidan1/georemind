package com.ahmed.georemind.geo

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ahmed.georemind.data.GeoDatabase
import com.google.android.gms.location.Geofence

/** Re-notifies one hour after the user taps بعد ساعة (bypasses cooldown). */
class SnoozeWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val placeId = inputData.getLong(Notifier.EXTRA_PLACE_ID, -1L)
        if (placeId < 0) return Result.success()
        val transition = inputData.getInt(
            Notifier.EXTRA_TRANSITION, Geofence.GEOFENCE_TRANSITION_ENTER
        )
        val db = GeoDatabase.get(applicationContext)
        val place = db.placeDao().placeById(placeId) ?: return Result.success()
        if (!place.isActive) return Result.success()
        val items = db.itemDao().pendingItems(placeId)
        if (items.isEmpty()) return Result.success()
        Notifier.show(applicationContext, place, items, transition)
        db.placeDao().setLastNotified(placeId, System.currentTimeMillis())
        return Result.success()
    }
}
