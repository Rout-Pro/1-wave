package app.bbmplay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bbmplay.*
import app.bbmplay.audio.Meter
import app.bbmplay.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * R Beat Extras Pro (v2.8.1): Smart Shuffle, Lyrics Karaoke, Visualizer,
 * Playlist Cover, Offline Smart Download, Widget Pro. Sab asli engine par —
 * queue, synced lyrics, FFT meter, downloads, home-screen widget.
 * Live Lyrics Island yahan bhi nahi hai (owner excluded).
 */

private fun tastePool(app: Bbm, d: LibraryData): List<Track> =
    (d.recent + d.liked + d.downloads.values.map { it.track } + (app.own ?: emptyList()) +
        d.playlists.flatMap { it.tracks }).distinctBy { it.id }.filter { !it.live }

@Composable
internal fun SmartShuffleCard(app: Bbm, d: LibraryData) {
    val p = paint
    var mode by remember { mutableStateOf(0) }
    val hist by app.library.history.collectAsState()
    val pool = remember(d.recent, d.liked, d.downloads, d.playlists, app.own) { tastePool(app, d) }
    ExtraCard(Icons.Rounded.Shuffle, "Smart Shuffle Pro",
        "Taste-weighted shuffle: zyada sune/liked gaane zyada chance, ek hi artist lagataar nahi. Server AI nahi, phone par hi hisaab hai.") {
        Choice("Shuffle style", listOf("Taste mix", "Fresh (kam sune hue)", "Artist spread"), mode) { mode = it }
        T("${pool.size} gaano ke pool se shuffle banega (recent + liked + downloads + device + playlists).",
            Type.small, color = p.soft, lines = 2)
        Spacer(Modifier.height(10.dp))
        Pill("Smart Shuffle chalao", Icons.Rounded.Shuffle, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
            if (pool.isEmpty()) { app.say("Pehle kuch gaane suno, phir Smart Shuffle taste seekhega"); return@Pill }
            val plays = hist.groupingBy { it.i }.eachCount()
            val likedIds = d.liked.map { it.id }.toHashSet()
            val recentAt = d.recent.mapIndexed { i, t -> t.id to i }.toMap()
            val rnd = Random(System.nanoTime())
            fun weight(t: Track): Double {
                val pl = plays[t.id] ?: 0
                val liked = if (t.id in likedIds) 8.0 else 0.0
                val fresh = recentAt[t.id]?.let { (30 - it).coerceAtLeast(0) * 0.2 } ?: 0.0
                return when (mode) {
                    1 -> 1.0 + liked * 0.3 + (if (pl == 0) 6.0 else 2.0 / (1 + pl)) + fresh * 0.2
                    else -> 1.0 + pl * 1.5 + liked + fresh
                }
            }
            // Weighted sampling bina repeat ke, phir artist-spread greedy pass.
            val bag = pool.map { it to Math.pow(rnd.nextDouble().coerceAtLeast(1e-9), 1.0 / weight(it)) }
                .sortedByDescending { it.second }.map { it.first }.toMutableList()
            val out = ArrayList<Track>(bag.size)
            while (bag.isNotEmpty()) {
                val lastArtist = out.lastOrNull()?.artist
                val pick = if (mode == 2 || bag.size > 3) {
                    val i = bag.indexOfFirst { it.artist != lastArtist }
                    if (i in 1..6) bag.removeAt(i) else bag.removeAt(0)
                } else bag.removeAt(0)
                out += pick
            }
            app.player.play(out.take(100), 0, "Smart Shuffle Pro")
            app.say("Smart Shuffle Pro: ${out.take(100).size} gaane, ${listOf("Taste mix", "Fresh", "Artist spread")[mode]}")
        }
    }
}

