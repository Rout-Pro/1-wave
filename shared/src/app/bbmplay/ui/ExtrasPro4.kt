package app.bbmplay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bbmplay.*
import app.bbmplay.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Six share and daily-life tools, each on its own page. Honest limits on every card. */

private fun songLink(t: Track): String =
    if (t.source == Source.YouTube && t.id.isNotBlank()) "https://music.youtube.com/watch?v=${t.id}"
    else "R Beat • ${t.title} — ${t.artist}"

private fun posterBitmap(title: String, artist: String, seed: Int): ImageBitmap {
    val bmp = ImageBitmap(1080, 1920)
    val hues = listOf(
        listOf(Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFF111827)),
        listOf(Color(0xFF0EA5E9), Color(0xFF6366F1), Color(0xFF0B1120)),
        listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFF1F2937)),
        listOf(Color(0xFF10B981), Color(0xFF0D9488), Color(0xFF052E2B)),
    )
    val colors = hues[((seed % hues.size) + hues.size) % hues.size]
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(bmp), Size(1080f, 1920f)) {
        drawRect(Brush.verticalGradient(colors))
        drawCircle(Color.White.copy(alpha = 0.14f), 420f, Offset(880f, 360f))
        drawCircle(Color.White.copy(alpha = 0.10f), 300f, Offset(140f, 1560f))
        // Equaliser bars.
        val rnd = kotlin.random.Random(seed)
        for (i in 0 until 24) {
            val h = 90f + rnd.nextFloat() * 300f
            drawRoundRect(Color.White.copy(alpha = 0.75f),
                Offset(90f + i * 38f, 1180f - h / 2), Size(20f, h),
                androidx.compose.ui.geometry.CornerRadius(10f, 10f))
        }
    }
    return bmp
}

@Composable
internal fun StatusSongCard(app: Bbm, d: LibraryData) {
    val p = paint
    val queue by app.player.queue.collectAsState()
    val now = queue.current ?: d.recent.firstOrNull() ?: d.liked.firstOrNull()
    ExtraCard(Icons.Rounded.IosShare, "Status Song Card",
        "A tall poster card with the song name and a play link, ready for WhatsApp Status or a story. Status itself cannot play the song; whoever taps the link hears it.") {
        if (now == null) {
            T("Play a song first, then its status card can be made here.", Type.small, color = p.soft, lines = 2)
        } else {
            Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFF111827))))
                .padding(22.dp), contentAlignment = Alignment.BottomStart) {
                Column {
                    T("NOW PLAYING", Type.tag, color = Color.White.copy(0.75f))
                    Spacer(Modifier.height(6.dp))
                    T(now.title, Type.title.copy(fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold), color = Color.White, lines = 3)
                    T(now.artist, Type.item, color = Color.White.copy(0.88f), lines = 2)
                    Spacer(Modifier.height(8.dp))
                    T("R Beat • Developed by Gyan", Type.small, color = Color.White.copy(0.75f))
                }
            }
            Spacer(Modifier.height(10.dp))
            Pill("Share status card", Icons.Rounded.IosShare, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
                app.platform.shareImage(
                    posterBitmap(now.title, now.artist, now.title.hashCode()),
                    "Status Song Card",
                    "🎵 ${now.title} — ${now.artist}\n▶ Play: ${songLink(now)}\n— R Beat, Developed by Gyan"
                )
            }
            Spacer(Modifier.height(8.dp))
            Pill("Copy play link", big = true, modifier = Modifier.fillMaxWidth()) {
                app.platform.copy(songLink(now)); app.say("Play link copied")
            }
        }
    }
}

