package com.ipvio.stream

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration

/**
 * Mobile or TV layout. The user picks it on the login screen and can change it later in settings; AUTO is the
 * default and follows the device, so most people never have to touch it.
 */
object UiMode {
    const val AUTO = 0
    const val MOBILE = 1
    const val TV = 2

    private const val FILE = "ipvio_general"
    private const val KEY = "ui_mode"

    fun saved(c: Context): Int = c.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(KEY, AUTO)

    fun set(c: Context, mode: Int) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(KEY, mode).apply()
    }

    /** The mode in force: the saved choice, or what the device looks like when the choice is auto. */
    fun effective(c: Context): Int = when (val s = saved(c)) {
        MOBILE, TV -> s
        else -> if (detectTv(c)) TV else MOBILE
    }

    /** A television, or a large screen with no touch input: laid out for 16:9 and a remote. */
    fun detectTv(c: Context): Boolean {
        val um = c.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        if (um != null && um.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) return true
        if (!c.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)) return true
        val cfg = c.resources.configuration
        return cfg.smallestScreenWidthDp >= 600 && cfg.screenWidthDp > cfg.screenHeightDp
    }

    fun label(mode: Int): String = when (mode) {
        MOBILE -> "موبايل"
        TV -> "تلفاز"
        else -> "تلقائي"
    }
}