@Composable
internal fun KaraokeCard(app: Bbm) {
    val p = paint
    val q by app.player.queue.collectAsState()
    val st by app.player.state.collectAsState()
    val t = q.current
    val lyrics by produceState<Lyrics?>(null, t?.id) {
        value = null
        val track = t
        if (track != null && !track.live) {
            value = try { app.words(track) } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
        }
    }
    var pos by remember(t?.id) { mutableLongStateOf(app.player.positionMs) }
    LaunchedEffect(t?.id, st.playing) {
        pos = app.player.positionMs
        while (st.playing) { delay(120); pos = app.player.positionMs }
    }
    ExtraCard(Icons.Rounded.Lyrics, "Lyrics Karaoke",
        "Chal rahe gaane ki synced line badi dikhti hai, shabd ke saath progress. Synced lyrics na mile to plain lyrics, fake timing nahi.") {
        when {
            t == null -> T("Pehle koi gaana chalao, karaoke yahan usi ke saath chalega.", Type.small, color = p.soft, lines = 2)
            t.live -> T("Live audio ke lyrics nahi hote — koi studio gaana chalao.", Type.small, color = p.soft, lines = 2)
            lyrics == null -> T("\"${t.title}\" ke lyrics dhoondh rahe hain… na mile to yahi bata dega, banawati line nahi ayegi.",
                Type.small, color = p.soft, lines = 3)
            else -> {
                val ly = lyrics!!
                if (!ly.synced || ly.lines.isEmpty()) {
                    T("Is gaane ke synced lyrics nahi mile — plain lyrics player ke Lyrics tab mein hain. Karaoke ke liye synced wala gaana chalao.",
                        Type.small, color = p.soft, lines = 3)
                } else {
                    val at = ly.lines.indexOfLast { it.start <= pos + 120 }.coerceAtLeast(0)
                    val line = ly.lines.getOrNull(at)
                    val next = ly.lines.getOrNull(at + 1)
                    val frac = if (line == null) 0f else {
                        val span = (line.end - line.start).coerceAtLeast(600)
                        ((pos - line.start).toFloat() / span).coerceIn(0f, 1f)
                    }
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF1B1035), Color(0xFF3B0A4A), Color(0xFF12082B))))
                        .padding(20.dp)) {
                        Column {
                            T(t.title, Type.small, color = Color.White.copy(0.65f))
                            Spacer(Modifier.height(10.dp))
                            T(line?.text?.ifEmpty { "•  •  •" } ?: "♪",
                                Type.title.copy(fontSize = 27.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold),
                                color = Color.White, lines = 3)
                            Spacer(Modifier.height(12.dp))
                            Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(0.22f))) {
                                Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(RoundedCornerShape(3.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFFB03AFB), Color(0xFFFF6BC1)))))
                            }
                            if (!next?.text.isNullOrEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                T(next!!.text, Type.item, color = Color.White.copy(0.55f), lines = 2)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Pill(if (st.playing) "Pause" else "Play", if (st.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            filled = true, big = true, modifier = Modifier.weight(1f)) { app.player.toggle() }
                        Pill("Line dobara", Icons.Rounded.Replay, big = true, modifier = Modifier.weight(1f)) {
                            line?.let { app.player.seek(it.start.coerceAtLeast(0)); app.player.resume() }
                        }
                    }
                    T("Lyrics: ${ly.source}${if (ly.byWord) " • word-by-word timing" else " • line timing"}",
                        Type.small, color = p.faint, lines = 1)
                }
            }
        }
    }
}

