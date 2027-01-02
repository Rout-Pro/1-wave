package app.bbmplay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import app.bbmplay.*
import app.bbmplay.data.*
import kotlinx.coroutines.launch

/** R Beat Extras Pro 3: AI DJ Voice, Studio Mastering, Pro EQ Graph,
 *  Mood Room, Car Mode Pro, Voice Request. Real engine, honest limits. */

@Composable
internal fun DjVoiceCard(app: Bbm) {
    val q by app.player.queue.collectAsState()
    ExtraCard(Icons.Rounded.Mic, "AI DJ Voice",
        "The host introduces the playing song out loud using your phone's voice. Voice quality depends on the phone's speech engine.") {
        val cur = q.current
        T(cur?.let { "Now playing: ${it.title} — ${it.artist}" } ?: "Play a song first, then ask the host.",
            Type.small, color = paint.soft, lines = 2)
        Spacer(Modifier.height(10.dp))
        Pill("Introduce this song", Icons.Rounded.PlayArrow, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
            val t = q.current ?: run { app.say("Play a song first"); return@Pill }
            val next = q.upNext.firstOrNull()
            val line = "You're listening to R Beat. Now playing ${t.title} by ${t.artist}." +
                (next?.let { " Coming up next, ${it.title}." } ?: "")
            if (!app.platform.speak(line)) app.say("Voice is not available on this device")
        }
    }
}

@Composable
internal fun MasteringCard(app: Bbm, d: LibraryData) {
    val s = d.sound
    fun set(f: (app.bbmplay.audio.SoundSettings) -> app.bbmplay.audio.SoundSettings) =
        app.library.sound { f(it.copy(on = true)) }
    ExtraCard(Icons.Rounded.Tune, "Studio Mastering",
        "Compressor, warmth, clarity and headroom tuned together like a mastering chain. It is an approximation, not a studio re-master of the recording.") {
        Choice("Master preset", listOf("Off", "Clean", "Warm", "Punchy", "Loud"), when {
            s.comp <= 0.01f && s.warmth <= 0.01f -> 0
            s.comp < 0.3f -> 1; s.warmth >= 0.5f -> 2; s.comp < 0.65f -> 3; else -> 4
        }) { i ->
            set { when (i) {
                0 -> it.copy(comp = 0f, warmth = 0f, clarity = 0f)
                1 -> it.copy(comp = 0.25f, warmth = 0.15f, clarity = 0.3f, headroom = true, even = true)
                2 -> it.copy(comp = 0.35f, warmth = 0.65f, clarity = 0.2f, headroom = true, even = true)
                3 -> it.copy(comp = 0.55f, warmth = 0.3f, clarity = 0.45f, headroom = true, even = true)
                else -> it.copy(comp = 0.8f, warmth = 0.25f, clarity = 0.5f, headroom = true, even = true)
            } }
            app.say(if (i == 0) "Studio Mastering off" else "Studio Mastering on")
        }
        Knob("Master warmth", "Soft round studio tone", s.warmth) { v -> set { it.copy(warmth = v) } }
        Knob("Master clarity", "Clean top end", s.clarity) { v -> set { it.copy(clarity = v) } }
    }
}

@Composable
internal fun EqGraphCard(app: Bbm, d: LibraryData) {
    val p = paint
    val bands = d.sound.sliders
    ExtraCard(Icons.Rounded.GraphicEq, "Pro EQ Graph",
        "Drag on the graph to shape the ten real EQ bands. How it sounds still depends on your speaker or headphones.") {
        Canvas(Modifier.fillMaxWidth().height(150.dp)
            .pointerInput(bands) {
                fun apply(pos: Offset) {
                    val i = (pos.x / size.width * 10).toInt().coerceIn(0, 9)
                    val db = ((0.5f - pos.y / size.height) * 24f).coerceIn(-12f, 12f)
                    app.library.sound { s -> s.copy(on = true, sliders = s.sliders.mapIndexed { j, v -> if (j == i) db else v }) }
                }
                detectTapGestures { apply(it) }
            }
            .pointerInput(bands) {
                detectDragGestures { change, _ ->
                    val i = (change.position.x / size.width * 10).toInt().coerceIn(0, 9)
                    val db = ((0.5f - change.position.y / size.height) * 24f).coerceIn(-12f, 12f)
                    app.library.sound { s -> s.copy(on = true, sliders = s.sliders.mapIndexed { j, v -> if (j == i) db else v }) }
                }
            }) {
            val w = size.width; val h = size.height
            drawLine(p.soft, Offset(0f, h / 2), Offset(w, h / 2), strokeWidth = 1.5f)
            val path = Path()
            bands.forEachIndexed { i, db ->
                val x = w * (i + 0.5f) / 10f
                val y = h * (0.5f - db / 24f)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(p.accent, radius = 7f, center = Offset(x, y))
            }
            drawPath(path, p.accent, style = Stroke(width = 4f, cap = StrokeCap.Round))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("Flat", big = true, modifier = Modifier.weight(1f)) {
                app.library.sound { it.copy(on = true, sliders = List(10) { 0f }) }; app.say("EQ flat")
            }
            Pill("V shape", big = true, modifier = Modifier.weight(1f)) {
                app.library.sound { it.copy(on = true, sliders = listOf(6f, 5f, 3f, 1f, -2f, -2f, 1f, 3f, 5f, 6f)) }
                app.say("V shape EQ on")
            }
        }
    }
}

