package com.ipvio.stream

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * الخرافي TV: the entry screen. Three tiles for the three kinds of content the provider delivers; each tile opens the
 * provider's own categories for that kind. No curated rows, no invented groupings - the structure comes from the provider.
 */
@Composable
fun SimpleHome(
    loading: Boolean,
    onLive: () -> Unit, onMovies: () -> Unit, onSeries: () -> Unit, onSettings: () -> Unit
) {
    val portrait = androidx.compose.ui.platform.LocalConfiguration.current.let { it.screenHeightDp >= it.screenWidthDp }
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(lerp(Look.bg, Look.accent1, 0.10f), Look.bg)))
            .padding(horizontal = if (portrait) 16.dp else 40.dp, vertical = if (portrait) 14.dp else 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark(Modifier.size(if (portrait) 34.dp else 44.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("الخرافي TV", color = DS.Gold, fontSize = if (portrait) 22.sp else 30.sp, fontWeight = FontWeight.ExtraBold)
                Text("اختر نوع المحتوى", color = Muted, fontSize = if (portrait) 12.sp else 15.sp)
            }
            Box(
                Modifier.size(if (portrait) 40.dp else 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(DS.Overlay2)
                    .clickable { onSettings() },
                contentAlignment = Alignment.Center
            ) { Text("⚙", color = Color.White, fontSize = if (portrait) 18.sp else 22.sp) }
        }
        Spacer(Modifier.height(if (portrait) 12.dp else 20.dp))
        TypeTile("قنوات", "قنوات البث المباشر", "ق", loading, Modifier.weight(1f), onLive)
        Spacer(Modifier.height(if (portrait) 10.dp else 16.dp))
        TypeTile("أفلام", "أفلام عند الطلب", "أ", loading, Modifier.weight(1f), onMovies)
        Spacer(Modifier.height(if (portrait) 10.dp else 16.dp))
        TypeTile("مسلسلات", "مسلسلات عند الطلب", "م", loading, Modifier.weight(1f), onSeries)
    }
}

@Composable
private fun TypeTile(
    title: String, subtitle: String, mark: String, loading: Boolean,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) focusScale(1.02f) else 1f, label = "tile")
    val shape = RoundedCornerShape(DS.RadiusL)
    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(lerp(Look.surf, Look.accent1, 0.16f), Look.surf2)))
            .border(if (focused) DS.FocusBorder else 1.dp, if (focused) Color.White else DS.Hairline, shape)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(50)).background(lerp(Color.Black, DS.Gold, 0.18f)),
            contentAlignment = Alignment.Center
        ) { Text(mark, color = DS.Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(if (loading) "جارٍ التحميل…" else subtitle, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("‹", color = if (focused) Color.White else Muted, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}
