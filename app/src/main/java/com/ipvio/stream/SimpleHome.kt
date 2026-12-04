package com.ipvio.stream

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * الخرافي TV: the start screen. Brand and version, the playlist in use with its subscription state read live from the
 * provider, four big tiles for the four kinds of content and one row of small buttons underneath. Nothing else - the
 * structure comes from the provider, the look is ours (gold on near-black).
 */
@Composable
fun SimpleHome(
    loading: Boolean,
    onLive: () -> Unit, onMovies: () -> Unit, onSeries: () -> Unit,
    onRadio: (Map<String, List<Item>>) -> Unit,
    onSettings: () -> Unit
) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { PlayerTrace.ev("homeShown") }
    val scope = rememberCoroutineScope()
    val portrait = LocalConfiguration.current.let { it.screenHeightDp >= it.screenWidthDp }
    val version = remember { AppUpdate.currentName(ctx) }
    val lists = PlaylistStore.lists
    val current = lists.getOrNull(PlaylistStore.active) ?: lists.firstOrNull()
    val plName = current?.name.orEmpty()
    val plUrl = current?.url.orEmpty()

    // Subscription state: one small request to the provider's player_api (nothing is stored)
    val acct = HomeAccount.state
    LaunchedEffect(plUrl) { if (plUrl.isNotEmpty()) HomeAccount.load(ctx, plUrl) }

    // Radio: only if the provider has a live category that says so
    var radioCats by remember { mutableStateOf<Map<String, List<Item>>?>(null) }
    LaunchedEffect(plUrl, PlaylistStore.channels.size) {
        radioCats = withContext(Dispatchers.Default) { RadioCats.of(PlaylistStore.channels) }
    }
    val radio = radioCats.orEmpty()

    fun settings(page: Int) { SettingsNav.openPage = page; onSettings() }

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(lerp(Bg, Accent2, 0.05f), Bg)))
            .padding(horizontal = if (portrait) 16.dp else 40.dp, vertical = if (portrait) 14.dp else 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // The header block and the tiles share the free height evenly, so the screen has no empty band
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // 1-3. Brand, playlist and subscription stay one tight block, so the free height spreads between blocks
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // 1. Brand line, version small beside it
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppIcon(AIcon.Sparkle, Accent2, size = 18.dp)
            Text("الخرافي TV", color = Accent2, fontSize = if (portrait) 24.sp else 32.sp, fontWeight = FontWeight.ExtraBold)
            if (version.isNotEmpty()) Text("v$version", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(if (portrait) 14.dp else 20.dp))

        // 2. Playlist in use
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AppIcon(AIcon.Lists, Muted, size = 15.dp)
            Text("قائمة التشغيل الحالية:", color = Muted, fontSize = 13.sp)
            Text(
                if (plName.isBlank()) "—" else plName + (if (lists.size > 1) " +${lists.size - 1}" else ""),
                color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 3. Subscription state and expiry, straight from the provider
        if (acct != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(Surf).border(1.dp, HairGold, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(if (acct.active) Accent2 else DS.Danger))
                Text(if (acct.active) "نشط" else "غير نشط", color = if (acct.active) Accent2 else DS.Danger, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("·", color = Muted, fontSize = 13.sp)
                Text(
                    if (acct.unlimited) "بدون تاريخ انتهاء" else "ينتهي في " + HomeAccount.stamp(acct.expires),
                    color = Color.White, fontSize = 13.sp
                )
            }
        }
        }

        // 4. Four big tiles: live, movies, series, radio. The tile height comes from the screen, so the row fills its
        // share of a tall phone instead of leaving a band of empty space under it.
        val cfg = LocalConfiguration.current
        val tileCols = if (radio.isNotEmpty()) 4 else 3
        val gapDp = if (portrait) 8f else 14f
        val tileW = (cfg.screenWidthDp - (if (portrait) 32f else 80f) - gapDp * (tileCols - 1)) / tileCols
        val tileH = cfg.screenHeightDp * if (portrait) 0.30f else 0.40f
        val tileAspect = (tileW / tileH).coerceIn(0.45f, 1.6f)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gapDp.dp)) {
            HomeTile(AIcon.Live, "البث المباشر", Modifier.weight(1f), tileAspect) { onLive() }
            HomeTile(AIcon.Play, "الأفلام", Modifier.weight(1f), tileAspect) { onMovies() }
            HomeTile(AIcon.Lists, "المسلسلات", Modifier.weight(1f), tileAspect) { onSeries() }
            if (radio.isNotEmpty()) HomeTile(AIcon.Music, "الراديو", Modifier.weight(1f), tileAspect) { onRadio(radio) }
        }
        if (loading) {
            Spacer(Modifier.height(10.dp))
            Text("جارٍ التحميل …", color = Accent2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        }

        // 5. One row of small buttons: refresh, playlist, language, settings, info, exit
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surf).padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
        ) {
            HomeButton(AIcon.Refresh, "تحديث") {
                PlaylistStore.savedUrl(ctx)?.let { u -> scope.launch { PlaylistStore.load(ctx, u, false) } }
            }
            HomeButton(AIcon.Lists, "قائمة التشغيل") { settings(9) }
            HomeButton(AIcon.Globe, "اللغة") { settings(1) }
            HomeButton(AIcon.Gear, "الإعدادات") { onSettings() }
            HomeButton(AIcon.Info, "حول") { settings(19) }
            HomeButton(AIcon.Close, "خروج") { (ctx as? Activity)?.finish() }
        }
        Spacer(Modifier.height(10.dp))
        // 6. Our own footer: a player only, no channels of its own
        Text(
            "الخرافي TV مشغل وسائط فقط، ولا يتضمن أي قنوات أو محتوى.",
            color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center
        )
    }
}

/** Gold hairline used for tile and pill frames. */
private val HairGold = Color(0x40E8C86A)

@Composable
private fun HomeTile(icon: AIcon, label: String, modifier: Modifier = Modifier, aspect: Float = 1f, onClick: () -> Unit) {
    Column(
        modifier.aspectRatio(aspect).clip(RoundedCornerShape(18.dp)).background(Surf)
            .border(1.dp, HairGold, RoundedCornerShape(18.dp)).clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        AppIcon(icon, Accent2, size = 40.dp)
        Spacer(Modifier.height(12.dp))
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HomeButton(icon: AIcon, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(10.dp)).clickable { onClick() }.padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(icon, Accent2, size = 18.dp)
        Spacer(Modifier.height(4.dp))
        Text(label, color = Muted, fontSize = 10.sp, maxLines = 1)
    }
}

/**
 * The provider's radio category, if it has one. Xtream has no radio endpoint, so the only honest source is a live
 * category whose name says radio; without one the tile stays hidden.
 */
object RadioCats {
    private val RX = Regex("radio|راديو|راديوات|راديو fm", RegexOption.IGNORE_CASE)
    fun of(all: List<Item>): Map<String, List<Item>> {
        val out = LinkedHashMap<String, MutableList<Item>>()
        for (i in all) {
            if (i.kind != Kind.LIVE) continue
            if (!RX.containsMatchIn(i.group)) continue
            out.getOrPut(i.group) { ArrayList() }.add(i)
        }
        return out
    }
}
