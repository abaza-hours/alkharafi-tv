package com.ipvio.stream

import android.app.Activity
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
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
 * The start screen, built on his reference: brand and version centred, the playlist in use, a status pill with the
 * expiry, four large tiles with white outline icons, then one row of pill buttons and the device line under them.
 * Ground is navy slate, cards are slate with a thin light border, gold only marks the accent.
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
    val cfg = LocalConfiguration.current
    val portrait = cfg.screenHeightDp >= cfg.screenWidthDp
    val version = remember { AppUpdate.currentName(ctx) }
    val lists = PlaylistStore.lists
    val current = lists.getOrNull(PlaylistStore.active) ?: lists.firstOrNull()
    val plName = current?.name.orEmpty()
    val plUrl = current?.url.orEmpty()

    val acct = HomeAccount.state
    LaunchedEffect(plUrl) { if (plUrl.isNotEmpty()) HomeAccount.load(ctx, plUrl) }

    var radioCats by remember { mutableStateOf<Map<String, List<Item>>?>(null) }
    LaunchedEffect(plUrl, PlaylistStore.channels.size) {
        radioCats = withContext(Dispatchers.Default) { RadioCats.of(PlaylistStore.channels) }
    }
    val radio = radioCats.orEmpty()
    fun openRadio() {
        if (radio.isEmpty()) Toast.makeText(ctx, "لا توجد قنوات راديو عند هذا المزوّد", Toast.LENGTH_SHORT).show()
        else onRadio(radio)
    }
    fun settings(page: Int) { SettingsNav.openPage = page; onSettings() }

    val tileW = (cfg.screenWidthDp - (if (portrait) 32f else 80f) - 36f) / 4f
    val tileH = cfg.screenHeightDp * if (portrait) 0.20f else 0.34f
    val tileAspect = (tileW / tileH).coerceIn(0.45f, 1.8f)

    Column(
        Modifier.fillMaxSize().background(Bg)
            .padding(horizontal = if (portrait) 14.dp else 36.dp, vertical = if (portrait) 14.dp else 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header block sits at the top, the tiles take all the room that is left, the pills stay at the bottom:
        // the empty space is shared out instead of sitting in two lumps (his note on the first render)
        if (portrait) {
            Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BrandBlock(version, portrait)
                PlaylistLine(plName, lists.size)
                ExpiryPill(acct)
                Spacer(Modifier.height(2.dp))
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeTile(AIcon.TileLive, "البث المباشر", Modifier.weight(1f).fillMaxHeight()) { onLive() }
                    HomeTile(AIcon.TileMovies, "الأفلام", Modifier.weight(1f).fillMaxHeight()) { onMovies() }
                }
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeTile(AIcon.TileSeries, "المسلسلات", Modifier.weight(1f).fillMaxHeight()) { onSeries() }
                    HomeTile(AIcon.TileRadio, "الراديو", Modifier.weight(1f).fillMaxHeight()) { openRadio() }
                }
                if (loading) Text("جارٍ التحميل …", color = Accent1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally) {
                BrandBlock(version, portrait)
                PlaylistLine(plName, lists.size)
                ExpiryPill(acct)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeTile(AIcon.TileLive, "البث المباشر", Modifier.weight(1f).height(190.dp)) { onLive() }
                    HomeTile(AIcon.TileMovies, "الأفلام", Modifier.weight(1f).height(190.dp)) { onMovies() }
                    HomeTile(AIcon.TileSeries, "المسلسلات", Modifier.weight(1f).height(190.dp)) { onSeries() }
                    HomeTile(AIcon.TileRadio, "الراديو", Modifier.weight(1f).height(190.dp)) { openRadio() }
                }
                if (loading) Text("جارٍ التحميل …", color = Accent1, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Phone: two rows of pills so no label is cut; TV and tablet: the single row of the reference
        val refresh = { PlaylistStore.savedUrl(ctx)?.let { u -> scope.launch { PlaylistStore.load(ctx, u, false) } }; Unit }
        if (portrait) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("تحديث", Modifier.weight(1f)) { refresh() }
                Pill("تغيير قائمة التشغيل", Modifier.weight(2f)) { settings(9) }
                Pill("اللغة (AR)", Modifier.weight(1.2f)) { settings(1) }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("إعادة عرض TV", Modifier.weight(2f)) { (ctx as? Activity)?.recreate() }
                Pill("إعدادات", Modifier.weight(1.2f)) { onSettings() }
                Pill("معلومات", Modifier.weight(1.2f)) { settings(19) }
                Pill("خروج", Modifier.weight(1f)) { (ctx as? Activity)?.finish() }
            }
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill("تحديث", Modifier.weight(1f)) { refresh() }
            Pill("تغيير قائمة التشغيل", Modifier.weight(1.6f)) { settings(9) }
            Pill("اللغة (AR)", Modifier.weight(1.1f)) { settings(1) }
            Pill("إعادة عرض TV", Modifier.weight(1.3f)) { (ctx as? Activity)?.recreate() }
            Pill("إعدادات", Modifier.weight(1f)) { onSettings() }
            Pill("معلومات", Modifier.weight(1f)) { settings(19) }
            Pill("خروج", Modifier.weight(0.8f)) { (ctx as? Activity)?.finish() }
        }
        Spacer(Modifier.height(8.dp))
        Text(deviceLine(ctx), color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp))
        Text(
            "الخرافي TV مشغل وسائط فقط، ولا يتضمن أي قنوات أو محتوى.",
            color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center
        )
    }
}

