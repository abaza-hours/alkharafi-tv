package com.ipvio.stream

/**
 * Timestamps for the speed measurements (logcat tag ALKTIME). Every event logs the absolute
 * elapsedRealtime, so a difference can be computed from the log without shared state.
 */
object PlayerTrace {
    @Volatile var t0: Long = android.os.SystemClock.elapsedRealtime()

    fun mark() { t0 = android.os.SystemClock.elapsedRealtime() }

    fun ev(name: String) {
        android.util.Log.i("ALKTIME", "ev=" + name + " t=" + android.os.SystemClock.elapsedRealtime())
    }
}
