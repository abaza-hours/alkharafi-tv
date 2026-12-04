package com.ipvio.stream

/**
 * الخرافي TV: the hosts built into the app, selectable on the login screen as "Host 1" ... "Host 5".
 *
 * This is the one place to change them: one URL per line, in order (line 1 = Host 1). http only - the app allows
 * cleartext traffic (android:usesCleartextTraffic="true" in AndroidManifest.xml), so these hosts connect on
 * Android 9 and later as well. Username and password are always typed by the user.
 *
 * A blank line is skipped: the login screen only offers the hosts that are filled in. When every line is blank the
 * login screen shows the plain host field, exactly as before.
 */
object HostList {
    /** Host 1 to Host 5. Example: "http://example.com:8080" */
    val HOSTS: List<String> = listOf(
        "http://djive.qwerlo.com:80",     // Host 1
        "http://nasa.fwceg.com:80",       // Host 2
        "http://fdldj.nexovix.org:80",    // Host 3
        "http://m0loo.xelvia.org:80",     // Host 4
        "http://8qoj6.streamzaty.com:80", // Host 5
    )

    /** "Host 3" for a built-in address, null for anything the user typed himself. */
    fun label(url: String): String? {
        val u = url.trim().trimEnd('/')
        val i = HOSTS.indexOfFirst { it.isNotBlank() && it.trim().trimEnd('/').equals(u, ignoreCase = true) }
        return if (i >= 0) "Host " + (i + 1) else null
    }

    /** The filled slots as (number, url), 1-based. */
    fun available(): List<Pair<Int, String>> =
        HOSTS.mapIndexedNotNull { i, url -> if (url.isBlank()) null else (i + 1) to url.trim() }
}