/** Stable per-install device line, so the start screen can show which device this is (like the reference does). */
private fun deviceLine(ctx: android.content.Context): String {
    val raw = runCatching { Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) }.getOrNull().orEmpty()
    val h = raw.ifBlank { "alkharafitv" }.hashCode().toUInt().toString(16).uppercase().padStart(8, '0')
    return "رقم الجهاز: " + h.chunked(2).joinToString(":")
}

@Composable
private fun HomeTile(icon: AIcon, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Surf)
            .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(12.dp)).clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        AppIcon(icon, Color.White, size = 46.dp)
        Spacer(Modifier.height(12.dp))
        Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Pill(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(38.dp).clip(RoundedCornerShape(8.dp)).background(Surf2)
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(8.dp)).clickable { onClick() }.padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PillIcon(icon: AIcon, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(Surf2)
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(8.dp)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { AppIcon(icon, Color.White, size = 18.dp) }
}

/**
 * The provider's radio category, if it has one. Xtream has no radio endpoint, so the only honest source is a live
 * category whose name says radio.
 */
object RadioCats {
    private val RX = Regex("radio|راديو", RegexOption.IGNORE_CASE)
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

@Composable
private fun BrandBlock(version: String, portrait: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (version.isNotEmpty()) Text("الإصدار $version", color = Accent1, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppIcon(AIcon.Sparkle, Accent1, size = 22.dp)
            Text("الخرافي TV", color = Color.White, fontSize = if (portrait) 27.sp else 34.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun PlaylistLine(name: String, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        AppIcon(AIcon.Lists, Muted, size = 16.dp)
        Text("قائمة التشغيل الحالية:", color = Muted, fontSize = 13.sp)
        Text(
            if (name.isBlank()) "—" else name + (if (count > 1) " +${count - 1}" else ""),
            color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExpiryPill(acct: AcctState?) {
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(Surf2)
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        AppIcon(AIcon.Pulse, if (acct?.active != false) Accent1 else DS.Danger, size = 15.dp)
        Text(
            when {
                acct == null -> "جارٍ فحص الاشتراك …"
                !acct.active -> "الاشتراك غير نشط"
                acct.unlimited -> "نشط · بدون تاريخ انتهاء"
                else -> "ينتهي في " + HomeAccount.stamp(acct.expires)
            },
            color = if (acct?.active == false) DS.Danger else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
        )
    }
}
