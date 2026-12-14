package com.ahmed.georemind

import android.app.Application
import com.ahmed.georemind.geo.GeofenceManager
import com.ahmed.georemind.geo.Notifier
import org.osmdroid.config.Configuration

class GeoRemindApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Configuration.getInstance().userAgentValue = packageName
        Notifier.ensureChannel(this)
        GeofenceManager.registerAll(this)
    }
}
