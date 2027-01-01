package app.bbmplay.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.bbmplay.*
import app.bbmplay.data.*

/**
 * R Beat Extras Pro 2 (v2.8.2): Gesture Player, Album Art Theme, Listening
 * Stats, Smart Queue, Bass Boost Pro, Gapless Playback. Sab asli engine par,
 * har card par honest limit. Live Lyrics Island yahan bhi nahi hai.
 */

@Composable
internal fun GesturePlayerCard(app: Bbm, d: LibraryData) {
    ExtraCard(Icons.Rounded.Speed, "Gesture Player",
        "Player mein cover par double-tap: left = 10 second peeche, right = 10 second aage. Mini player par swipe se next/previous pehle se hai.") {
        Toggle("Gesture Player", "Double-tap seek player screen par", d.settings.gesturePlayer) {
            app.library.settings { it.copy(gesturePlayer = !it.gesturePlayer) }
            app.say(if (!d.settings.gesturePlayer) "Gesture Player on: cover par double-tap karo" else "Gesture Player off")
        }
    }
}

@Composable
internal fun AlbumThemeCard(app: Bbm, d: LibraryData) {
    ExtraCard(Icons.Rounded.Contrast, "Album Art Theme",
        "App ke rang baj rahe gaane ke cover se aate hain, gaana badalte hi dheere se badalte hain. Fixed rang chahiye to Glass Theme Studio se chuno.") {
        Toggle("Album art ke rang", "On = cover ke rang, Off = fixed violet theme", d.settings.albumTheme) {
            val on = !d.settings.albumTheme
            app.library.settings { it.copy(albumTheme = on, accent = if (on) null else it.accent) }
            app.say(if (on) "Album Art Theme on" else "Fixed theme on")
        }
    }
}

@Composable
internal fun ListeningStatsCard(app: Bbm) {
    val p = paint
    val hist by app.library.history.collectAsState()
    val stats = remember(hist) {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val mins = hist.sumOf { it.s } / 60
        val today = hist.count { now - it.t < day }
        val week = hist.count { now - it.t < 7 * day }
        val topSong = hist.groupingBy { it.n }.eachCount().maxByOrNull { it.value }
        val topArtist = hist.groupingBy { it.a }.eachCount().maxByOrNull { it.value }
        listOf(
            "Total plays" to "${hist.size}",
            "Music suna" to if (mins >= 60) "${mins / 60} ghante ${mins % 60} minute" else "$mins minute",
            "Aaj ke plays" to "$today",
            "Is hafte" to "$week plays",
            "Top gaana" to (topSong?.let { "${it.key} (${it.value} baar)" } ?: "—"),
            "Top artist" to (topArtist?.let { "${it.key} (${it.value} baar)" } ?: "—"),
        )
    }
    ExtraCard(Icons.Rounded.Insights, "Listening Stats",
        "Tumhari asal listening history se hisaab, phone par hi. 30 second se kam sune gaane count nahi hote.") {
        if (hist.isEmpty()) T("Abhi history khaali hai — kuch gaane suno, stats yahan bante jayenge.", Type.small, color = p.soft, lines = 2)
        else stats.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                T(k, Type.small, color = p.soft, modifier = Modifier.weight(1f))
                T(v, Type.item)
            }
        }
        Spacer(Modifier.height(8.dp))
        Pill("Stats share karo", Icons.Rounded.IosShare, big = true, modifier = Modifier.fillMaxWidth()) {
            app.platform.share("R Beat Stats",
                "Meri R Beat Listening Stats\n" + stats.joinToString("\n") { "${it.first}: ${it.second}" } +
                    "\n— R Beat, Developed by Gyan")
        }
    }
}

