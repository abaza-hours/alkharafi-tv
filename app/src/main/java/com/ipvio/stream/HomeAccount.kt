package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What the provider says about the account: active or not, and when it ends (0 = no end date). */
data class AcctState(val active: Boolean, val expires: Long) {
    val unlimited: Boolean get() = expires <= 0L
}

/**
 * الخرافي TV: the subscription state of the current playlist, read live from the provider's player_api (user_info) with
 * the host, username and password that are already in the playlist address. Nothing is stored: a wrong or stale status
 * would be worse than none, and the start screen only needs it while it is visible.
 */
object HomeAccount {
    /** ASCII only: an Arabic header value makes OkHttp throw (see AppUpdate). */
    private const val UA = "AlKharafiTV/1.1 (Android)"

    var state by mutableStateOf<AcctState?>(null)
        private set

    private var loadedFor = ""

    /** Reads status and exp_date once per playlist; M3U and Stalker playlists have no account endpoint (state stays null). */
    suspend fun load(ctx: Context, url: String) = withContext(Dispatchers.IO) {
        if (url == loadedFor) return@withContext
        loadedFor = url
        state = null
        val acct = XtreamLogic.fromUrl(url) ?: return@withContext
        val body = runCatching {
            val req = Request.Builder().url(XtreamLogic.api(acct)).header("User-Agent", UA).build()
            Net.base.newCall(req).execute().use { r -> if (r.isSuccessful) r.peekBody(256 * 1024L).string() else null }
        }.getOrNull() ?: return@withContext
        val info = runCatching { JSONObject(body).optJSONObject("user_info") }.getOrNull() ?: return@withContext
        val exp = info.optString("exp_date").toLongOrNull() ?: 0L
        val status = info.optString("status")
        state = AcctState(active = status.equals("Active", true), expires = exp)
    }

    /** "17/12/2026 19:33" for the status row. */
    fun stamp(epochSeconds: Long): String =
        runCatching { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date(epochSeconds * 1000L)) }.getOrDefault("")
}
