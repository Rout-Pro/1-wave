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
        "Double-tap the cover in the player: left goes back 10 seconds, right jumps ahead 10 seconds. Swiping the mini player already skips tracks.") {
        Toggle("Gesture Player", "Double-tap to seek on the player screen", d.settings.gesturePlayer) {
            app.library.settings { it.copy(gesturePlayer = !it.gesturePlayer) }
            app.say(if (!d.settings.gesturePlayer) "Gesture Player on: double-tap the cover" else "Gesture Player off")
        }
    }
}

@Composable
internal fun AlbumThemeCard(app: Bbm, d: LibraryData) {
    ExtraCard(Icons.Rounded.Contrast, "Album Art Theme",
        "App colours come from the playing song's cover and shift smoothly when the song changes. Choose a fixed colour in Glass Theme Studio if you prefer.") {
        Toggle("Album art colours", "On: cover colours. Off: fixed violet theme.", d.settings.albumTheme) {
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
            "Music listened" to if (mins >= 60) "${mins / 60} hours ${mins % 60} minutes" else "$mins minute",
            "Plays today" to "$today",
            "This week" to "$week plays",
            "Top song" to (topSong?.let { "${it.key} (${it.value} plays)" } ?: "—"),
            "Top artist" to (topArtist?.let { "${it.key} (${it.value} plays)" } ?: "—"),
        )
    }
    ExtraCard(Icons.Rounded.Insights, "Listening Stats",
        "Calculated from your real listening history, on your phone. Songs heard for under 30 seconds are not counted.") {
        if (hist.isEmpty()) T("Your history is empty. Play some songs and your stats will build up here.", Type.small, color = p.soft, lines = 2)
        else stats.forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                T(k, Type.small, color = p.soft, modifier = Modifier.weight(1f))
                T(v, Type.item)
            }
        }
        Spacer(Modifier.height(8.dp))
        Pill("Share stats", Icons.Rounded.IosShare, big = true, modifier = Modifier.fillMaxWidth()) {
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
    ExtraCard(Icons.AutoMirrored.Rounded.QueueMusic, "Smart Queue",
        "Fill the queue from your taste, remove duplicates, or shuffle only what is coming next. The playing song never stops.") {
        T("The queue has ${q.tracks.size} songs, with ${q.upNext.size} coming next.", Type.small, color = p.soft, lines = 2)
        Spacer(Modifier.height(10.dp))
        Pill("Fill queue from taste", Icons.Rounded.Bolt, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
            val plays = hist.groupingBy { it.i }.eachCount()
            val liked = d.liked.map { it.id }.toHashSet()
            val inQueue = q.tracks.map { it.id }.toHashSet()
            val pool = tastePool(app, d).filter { it.id !in inQueue }
                .sortedByDescending { (plays[it.id] ?: 0) * 2 + if (it.id in liked) 5 else 0 }
                .take(25)
            if (pool.isEmpty()) { app.say("No new songs were found to fill the queue"); return@Pill }
            app.player.add(pool)
            app.say("Smart Queue: ${pool.size} songs added from your taste")
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("Remove duplicates", big = true, modifier = Modifier.weight(1f)) {
                val up = q.upNext
                val seen = HashSet<String>(); val clean = up.filter { seen.add(it.id) }
                if (clean.size == up.size) { app.say("There are no duplicates in the queue"); return@Pill }
                app.player.clearUpNext(); app.player.bring(clean)
                app.say("${up.size - clean.size} duplicates removed")
            }
            Pill("Shuffle upcoming", big = true, modifier = Modifier.weight(1f)) {
                val up = q.upNext
                if (up.size < 2) { app.say("At least 2 upcoming songs are needed to shuffle"); return@Pill }
                app.player.clearUpNext(); app.player.bring(up.shuffled())
                app.say("The next ${up.size} songs have been shuffled")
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
        "Real low-shelf DSP bass with a compressor guard so the sound does not break up. Too much bass can distort on small speakers.") {
        Choice("Bass preset", listOf("Off", "Light", "Medium", "Heavy", "Beast"), when {
            s.bass <= 0.01f -> 0; s.bass < 0.35f -> 1; s.bass < 0.6f -> 2; s.bass < 0.85f -> 3; else -> 4
        }) { i ->
            set { it.copy(bass = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)[i],
                comp = if (i >= 3) maxOf(it.comp, 0.35f) else it.comp) }
        }
        Knob("Bass level", "How deep the bass goes", s.bass) { v -> set { it.copy(bass = v) } }
        Toggle("Compressor guard", "Stops the sound breaking up as bass rises", s.comp > 0.01f) {
            set { it.copy(comp = if (it.comp > 0.01f) 0f else 0.35f) }
        }
    }
}

@Composable
internal fun GaplessCard(app: Bbm, d: LibraryData) {
    val s = d.sound
    val gapless = s.crossfade == 0
    ExtraCard(Icons.Rounded.AllInclusive, "Gapless Playback",
        "Album tracks play without a break, exactly as recorded. The next song is prepared in advance. On a slow network a short gap can still occur while streaming.") {
        Toggle("Gapless on", "On: crossfade off, songs join without gaps.", gapless) {
            app.library.sound { it.copy(on = true, crossfade = if (gapless) 6 else 0) }
            app.say(if (gapless) "Crossfade on: songs will blend into each other" else "Gapless on: playback continues without gaps")
        }
        if (!gapless) T("Crossfade is on at ${s.crossfade} seconds. Turn on the toggle above for gapless playback.",
            Type.small, color = paint.soft, lines = 2)
    }
}