@Composable
internal fun VisualizerCard(app: Bbm) {
    val p = paint
    val st by app.player.state.collectAsState()
    val still = LocalStill.current
    var style by remember { mutableStateOf(0) }
    var sens by remember { mutableStateOf(1f) }
    val bars = remember { FloatArray(48) }
    val soft = remember { FloatArray(48) { if (still) 0.35f + 0.25f * sin(it * 0.7f) else 0f } }
    val tick = remember { mutableIntStateOf(0) }
    if (!still) {
        DisposableEffect(Unit) {
            Meter.watchers.incrementAndGet()
            onDispose { Meter.watchers.decrementAndGet() }
        }
        LaunchedEffect(st.playing) {
            var last = withFrameMillis { it }
            while (true) {
                delay(if (app.light) 33 else 16)
                var move = st.playing
                withFrameMillis { now ->
                    val dt = (now - last).coerceIn(1, 60) / 1000f; last = now
                    if (st.playing) Meter.bars(bars) else bars.fill(0f)
                    for (i in soft.indices) {
                        val e = bars[i] - soft[i]
                        soft[i] += e * (1 - exp(-dt * if (e > 0) 24f else 6.5f))
                        if (soft[i] > 0.004f) move = true
                    }
                    tick.intValue++
                }
                if (!move) break
            }
        }
    }
    ExtraCard(Icons.Rounded.GraphicEq, "Visualizer Pro",
        "Asli FFT spectrum hai (phone par banta hai) — gaana band ho to bars bhi band. Card screen se hate to kaam ruk jata hai, battery bachegi.") {
        Choice("Visualizer style", listOf("Bars", "Wave", "Ring"), style) { style = it }
        val sh = RoundedCornerShape(24.dp)
        Canvas(Modifier.fillMaxWidth().height(170.dp).clip(sh)
            .background(Brush.verticalGradient(listOf(Color(0xFF0D0A1F), Color(0xFF1B1035))))
            .border(1.dp, p.line, sh)) {
            tick.intValue
            val glow = p.glow; val second = p.second
            when (style) {
                1 -> {
                    val path = androidx.compose.ui.graphics.Path()
                    val mid = size.height * 0.62f
                    for (i in soft.indices) {
                        val x = size.width * i / (soft.size - 1)
                        val y = mid - soft[i] * sens * size.height * 0.5f
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    val fill = androidx.compose.ui.graphics.Path().apply {
                        addPath(path); lineTo(size.width, size.height); lineTo(0f, size.height); close()
                    }
                    drawPath(fill, Brush.verticalGradient(listOf(glow.copy(0.35f), Color.Transparent)))
                    drawPath(path, Brush.horizontalGradient(listOf(glow, second)),
                        style = Stroke(3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                2 -> {
                    val c = Offset(size.width / 2, size.height / 2)
                    val base = size.minDimension * 0.26f
                    for (i in soft.indices) {
                        val a = (i.toFloat() / soft.size) * 2f * PI.toFloat() - PI.toFloat() / 2
                        val r1 = base
                        val r2 = base + soft[i] * sens * size.minDimension * 0.22f + 2f
                        drawLine(
                            Brush.linearGradient(listOf(glow, second)),
                            Offset(c.x + cos(a) * r1, c.y + sin(a) * r1),
                            Offset(c.x + cos(a) * r2, c.y + sin(a) * r2),
                            strokeWidth = 3.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                    drawCircle(Brush.radialGradient(listOf(glow.copy(0.5f), Color.Transparent), center = c, radius = base),
                        base, c)
                }
                else -> {
                    val step = size.width / soft.size
                    val brush = Brush.verticalGradient(listOf(second, glow))
                    for (i in soft.indices) {
                        val v = (soft[i] * sens).coerceIn(0f, 1f) * size.height * 0.86f
                        if (v < 2f) continue
                        drawRoundRect(brush, Offset(i * step + step * 0.18f, size.height - v),
                            Size(step * 0.64f, v), androidx.compose.ui.geometry.CornerRadius(step * 0.32f))
                    }
                }
            }
        }
        Knob("Sensitivity", "Bars kitni uchhlein", sens, 0.5f..2f, middle = 1f, step = 0.05f) { sens = it }
        if (!st.playing) T("Gaana chalao — visualizer usi ki asli awaaz par nachega.", Type.small, color = p.soft, lines = 2)
    }
}

private val CoverPalettes = listOf(
    listOf(Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFF1B1035)),
    listOf(Color(0xFF06B6D4), Color(0xFF3B82F6), Color(0xFF0B1E3A)),
    listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFF2A0E0E)),
    listOf(Color(0xFF10B981), Color(0xFF14B8A6), Color(0xFF06231C)),
)

private fun DrawScope.coverArt(seed: Int, colors: List<Color>) {
    val rnd = Random(seed)
    drawRect(Brush.linearGradient(listOf(colors[2], colors[0].copy(alpha = 0.85f), colors[1].copy(alpha = 0.9f)),
        Offset.Zero, Offset(size.width, size.height)))
    repeat(7) {
        val r = size.minDimension * (0.12f + rnd.nextFloat() * 0.34f)
        val c = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height)
        drawCircle(Brush.radialGradient(listOf(colors[it % 2].copy(alpha = 0.5f), Color.Transparent), center = c, radius = r), r, c)
    }
    val cx = size.width * (0.3f + rnd.nextFloat() * 0.4f)
    val cy = size.height * (0.28f + rnd.nextFloat() * 0.3f)
    val ring = size.minDimension * 0.30f
    drawCircle(Color.White.copy(alpha = 0.16f), ring, Offset(cx, cy), style = Stroke(size.minDimension * 0.035f))
    drawCircle(Color.White.copy(alpha = 0.10f), ring * 0.68f, Offset(cx, cy), style = Stroke(size.minDimension * 0.02f))
    drawCircle(colors[1], size.minDimension * 0.055f, Offset(cx, cy))
    // Wave bars neeche — R Beat ki pehchan.
    val n = 28; val step = size.width / n
    for (i in 0 until n) {
        val h = size.height * (0.05f + 0.16f * (0.5f + 0.5f * sin(i * 0.55f + seed % 7)) * (0.4f + rnd.nextFloat() * 0.6f))
        drawRoundRect(Color.White.copy(alpha = 0.75f),
            Offset(i * step + step * 0.22f, size.height - h - size.height * 0.06f),
            Size(step * 0.56f, h), androidx.compose.ui.geometry.CornerRadius(step * 0.28f))
    }
}

@Composable
internal fun PlaylistCoverCard(app: Bbm, d: LibraryData) {
    val p = paint
    var chosen by remember { mutableStateOf(0) }
    var style by remember { mutableStateOf(0) }
    var roll by remember { mutableStateOf(0) }
    ExtraCard(Icons.Rounded.Image, "Playlist Cover Studio",
        "Cover phone par banta hai (generative art, cloud AI nahi) — naam aur gaano se rang/shape. Image share ho jati hai; playlist ke andar cover set karna abhi model mein nahi hai, honest.") {
        if (d.playlists.isEmpty()) {
            T("Pehle ek playlist banao, phir uska cover yahan banega.", Type.small, color = p.soft, lines = 2)
        } else {
            val pl = d.playlists[chosen.coerceIn(0, d.playlists.lastIndex)]
            Choice("Playlist", d.playlists.map { it.name }, chosen.coerceIn(0, d.playlists.lastIndex)) { chosen = it }
            Choice("Cover style", listOf("Neon", "Ocean", "Sunset", "Forest"), style) { style = it }
            val seed = remember(pl.id, pl.name, pl.tracks.size, style, roll) {
                (pl.name.hashCode() * 31 + pl.tracks.size * 131 + style * 977 + roll * 7919)
            }
            val colors = CoverPalettes[style]
            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(26.dp))) {
                Canvas(Modifier.fillMaxSize()) { coverArt(seed, colors) }
                Column(Modifier.align(Alignment.TopStart).padding(20.dp)) {
                    T(pl.name, Type.title.copy(fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
                        color = Color.White, lines = 3)
                    Spacer(Modifier.height(6.dp))
                    T("${pl.tracks.size} gaane • R Beat", Type.item, color = Color.White.copy(0.85f))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("Naya design", Icons.Rounded.Refresh, big = true, modifier = Modifier.weight(1f)) { roll++ }
                Pill("Cover share karo", Icons.Rounded.IosShare, filled = true, big = true, modifier = Modifier.weight(1f)) {
                    val bmp = ImageBitmap(900, 900)
                    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(bmp), Size(900f, 900f)) {
                        coverArt(seed, colors)
                    }
                    app.platform.shareImage(bmp, "Playlist cover",
                        "\"${pl.name}\" — ${pl.tracks.size} gaane\nR Beat par bana cover • Developed by Gyan")
                }
            }
        }
    }
}

@Composable
internal fun SmartDownloadCard(app: Bbm, d: LibraryData) {
    val p = paint
    var count by remember { mutableStateOf(1) }
    val hist by app.library.history.collectAsState()
    val candidates = remember(d.liked, d.recent, d.playlists, d.downloads, hist) {
        val plays = hist.groupingBy { it.i }.eachCount()
        val likedIds = d.liked.map { it.id }.toHashSet()
        (d.liked + d.recent + d.playlists.flatMap { it.tracks }).distinctBy { it.id }
            .filter { !it.live && it.source != Source.File && it.id !in d.downloads }
            .sortedByDescending { (if (it.id in likedIds) 1000 else 0) + (plays[it.id] ?: 0) * 10 }
    }
    val want = listOf(10, 25, 50, 100)[count]
    ExtraCard(Icons.Rounded.DownloadForOffline, "Offline Smart Download",
        "Liked + sabse zyada sune hue gaane pehle download hote hain. Storage aur data tumhara lagega — Wi-Fi setting lagi ho to download Wi-Fi ka wait karega.") {
        T("Abhi ${d.downloads.size} gaane offline hain. ${candidates.size} aur smart candidates ready hain (liked/recent/playlists se, jo abhi download nahi hue).",
            Type.small, color = p.soft, lines = 3)
        Choice("Kitne gaane", listOf("10 gaane", "25 gaane", "50 gaane", "100 gaane"), count) { count = it }
        if (d.settings.downloadWifi) T("Wi-Fi only download on hai — mobile data par ye wait karega.", Type.small, color = p.soft, lines = 2)
        Spacer(Modifier.height(8.dp))
        Pill("Smart download shuru karo", Icons.Rounded.DownloadForOffline, filled = true, big = true,
            modifier = Modifier.fillMaxWidth()) {
            if (candidates.isEmpty()) { app.say("Smart list khali hai — liked/recent sab already offline hai"); return@Pill }
            val take = candidates.take(want)
            app.downloads.add(take)
            app.say("Smart download: ${take.size} gaane queue mein")
        }
    }
}

@Composable
internal fun WidgetProCard(app: Bbm) {
    val p = paint
    ExtraCard(Icons.Rounded.Widgets, "Widget Pro",
        "Home screen widget: cover, gaana, artist, prev/play/next aur like — app khole bina. Launcher pin support na kare to manually add karna padega.") {
        T("Widget par like dabane se gaana liked mein jata hai, cover tap karne se R Beat khulta hai. Gaana badle to widget khud update hota hai.",
            Type.small, color = p.soft, lines = 3)
        Spacer(Modifier.height(10.dp))
        Pill("Home screen par widget lagao", Icons.Rounded.Widgets, filled = true, big = true,
            modifier = Modifier.fillMaxWidth()) {
            if (app.platform.pinWidget()) app.say("Launcher se widget confirm karo")
            else app.say("Launcher pin nahi deta — home screen long-press karke R Beat widget add karo")
        }
    }
}
