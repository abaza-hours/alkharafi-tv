package com.ipvio.stream

/** Start time of the last channel open, for the tap-to-first-frame measurement in logcat (tag ALKTIME). */
object PlayerTrace {
    @Volatile var t0: Long = android.os.SystemClock.elapsedRealtime()
    fun mark() { t0 = android.os.SystemClock.elapsedRealtime() }
}
