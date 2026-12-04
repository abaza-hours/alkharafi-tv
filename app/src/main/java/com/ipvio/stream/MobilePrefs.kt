package com.ipvio.stream

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Phone and tablet (round 20). The UI is built for the TV (landscape). On the phone it is therefore
 * landscape by default (rotates with the device between both landscape positions); can be switched off under Settings > General.
 */
object MobilePrefs {
    private const val PREFS = "ipvio_mobile"
    var landscape by mutableStateOf(true)
        private set

    /**
     * الخرافي TV: Mobile or TV layout. Both use the same provider categories and the same login screen; only the
     * layout differs. The default comes from the device (a phone or small screen starts in Mobile, a leanback/TV
     * device in TV) and the user can switch at any time under Settings > Bedienung.
     */
    var tvMode by mutableStateOf(false)
        private set

    /** The device itself is a TV (leanback, no touch). Used only for the default of [tvMode]. */
    fun deviceIsTv(c: Context): Boolean {
        val pm = c.packageManager
        val tv = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) || pm.hasSystemFeature("android.software.leanback_only") ||
            pm.hasSystemFeature("amazon.hardware.fire_tv")
        return tv || !pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
    }

    /** Phone/tablet layout instead of the TV layout - follows the Mobile/TV setting, not the device. */
    fun isMobile(c: Context): Boolean = !tvMode

    fun apply(a: Activity) {
        val sp = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // الخرافي TV: phones start in portrait (the app follows the device orientation); landscape stays a setting
        landscape = sp.getBoolean("landscape", false)
        tvMode = sp.getBoolean("tv_mode", deviceIsTv(a))
        if (deviceIsTv(a)) {
            a.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            return
        }
        // Mobile: portrait allowed (follows the device). TV layout on a phone: landscape.
        a.requestedOrientation = if (tvMode || landscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    fun set(a: Activity, v: Boolean) {
        landscape = v
        a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("landscape", v).apply()
        apply(a)
    }

    /** Mobile or TV layout; takes effect at once (orientation and layout follow the setting). */
    fun setTv(a: Activity, v: Boolean) {
        tvMode = v
        a.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("tv_mode", v).apply()
        apply(a)
        Profiles.restart(a)
    }
}