@Composable
internal fun MoodRoomCard(app: Bbm, d: LibraryData) {
    var mood by remember { mutableStateOf(2) }
    val hist by app.library.history.collectAsState()
    ExtraCard(Icons.Rounded.NightsStay, "Mood Room",
        "Pick a mood: the room sound (reverb, width) and the song set follow it. Mood is guessed from song words and your taste, not read from your mind.") {
        Choice("Mood", MoodWords.map { it.first }, mood) { mood = it }
        Spacer(Modifier.height(8.dp))
        Pill("Enter Mood Room", Icons.Rounded.PlayArrow, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
            app.library.sound { s -> s.copy(on = true, reverb = when (mood) { 0, 3 -> 1; 1, 4 -> 2; else -> 0 },
                room = when (mood) { 0, 3 -> 0.45f; 1, 4 -> 0.3f; else -> 0.2f },
                width = when (mood) { 0, 3 -> 0.6f; else -> 0.35f }) }
            val plays = hist.groupingBy { it.i }.eachCount()
            val liked = d.liked.map { it.id }.toHashSet()
            val pool = tastePool(app, d).sortedByDescending { moodScore(it, mood, plays, liked) }.take(40)
            if (pool.isEmpty()) { app.say("Play some songs first and the Mood Room will learn"); return@Pill }
            app.player.play(pool, 0, "Mood Room: ${MoodWords[mood].first}")
            app.say("Mood Room: ${MoodWords[mood].first}")
        }
    }
}

@Composable
internal fun CarModeCard(app: Bbm) {
    val options = app.platform as? CarOptions
    val st by app.player.state.collectAsState()
    val q by app.player.queue.collectAsState()
    ExtraCard(Icons.Rounded.DirectionsCar, "Car Mode Pro",
        "Big controls for the car, plus manual car audio mode. It is still the phone screen, so set it up before driving.") {
        if (options != null) Toggle("Manual car mode", "Car audio profile without Bluetooth detection", options.manualCar) {
            options.useManualCar(!options.manualCar)
        }
        T(q.current?.let { "${it.title} — ${it.artist}" } ?: "Nothing playing", Type.small, color = paint.soft, lines = 1)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("Previous", Icons.Rounded.SkipPrevious, big = true, modifier = Modifier.weight(1f)) { app.player.previous() }
            Pill(if (st.playing) "Pause" else "Play", if (st.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                filled = true, big = true, modifier = Modifier.weight(1f)) { app.player.toggle() }
            Pill("Next", Icons.Rounded.SkipNext, big = true, modifier = Modifier.weight(1f)) { app.player.next() }
        }
        Spacer(Modifier.height(8.dp))
        Pill("Like this song", Icons.Rounded.Favorite, big = true, modifier = Modifier.fillMaxWidth()) {
            q.current?.let { app.like(it); app.say("Liked") } ?: app.say("Play a song first")
        }
    }
}

@Composable
internal fun VoiceRequestCard(app: Bbm) {
    val scope = rememberCoroutineScope()
    ExtraCard(Icons.Rounded.Mic, "Voice Request",
        "Say a song or artist name and R Beat searches and plays it. Needs microphone permission and internet for the search.") {
        Pill("Say a song name", Icons.Rounded.Mic, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
            if (!app.platform.hasVoice) { app.say("This device has no speech recognition"); return@Pill }
            app.platform.listen { words ->
                if (words.isBlank()) return@listen
                app.say("Looking for $words")
                scope.launch {
                    val hit = runCatching {
                        YtMusic.search(words, SearchKind.Songs).entries.filterIsInstance<Song>().firstOrNull()
                    }.getOrNull()
                    if (hit != null) app.player.playRadio(hit.track, "Voice: $words")
                    else app.say("No song found for $words")
                }
            }
        }
    }
}
