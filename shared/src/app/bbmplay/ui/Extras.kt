package app.bbmplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bbmplay.*
import app.bbmplay.audio.*
import app.bbmplay.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * R Beat Extras: the god-level shelf. Every card drives the real engine that already
 * lives in the app (DSP in Sound.kt, player queue, library history) — nothing here is
 * a dummy switch, and every card says its honest limit on its face.
 */
@Composable
fun ExtrasView() {
    val app = LocalApp.current; val p = paint
    val d by app.library.data.collectAsState(); val s = d.sound
    fun set(f: (SoundSettings) -> SoundSettings) = app.library.sound { f(it.copy(on = true)) }
    Rows(Modifier.fillMaxSize(), contentPadding = pads(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { PageTop("R Beat Extras", sub = "God-level features, sab asli engine par") }

        item { ExtraCard(Icons.Rounded.Tune, "Pro Studio", "Parametric EQ, compressor, reverb, pitch/tempo — vocal remover approximate hai, studio stems nahi.") {
            val hz = listOf(60f, 230f, 910f, 3600f, 14000f)
            hz.forEachIndexed { i, f ->
                val gain = s.parametric.firstOrNull { it.hz == f }?.gain ?: 0f
                Knob("${f.roundToInt()} Hz", "5-band parametric EQ", gain, -12f..12f, middle = 0f, step = 0.5f) { v ->
                    set { it.copy(parametric = it.parametric.filterNot { b -> b.hz == f } + if (kotlin.math.abs(v) > 0.1f) listOf(EqBand(if (i == 0) BandType.LowShelf else if (i == 4) BandType.HighShelf else BandType.Peak, f, v, 1.1f)) else emptyList()) }
                }
            }
            Knob("Compressor", "Awaaz barabar, limiter upar se guard karta hai", s.comp) { v -> set { it.copy(comp = v) } }
            Choice("Reverb", listOf("Room", "Hall", "Plate"), s.reverb) { i -> set { it.copy(reverb = i, room = if (it.room == 0f) 0.35f else it.room) } }
            Knob("Reverb amount", "Kamra kitna bada lage", s.room) { v -> set { it.copy(room = v) } }
            Knob("Pitch", "Sur upar-neeche, tempo alag", s.pitch, 0.7f..1.4f, middle = 1f, step = 0.01f) { v -> set { it.copy(pitch = v) } }
            Knob("Tempo", "Speed alag, pitch alag", s.speed, 0.6f..1.6f, middle = 1f, step = 0.01f) { v -> set { it.copy(speed = v) } }
            Toggle("Vocal remover (approximate)", "Center voice dabti hai; har gaane par saaf nahi hoga", s.sing) { set { it.copy(sing = !it.sing) } }
        } }

        item { ExtraCard(Icons.Rounded.Sensors, "3D Spatial Pro", "Orbit speed/depth aur rooms asli DSP par. Head-tracking phone rotation se hai, earbuds se nahi.") {
            Toggle("3D orbit", "Gaana sir ke chaaron taraf ghoomta hai (headphones best)", s.orbit) { set { it.copy(orbit = !it.orbit) } }
            Knob("Orbit speed", "Kitni tez ghoome", s.orbitSpeed, 0.2f..2.5f, middle = 1f, step = 0.05f) { v -> set { it.copy(orbitSpeed = v, orbit = true) } }
            Knob("Orbit depth", "Kitna door tak jaye", s.orbitDepth) { v -> set { it.copy(orbitDepth = v, orbit = true) } }
            Choice("Room", listOf("Chhota room", "Bada hall", "Plate"), s.reverb) { i -> set { it.copy(reverb = i, room = listOf(0.25f, 0.5f, 0.35f)[i]) } }
            var head by remember { mutableStateOf(SpatialHead.on) }
            Toggle("Head-tracking (phone rotation)", "Phone ghumao, awaaz udhar jhukti hai — earbud tracking nahi hai", head) { head = !head; app.platform.headTrack(head); if (head) set { it.copy(orbit = true) } }
        } }

        item { ExtraCard(Icons.Rounded.Album, "AI DJ Pro", "Mood/energy arc tumhare taste (plays/likes) se banta hai — BPM analysis nahi, energy taste-based hai.") {
            var arc by remember { mutableStateOf(1) }
            Choice("Energy arc", listOf("Chill", "Rise", "Peak party", "Cool down"), arc) { arc = it }
            Pill("DJ set chalao", Icons.Rounded.PlayArrow, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
                val plays0 = app.library.history.value
                val plays = plays0.groupingBy { it.i }.eachCount()
                val pool = (d.recent + d.liked + d.downloads.values.map { it.track }).distinctBy { it.id }
                    .sortedByDescending { plays[it.id] ?: 0 }
                if (pool.isEmpty()) { app.say("Pehle kuch gaane suno, DJ tumhara taste seekhega"); return@Pill }
                val ordered = when (arc) {
                    0 -> pool.reversed()
                    2 -> pool
                    3 -> pool.sortedBy { plays[it.id] ?: 0 }
                    else -> pool.filterIndexed { i, _ -> i % 2 == 0 }.reversed() + pool.filterIndexed { i, _ -> i % 2 == 1 }
                }
                set { it.copy(crossfade = if (it.crossfade == 0) 6 else it.crossfade) }
                app.player.play(ordered.take(50), 0, "AI DJ Pro")
                app.say("AI DJ Pro: ${ordered.take(50).size} gaane, crossfade on")
            }
        } }

        item { ExtraCard(Icons.Rounded.GraphicEq, "Smart Crossfade Pro", "Beat-match approximate hai (tight fade), asli beat grid analysis nahi.") {
            Knob("Crossfade", if (s.crossfade == 0) "Off" else "${s.crossfade} seconds", s.crossfade.toFloat(), 0f..12f, step = 1f) { v -> set { it.copy(crossfade = v.roundToInt()) } }
            Choice("Transition", listOf("Smooth", "Beat-match (approximate)"), s.crossMode) { i -> set { it.copy(crossMode = i, crossfade = if (i == 1) 4 else if (it.crossfade == 0) 6 else it.crossfade) } }
        } }

        item { ExtraCard(Icons.Rounded.Contrast, "Glass Theme Studio", "Glass ka rang aur tint tumhare haath mein — dock, header, sheets sab par lagega.") {
            val hues = listOf("Violet" to 0xFF8B5CF6, "Pink" to 0xFFDB2777, "Cyan" to 0xFF06B6D4, "Amber" to 0xFFF59E0B, "Green" to 0xFF10B981, "Blue" to 0xFF3B82F6)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                hues.forEach { (name, c) ->
                    Box(Modifier.size(44.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(c), Color(c).copy(alpha = 0.55f))))
                        .border(if (d.settings.accent == c) 3.dp else 1.dp, if (d.settings.accent == c) Color.White else p.line, CircleShape)
                        .tap(CircleShape, label = "$name glass") { app.library.settings { it.copy(accent = c) } })
                }
            }
            Spacer(Modifier.height(8.dp))
            Pill("Song ke rang par wapas", big = false) { app.library.settings { it.copy(accent = null) } }
            Knob("Glass tint", "Zyada = ghana glass, kam = saaf glass (blur hamesha rahega)", d.settings.glassTint, 0.6f..1.4f, middle = 1f, step = 0.05f) { v -> app.library.settings { it.copy(glassTint = v) } }
            Toggle("Liquid glass", "Dock/header/sheets mein background blur", d.settings.glass) { app.library.settings { it.copy(glass = !it.glass) } }
        } }

        item { ExtraCard(Icons.Rounded.DownloadForOffline, "Offline AI Playlist", "Downloads + device songs, tumhare plays se ranking. Khali ho to khali hi bolega, fake nahi.") {
            val hist by app.library.history.collectAsState()
            val plays = remember(hist) { hist.groupingBy { it.i }.eachCount() }
            val pool = remember(d.downloads, app.own, plays) {
                (d.downloads.values.map { it.track } + (app.own ?: emptyList())).distinctBy { it.id }
                    .sortedByDescending { plays[it.id] ?: 0 }
            }
            if (pool.isEmpty()) T("Abhi koi download ya device song nahi hai. Gaana download karo, phir yahan offline playlist banegi.", Type.small, color = p.soft, lines = 3)
            else {
                T("${pool.size} offline gaane ready hain — sabse zyada sune hue pehle.", Type.small, color = p.soft, lines = 2)
                Spacer(Modifier.height(10.dp))
                Pill("Offline playlist chalao", Icons.Rounded.PlayArrow, filled = true, big = true, modifier = Modifier.fillMaxWidth()) { app.player.play(pool.take(100), 0, "Offline AI Playlist") }
            }
            if (app.own == null) { Spacer(Modifier.height(8.dp)); Pill("Device songs scan karo") { app.readOwn() } }
        } }

        item { ExtraCard(Icons.Rounded.Stadium, "Concert Live", "Hall reverb + crowd layer phone par banta hai — asli concert recording nahi, approximate mahaul hai.") {
            Knob("Crowd layer", "Bheed ki goonj kitni ho", s.crowd) { v -> set { it.copy(crowd = v) } }
            Pill("Concert mode lagao", filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
                set { it.copy(reverb = 1, room = 0.5f, crowd = if (it.crowd == 0f) 0.55f else it.crowd, width = 0.5f, bass = 0.25f) }
                app.say("Concert Live on — hall + crowd")
            }
            Spacer(Modifier.height(8.dp))
            Pill("Concert band karo", big = false) { set { it.copy(crowd = 0f, room = 0f, width = 0f) } }
        } }

        item { ExtraCard(Icons.Rounded.Headphones, "Headphone Tuning", "Output-type profiles hain (earbuds/headphone/speaker/car) — exact model ki measurement nahi.") {
            val profiles = listOf(
                "Earbuds" to EqCurve("Earbuds", -2f, listOf(EqBand(BandType.LowShelf, 90f, 2.5f, 0.8f), EqBand(BandType.Peak, 6500f, -2f, 1.2f))),
                "Headphones" to EqCurve("Headphones", -1.5f, listOf(EqBand(BandType.Peak, 250f, -1.5f, 1f), EqBand(BandType.HighShelf, 9000f, 2f, 0.7f))),
                "Speaker" to EqCurve("Speaker", -1f, listOf(EqBand(BandType.LowShelf, 110f, 3f, 0.8f), EqBand(BandType.Peak, 3200f, 1.5f, 0.9f))),
                "Car" to EqCurve("Car", -2f, listOf(EqBand(BandType.LowShelf, 80f, 4f, 0.8f), EqBand(BandType.Peak, 400f, -2f, 1f), EqBand(BandType.HighShelf, 8000f, 2.5f, 0.7f))),
            )
            val chosen = profiles.indexOfFirst { it.first == s.headphones?.name }
            Choice("Output profile", listOf("Off") + profiles.map { it.first }, chosen + 1) { i -> set { it.copy(headphones = if (i == 0) null else profiles[i - 1].second) } }
        } }

        item { ExtraCard(Icons.Rounded.Bedtime, "Sleep Sound Studio", "Baarish/hawa/samundar/aag phone par banti hai, koi file/server nahi. Timer par awaaz dheere band hogi.") {
            var mix by remember { mutableStateOf(listOf(0f, 0f, 0f, 0f)) }
            val names = listOf("Rain (baarish)", "Wind (hawa)", "Ocean (samundar)", "Fire (aag)")
            names.forEachIndexed { i, name ->
                Knob(name, "", mix[i]) { v -> mix = mix.mapIndexed { j, x -> if (j == i) v else x }; app.platform.sleepSounds(mix[0], mix[1], mix[2], mix[3]) }
            }
            var timer by remember { mutableStateOf(0) }
            var sleepJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
            Choice("Sleep timer", listOf("Off", "15 min", "30 min", "60 min"), timer) { i ->
                timer = i; val mins = listOf(0, 15, 30, 60)[i]
                sleepJob?.cancel(); sleepJob = null
                if (mins > 0) {
                    app.player.sleep(mins)
                    sleepJob = app.scope.launch { delay(mins * 60_000L); app.platform.sleepSounds(0f, 0f, 0f, 0f); mix = listOf(0f, 0f, 0f, 0f) }
                    app.say("Sleep timer: $mins minute, phir sab band")
                } else app.player.sleep(null)
            }
            Pill("Sab sleep sounds band", big = false) { sleepJob?.cancel(); sleepJob = null; timer = 0; app.player.sleep(null); mix = listOf(0f, 0f, 0f, 0f); app.platform.sleepSounds(0f, 0f, 0f, 0f) }
        } }

        item { ExtraCard(Icons.Rounded.Insights, "Wrapped Film", "Tumhari asli listening history ki story — jo suna wahi dikhega, banawati numbers nahi.") {
            val hist by app.library.history.collectAsState()
            if (hist.isEmpty()) T("Abhi history khali hai. Kuch gaane suno, phir tumhari Wrapped Film yahan banegi.", Type.small, color = p.soft, lines = 3)
            else {
                val stats = remember(hist) { Triple(hist.sumOf { it.s } / 60,
                    hist.groupingBy { it.n }.eachCount().maxByOrNull { it.value },
                    hist.groupingBy { it.a }.eachCount().maxByOrNull { it.value }) }
                val totalMin = stats.first; val topSong = stats.second; val topArtist = stats.third
                val slides = listOf(
                    "Tumne ${hist.size} baar gaane suney" to "Kul lagbhag $totalMin minute music",
                    "Sabse zyada suna" to "${topSong?.key} — ${topSong?.value} baar",
                    "Top artist" to "${topArtist?.key} — ${topArtist?.value} plays",
                    "R Beat Wrapped" to "Developed by Gyan • ye film tumhari asli history se bani hai",
                )
                var at by remember { mutableStateOf(0) }
                Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFFF59E0B))))
                    .padding(20.dp), contentAlignment = Alignment.CenterStart) {
                    Column {
                        T(slides[at].first, Type.title.copy(fontSize = 26.sp, lineHeight = 31.sp), color = Color.White, lines = 3)
                        Spacer(Modifier.height(8.dp))
                        T(slides[at].second, Type.item, color = Color.White.copy(0.88f), lines = 3)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("Peeche", big = true, modifier = Modifier.weight(1f)) { at = (at - 1 + slides.size) % slides.size }
                    Pill(if (at == slides.lastIndex) "Phir se" else "Aage", filled = true, big = true, modifier = Modifier.weight(1f)) { at = (at + 1) % slides.size }
                }
            }
        } }
    }
}

@Composable
private fun ExtraCard(icon: ImageVector, title: String, limit: String, content: @Composable ColumnScope.() -> Unit) {
    val p = paint; val sh = RoundedCornerShape(28.dp)
    Column(Modifier.padding(horizontal = side()).fillMaxWidth().pane(sh).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFDB2777)))), contentAlignment = Alignment.Center) { Ic(icon, 25.dp, Color.White) }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                T(title, Type.head)
                T(limit, Type.small, color = p.soft, lines = 3)
            }
        }
        Spacer(Modifier.height(8.dp))
        content()
    }
}
