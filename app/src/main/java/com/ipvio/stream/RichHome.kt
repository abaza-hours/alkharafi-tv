package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Version B: the rich shell. Side navigation, a home built from rows (continue watching, favourites, newest,
 * then the live categories with their counts), a search box that looks across live, movies and series at once,
 * and now/next on the channel cards. It opens on the same three-way choice as version A.
 */
@Composable
fun RichHome(
    all: List<Item>,
    onLive: () -> Unit, onMovies: () -> Unit, onSeries: () -> Unit,
    onSettings: () -> Unit, onOpen: (Item) -> Unit
) {
    val ctx = LocalContext.current
    Library.init(ctx)
    History.init(ctx)
    val cfg = LocalConfiguration.current
    val wide = cfg.screenWidthDp >= 600
    val byId = remember(all) { all.associateBy { it.id } }
    val cont = remember(History.ids.size, all) { History.ids.mapNotNull { byId[it] }.take(14) }
    val favs = remember(Library.favs.size, all) { Library.favs.mapNotNull { byId[it] }.take(14) }
    val live = remember(all) { all.filter { it.kind == Kind.LIVE } }
    val newest = remember(all) { live.takeLast(14).reversed() }
    val cats = remember(all) {
        live.groupBy { it.group }.entries.sortedByDescending { it.value.size }.take(10)
    }
    var q by remember { mutableStateOf("") }
    val hits = remember(q, all) {
        val s = q.trim()
        if (s.length < 2) emptyList() else all.filter { it.title.contains(s, true) || it.group.contains(s, true) }.take(60)
    }

    Row(Modifier.fillMaxSize().background(Bg)) {
        SideRail(wide, onLive = onLive, onMovies = onMovies, onSeries = onSeries, onSettings = onSettings, onHome = { q = "" })
        Column(
            Modifier.weight(1f).fillMaxHeight()
                .background(Brush.verticalGradient(listOf(lerp(Bg, Accent2, 0.05f), Bg)))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (wide) 28.dp else 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("الخرافي TV", color = Accent2, fontSize = if (wide) 26.sp else 21.sp, fontWeight = FontWeight.ExtraBold)
                    val pl = PlaylistStore.lists.getOrNull(PlaylistStore.active)?.name.orEmpty()
                    Text(
                        (if (pl.isBlank()) "" else pl + " · ") + all.size + " عنصر",
                        color = Muted, fontSize = 12.sp
                    )
                }
                SearchBox(q, { q = it }, Modifier.width(if (wide) 320.dp else 170.dp))
            }

            if (hits.isNotEmpty()) {
                Section("نتائج البحث", hits.take(30)) { onOpen(it) }
            } else if (q.trim().length >= 2) {
                Text("لا نتائج", color = Muted, fontSize = 14.sp)
            } else {
                // The same three-way choice version A opens with, as the top row of the rich home
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChoiceCard(AIcon.Live, "مباشر", live.size, Modifier.weight(1f), onLive)
                    ChoiceCard(AIcon.Play, "أفلام", all.count { it.kind == Kind.MOVIE }, Modifier.weight(1f), onMovies)
                    ChoiceCard(AIcon.Lists, "مسلسلات", all.count { it.kind == Kind.SERIES }, Modifier.weight(1f), onSeries)
                }
                if (cont.isNotEmpty()) Section("متابعة المشاهدة", cont) { onOpen(it) }
                if (favs.isNotEmpty()) Section("المفضلة", favs) { onOpen(it) }
                Section("أحدث القنوات", newest) { onOpen(it) }
                for ((name, items) in cats) Section(name, items.take(14)) { onOpen(it) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SideRail(wide: Boolean, onHome: () -> Unit, onLive: () -> Unit, onMovies: () -> Unit, onSeries: () -> Unit, onSettings: () -> Unit) {
    Column(
        Modifier.width(if (wide) 96.dp else 66.dp).fillMaxHeight().background(Surf).padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        AppIcon(AIcon.Sparkle, Accent2, size = 22.dp)
        RailItem(AIcon.Grid, "الرئيسية", onHome)
        RailItem(AIcon.Live, "مباشر", onLive)
        RailItem(AIcon.Play, "أفلام", onMovies)
        RailItem(AIcon.Lists, "مسلسلات", onSeries)
        RailItem(AIcon.Gear, "إعدادات", onSettings)
    }
}

@Composable
private fun RailItem(icon: AIcon, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() }.padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AppIcon(icon, Accent2, size = 20.dp)
        Text(label, color = Muted, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun SearchBox(q: String, onQ: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Surf).border(1.dp, Color(0x33E8C86A), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppIcon(AIcon.Edit, Muted, size = 15.dp)
        Box(Modifier.weight(1f)) {
            if (q.isEmpty()) Text("ابحث في الكل", color = Muted, fontSize = 13.sp)
            BasicTextField(
                value = q, onValueChange = onQ, singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                cursorBrush = SolidColor(Accent2),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ChoiceCard(icon: AIcon, label: String, count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(if (LocalConfiguration.current.screenWidthDp >= 600) 96.dp else 74.dp)
            .clip(RoundedCornerShape(16.dp)).background(Surf).border(1.dp, Color(0x33E8C86A), RoundedCornerShape(16.dp))
            .clickable { onClick() }.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AppIcon(icon, Accent2, size = 24.dp)
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            if (count > 0) Text("$count", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun Section(title: String, items: List<Item>, onOpen: (Item) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(8.dp))
            Text("${items.size}", color = Accent2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items) { it -> RichCard(it) { onOpen(it) } }
        }
    }
}

@Composable
private fun RichCard(item: Item, onClick: () -> Unit) {
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val w = if (wide) 150.dp else 118.dp
    Column(Modifier.width(w).clip(RoundedCornerShape(14.dp)).clickable { onClick() }) {
        Box(
            Modifier.fillMaxWidth().height(w * 1.32f).clip(RoundedCornerShape(14.dp)).background(Surf),
            contentAlignment = Alignment.Center
        ) {
            if (!item.logo.isNullOrBlank()) {
                AsyncImage(item.logo, null, Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit)
            } else {
                Text(item.title.trim().take(1), color = Accent2, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            }
            if (item.kind == Kind.LIVE) {
                val now = remember(item.id) { EpgFull.peek(item)?.firstOrNull { it.end > System.currentTimeMillis() / 1000 } }
                if (now != null) {
                    Box(Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(Color(0xCC000000)).padding(6.dp)) {
                        Text(now.title, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        Text(item.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp, start = 2.dp))
        if (item.group.isNotBlank()) Text(item.group, color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 2.dp))
    }
}
