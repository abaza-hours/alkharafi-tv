package com.ipvio.stream

/**
 * الخرافي TV: the built-in hosts are hidden. A user who picks "Host 3" must never see that address again - not in the
 * playlist row, not in an error, not on a details page. Any text that could carry one is passed through here first.
 */
object Redact {
    fun addresses(text: String): String {
        var out = text
        for ((nr, url) in HostList.available()) {
            val label = "Host $nr"
            out = out.replace(url, label, ignoreCase = true)
            val bare = url.substringAfter("://", "").trimEnd('/')
            if (bare.length > 3) out = out.replace(bare, label, ignoreCase = true)
        }
        return out
    }
}
