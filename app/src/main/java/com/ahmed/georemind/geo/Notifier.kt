package com.ahmed.georemind.geo

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ahmed.georemind.LocaleManager
import com.ahmed.georemind.MainActivity
import com.ahmed.georemind.R
import com.ahmed.georemind.data.Place
import com.ahmed.georemind.data.ReminderItem

object Notifier {

    const val CHANNEL_ID = "georemind_places"
    const val ACTION_DONE = "com.ahmed.georemind.ACTION_DONE"
    const val ACTION_SNOOZE = "com.ahmed.georemind.ACTION_SNOOZE"
    const val ACTION_NEXT_TIME = "com.ahmed.georemind.ACTION_NEXT_TIME"
    const val EXTRA_PLACE_ID = "place_id"
    const val EXTRA_TRANSITION = "transition"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val localized = LocaleManager.wrap(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = localized.getString(R.string.channel_desc) }
        // createNotificationChannel also updates name/description of an existing channel.
        manager.createNotificationChannel(channel)
    }

    private fun actionIntent(
        context: Context,
        action: String,
        placeId: Long,
        transition: Int,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_PLACE_ID, placeId)
            putExtra(EXTRA_TRANSITION, transition)
        }
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Rich notification listing the pending items, with تم / بعد ساعة / المرة الجاية.
     * [transition] is Geofence.GEOFENCE_TRANSITION_ENTER (1) or EXIT (2).
     */
    fun show(context: Context, place: Place, pending: List<ReminderItem>, transition: Int) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        val localized = LocaleManager.wrap(context)
        val arrived = transition != 2
        val title = localized.getString(
            if (arrived) R.string.notif_arrived else R.string.notif_left, place.name
        )
        val separator = if (LocaleManager.currentLanguage(context) == "ar") "، " else ", "
        val itemsText = pending.joinToString(separator) { it.text }
        val body = if (pending.isEmpty()) {
            localized.getString(R.string.notif_body_empty)
        } else {
            localized.getString(R.string.notif_body_items, itemsText)
        }

        val openIntent = PendingIntent.getActivity(
            context, NotifyLogic.notificationId(place.id),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_PLACE_ID, place.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val base = NotifyLogic.notificationId(place.id) * 10
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .addAction(0, localized.getString(R.string.action_done), actionIntent(context, ACTION_DONE, place.id, transition, base + 1))
            .addAction(0, localized.getString(R.string.action_snooze), actionIntent(context, ACTION_SNOOZE, place.id, transition, base + 2))
            .addAction(0, localized.getString(R.string.action_next), actionIntent(context, ACTION_NEXT_TIME, place.id, transition, base + 3))
            .build()

        NotificationManagerCompat.from(context)
            .notify(NotifyLogic.notificationId(place.id), notification)
    }

    fun cancel(context: Context, placeId: Long) {
        NotificationManagerCompat.from(context).cancel(NotifyLogic.notificationId(placeId))
    }
}