@Composable
internal fun StoryLyricsCard(app: Bbm, d: LibraryData) {
    val p = paint
    val queue by app.player.queue.collectAsState()
    val now = queue.current ?: d.recent.firstOrNull()
    var lines by remember { mutableStateOf<List<String>>(emptyList()) }
    var at by remember { mutableStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    val sc = rememberCoroutineScope()
    LaunchedEffect(playing, at, lines) {
        if (playing && lines.isNotEmpty()) { delay(2400); if (at < lines.lastIndex) at++ else playing = false }
    }
    ExtraCard(Icons.Rounded.AspectRatio, "Story Lyrics Video",
        "A story-style lyrics preview that plays line by line in the app, with a shareable lyrics card. Video file export is not supported yet, so the share is a card plus the play link.") {
        if (now == null) {
            T("Play a song first, then its lyrics story can be made here.", Type.small, color = p.soft, lines = 2)
        } else {
            T("${now.title} — ${now.artist}", Type.item, lines = 2)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF7C3AED), Color(0xFFDB2777))))
                .padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (lines.isEmpty()) T(note ?: "Load the lyrics to start the story", Type.item, color = Color.White, lines = 3,
                        align = androidx.compose.ui.text.style.TextAlign.Center)
                    else {
                        lines.getOrNull(at - 1)?.let { T(it, Type.small, color = Color.White.copy(0.45f), lines = 2, align = androidx.compose.ui.text.style.TextAlign.Center) }
                        Spacer(Modifier.height(12.dp))
                        T(lines[at], Type.title.copy(fontSize = 26.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold), color = Color.White, lines = 4,
                            align = androidx.compose.ui.text.style.TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        lines.getOrNull(at + 1)?.let { T(it, Type.small, color = Color.White.copy(0.45f), lines = 2, align = androidx.compose.ui.text.style.TextAlign.Center) }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            lines.indices.take(30).forEach { i ->
                                Box(Modifier.height(4.dp).weight(1f).clip(RoundedCornerShape(2.dp))
                                    .background(if (i <= at) Color.White else Color.White.copy(0.3f)))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill(if (lines.isEmpty()) "Load lyrics" else if (playing) "Pause story" else "Play story",
                    Icons.Rounded.PlayArrow, filled = true, big = true, modifier = Modifier.weight(1f)) {
                    if (lines.isEmpty()) {
                        note = "Loading lyrics…"
                        sc.launch {
                            val found = runCatching { LyricsFinder.find(now) }.getOrNull()
                            val ls = found?.lines?.map { it.text }?.filter { it.isNotBlank() }.orEmpty()
                            if (ls.isEmpty()) note = "No lyrics found for this song"
                            else { lines = ls; at = 0; playing = true }
                        }
                    } else playing = !playing
                }
                Pill("Share lyrics card", Icons.Rounded.IosShare, big = true, modifier = Modifier.weight(1f)) {
                    val line = lines.getOrNull(at) ?: now.title
                    app.platform.shareImage(posterBitmap(now.title, now.artist, line.hashCode()), "Story Lyrics",
                        "“$line”\n🎵 ${now.title} — ${now.artist}\n▶ Play: ${songLink(now)}\n— R Beat, Developed by Gyan")
                }
            }
        }
    }
}

@Composable
internal fun PlaylistQrCard(app: Bbm, d: LibraryData) {
    val p = paint
    var chosen by remember { mutableStateOf(0) }
    ExtraCard(Icons.Rounded.Link, "Playlist QR Share",
        "A QR code for the playlist. Scanning opens the song links; the other phone does not need R Beat for the links, but the playlist itself stays on your phone.") {
        if (d.playlists.isEmpty()) {
            T("Create a playlist first, then its QR code can be made here.", Type.small, color = p.soft, lines = 2)
        } else {
            val pl = d.playlists[chosen.coerceIn(0, d.playlists.lastIndex)]
            Choice("Playlist", d.playlists.map { it.name }, chosen.coerceIn(0, d.playlists.lastIndex)) { chosen = it }
            T("${pl.tracks.size} songs. The QR carries the first song link and the full list travels with the share text.", Type.small, color = p.soft, lines = 3)
            Spacer(Modifier.height(10.dp))
            Pill("Share playlist QR", Icons.Rounded.Link, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
                val first = pl.tracks.firstOrNull()
                val text = buildString {
                    append("🎧 Playlist: ${pl.name} (${pl.tracks.size} songs)\n")
                    pl.tracks.take(20).forEachIndexed { i, t -> append("${i + 1}. ${t.title} — ${t.artist}\n   ${songLink(t)}\n") }
                    append("— R Beat, Developed by Gyan")
                }
                if (first != null) app.platform.shareQrText("Playlist QR", songLink(first), text)
                else app.say("This playlist is empty")
            }
        }
    }
}

