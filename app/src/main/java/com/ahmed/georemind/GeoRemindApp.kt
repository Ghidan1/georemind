package com.ahmed.georemind

import android.app.Application
import android.content.Context
import com.ahmed.georemind.geo.GeofenceManager
import com.ahmed.georemind.geo.Notifier
import org.osmdroid.config.Configuration

class GeoRemindApp : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleManager.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        Configuration.getInstance().userAgentValue = packageName
        Notifier.ensureChannel(this)
        GeofenceManager.registerAll(this)
    }
}
