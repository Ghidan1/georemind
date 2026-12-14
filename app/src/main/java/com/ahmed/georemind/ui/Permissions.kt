package com.ahmed.georemind.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.ahmed.georemind.geo.GeofenceManager

data class PermissionState(
    val fineLocation: Boolean,
    val backgroundLocation: Boolean,
    val notifications: Boolean,
    val batteryExempt: Boolean,
    val approximateOnly: Boolean
) {
    val allGood: Boolean
        get() = fineLocation && backgroundLocation && notifications && batteryExempt

    val coreGood: Boolean
        get() = fineLocation && backgroundLocation && notifications
}

fun readPermissionState(context: Context): PermissionState {
    val notifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    val power = context.getSystemService(PowerManager::class.java)
    val batteryExempt = power?.isIgnoringBatteryOptimizations(context.packageName) == true
    return PermissionState(
        fineLocation = GeofenceManager.hasFineLocation(context),
        backgroundLocation = GeofenceManager.hasBackgroundLocation(context),
        notifications = notifications,
        batteryExempt = batteryExempt,
        approximateOnly = GeofenceManager.hasCoarseOnly(context)
    )
}

/** Deep-link to this app's system settings (for background location on Android 11+). */
fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

/** Ask the system to exempt the app from battery optimization (ColorOS included). */
fun requestBatteryExemption(context: Context) {
    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
        .onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
}