@Composable
internal fun SongWallpaperCard(app: Bbm, d: LibraryData) {
    val p = paint
    val queue by app.player.queue.collectAsState()
    val now = queue.current ?: d.recent.firstOrNull() ?: d.liked.firstOrNull()
    ExtraCard(Icons.Rounded.AspectRatio, "Song Wallpaper Live",
        "Sets a tall song poster as your wallpaper. It updates when you tap here; automatic change on every song is not supported yet, and a live wallpaper uses extra battery.") {
        if (now == null) {
            T("Play a song first, then its wallpaper can be set here.", Type.small, color = p.soft, lines = 2)
        } else {
            T("${now.title} — ${now.artist}", Type.item, lines = 2)
            Spacer(Modifier.height(10.dp))
            Pill("Set as wallpaper", Icons.Rounded.AspectRatio, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
                val ok = app.platform.setWallpaper(posterBitmap(now.title, now.artist, now.title.hashCode() + 7))
                app.say(if (ok) "Wallpaper set from this song" else "Wallpaper could not be set on this phone")
            }
        }
    }
}

@Composable
internal fun SmartAlarmCard(app: Bbm, d: LibraryData) {
    val p = paint
    var hour by remember { mutableStateOf(6) }
    var minute by remember { mutableStateOf(0) }
    val queue by app.player.queue.collectAsState()
    val now = queue.current ?: d.liked.firstOrNull() ?: d.recent.firstOrNull()
    ExtraCard(Icons.Rounded.Bedtime, "Smart Alarm Song",
        "Opens your clock app with the alarm ready and the song name on it. You confirm once there; R Beat cannot ring by itself while the phone is off.") {
        Choice("Hour", (0..23).map { it.toString().padStart(2, '0') }, hour) { hour = it }
        Choice("Minute", listOf("00", "15", "30", "45"), minute / 15) { minute = it * 15 }
        T(if (now != null) "Wake-up song: ${now.title} — ${now.artist}" else "Play or like a song and it becomes the wake-up song.", Type.small, color = p.soft, lines = 2)
        Spacer(Modifier.height(10.dp))
        Pill("Set alarm for ${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}",
            Icons.Rounded.Bedtime, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
            val ok = app.platform.setSongAlarm(hour, minute, now?.let { "R Beat: ${it.title}" } ?: "R Beat alarm")
            if (!ok) app.say("No clock app was found on this phone")
        }
    }
}

@Composable
internal fun OfflineLyricsCard(app: Bbm, d: LibraryData) {
    val p = paint
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(0) }
    var total by remember { mutableStateOf(0) }
    var found by remember { mutableStateOf(0) }
    val sc = rememberCoroutineScope()
    val pool = remember(d.liked, d.recent, d.downloads) {
        (d.liked + d.recent + d.downloads.values.map { it.track }).distinctBy { it.id }.filter { !it.live }.take(100)
    }
    ExtraCard(Icons.Rounded.Lyrics, "Offline Lyrics Pack",
        "Downloads lyrics for liked, recent and downloaded songs so they show without internet. Needs internet once; songs with no lyrics anywhere are skipped and counted honestly.") {
        T("${pool.size} songs are ready for the pack (liked + recent + downloads).", Type.small, color = p.soft, lines = 2)
        if (total > 0) {
            Spacer(Modifier.height(8.dp))
            T(if (busy) "Downloading lyrics… $done of $total" else "Done: lyrics saved for $found of $total songs.", Type.small, color = p.soft, lines = 2)
        }
        Spacer(Modifier.height(10.dp))
        Pill(if (busy) "Downloading…" else "Download lyrics pack", Icons.Rounded.DownloadForOffline,
            filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
            if (busy) return@Pill
            if (pool.isEmpty()) { app.say("Play or like some songs first"); return@Pill }
            busy = true; done = 0; found = 0; total = pool.size
            sc.launch {
                for (t in pool) {
                    val got = runCatching { LyricsFinder.find(t) }.getOrNull()
                    if (got != null && got.lines.any { it.text.isNotBlank() }) found++
                    done++
                }
                busy = false
                app.say("Offline lyrics pack: $found of $total songs saved")
            }
        }
    }
}