@Composable
internal fun SmartQueueCard(app: Bbm, d: LibraryData) {
    val p = paint
    val q by app.player.queue.collectAsState()
    val hist by app.library.history.collectAsState()
    ExtraCard(Icons.Rounded.QueueMusic, "Smart Queue",
        "Queue ko taste se bharo, duplicate hatao, ya sirf aane wale gaane shuffle karo — baj raha gaana nahi rukta.") {
        T("Queue mein ${q.tracks.size} gaane, ${q.upNext.size} aane wale hain.", Type.small, color = p.soft, lines = 2)
        Spacer(Modifier.height(10.dp))
        Pill("Taste se queue bharo", Icons.Rounded.Bolt, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
            val plays = hist.groupingBy { it.i }.eachCount()
            val liked = d.liked.map { it.id }.toHashSet()
            val inQueue = q.tracks.map { it.id }.toHashSet()
            val pool = tastePool(app, d).filter { it.id !in inQueue }
                .sortedByDescending { (plays[it.id] ?: 0) * 2 + if (it.id in liked) 5 else 0 }
                .take(25)
            if (pool.isEmpty()) { app.say("Queue bharne ke liye naye gaane nahi mile"); return@Pill }
            app.player.add(pool)
            app.say("Smart Queue: ${pool.size} gaane taste se jude")
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("Duplicate hatao", big = true, modifier = Modifier.weight(1f)) {
                val up = q.upNext
                val seen = HashSet<String>(); val clean = up.filter { seen.add(it.id) }
                if (clean.size == up.size) { app.say("Queue mein duplicate nahi hai"); return@Pill }
                app.player.clearUpNext(); app.player.bring(clean)
                app.say("${up.size - clean.size} duplicate hate")
            }
            Pill("Aane wale shuffle", big = true, modifier = Modifier.weight(1f)) {
                val up = q.upNext
                if (up.size < 2) { app.say("Shuffle ke liye kam se kam 2 aane wale gaane chahiye"); return@Pill }
                app.player.clearUpNext(); app.player.bring(up.shuffled())
                app.say("Aane wale ${up.size} gaane shuffle ho gaye")
            }
        }
    }
}

@Composable
internal fun BassBoostCard(app: Bbm, d: LibraryData) {
    val s = d.sound
    fun set(f: (app.bbmplay.audio.SoundSettings) -> app.bbmplay.audio.SoundSettings) =
        app.library.sound { f(it.copy(on = true)) }
    ExtraCard(Icons.Rounded.Speaker, "Bass Boost Pro",
        "Asli low-shelf DSP par bass, saath mein compressor guard taaki awaaz phate nahi. Chhote speaker par zyada bass distortion de sakta hai.") {
        Choice("Bass preset", listOf("Off", "Halka", "Medium", "Heavy", "Beast"), when {
            s.bass <= 0.01f -> 0; s.bass < 0.35f -> 1; s.bass < 0.6f -> 2; s.bass < 0.85f -> 3; else -> 4
        }) { i ->
            set { it.copy(bass = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)[i],
                comp = if (i >= 3) maxOf(it.comp, 0.35f) else it.comp) }
        }
        Knob("Bass level", "Kitna gehra bass", s.bass) { v -> set { it.copy(bass = v) } }
        Toggle("Compressor guard", "Bass badhne par awaaz phatne se rokta hai", s.comp > 0.01f) {
            set { it.copy(comp = if (it.comp > 0.01f) 0f else 0.35f) }
        }
    }
}

@Composable
internal fun GaplessCard(app: Bbm, d: LibraryData) {
    val s = d.sound
    val gapless = s.crossfade == 0
    ExtraCard(Icons.Rounded.AllInclusive, "Gapless Playback",
        "Album ke gaane bina ruke, jaise record hue the — agla gaana pehle se taiyaar rehta hai. Streaming par network slow ho to halka gap aa sakta hai.") {
        Toggle("Gapless on", "On = crossfade band, gaane bina gap ke judte hain", gapless) {
            app.library.sound { it.copy(on = true, crossfade = if (gapless) 6 else 0) }
            app.say(if (gapless) "Crossfade on: gaane ghul ke badlenge" else "Gapless on: bina gap ke chalega")
        }
        if (!gapless) T("Abhi crossfade ${s.crossfade} second on hai — gapless ke liye upar wala toggle on karo.",
            Type.small, color = paint.soft, lines = 2)
    }
}
