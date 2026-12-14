package com.ahmed.georemind

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * In-app language: "ar" or "en", persisted in SharedPreferences.
 * Existing installs (upgraded from the Arabic-only versions) stay Arabic;
 * fresh installs follow the device language.
 */
object LocaleManager {

    private const val PREFS = "georemind_prefs"
    private const val KEY_LANGUAGE = "language"

    fun currentLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getString(KEY_LANGUAGE, null)?.let { return it }
        val resolved = if (isUpgrade(context)) {
            "ar"
        } else if (Locale.getDefault().language == "ar") {
            "ar"
        } else {
            "en"
        }
        prefs.edit().putString(KEY_LANGUAGE, resolved).apply()
        return resolved
    }

    fun setLanguage(context: Context, language: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANGUAGE, language).apply()
    }

    /** True when this install predates the current version (an upgrade, not fresh). */
    private fun isUpgrade(context: Context): Boolean = try {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        info.firstInstallTime != info.lastUpdateTime
    } catch (_: Exception) {
        false
    }

    /** Wrap a context so resources resolve in the chosen language. */
    fun wrap(context: Context): Context {
        val locale = Locale(currentLanguage(context))
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }
}
