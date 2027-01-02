package app.bbmplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bbmplay.*
import app.bbmplay.audio.*
import app.bbmplay.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Premium features, each in its proper Settings section (no single Extras page). Every card drives the real engine that
 * already lives in the app (DSP in Sound.kt, player queue, library history) —
 * nothing here is a dummy switch, and every card says its honest limit on its face.
 * Live Lyrics Island is deliberately NOT here (owner excluded it).
 */
internal val MoodWords = listOf(
    "Party" to listOf("party", "dance", "dj", "remix", "club", "beat", "bass", "dhol", "bhangra", "nach", "disco", "edm"),
    "Romantic" to listOf("love", "ishq", "pyaar", "pyar", "dil", "romantic", "mohabbat", "sanam", "tere", "meri", "jaan", "heart"),
    "Chill" to listOf("chill", "lofi", "lo-fi", "slow", "acoustic", "unplugged", "calm", "relax", "soft", "piano"),
    "Workout" to listOf("workout", "gym", "power", "energy", "run", "beast", "hard", "rage", "phonk", "trap"),
    "Sad" to listOf("sad", "dard", "bewafa", "judai", "alone", "broken", "rona", "tanhai", "gham", "miss"),
    "Focus" to listOf("focus", "study", "instrumental", "piano", "flute", "meditation", "ambient", "classical", "raga"),
)

internal fun moodScore(t: Track, mood: Int, plays: Map<String, Int>, likedIds: Set<String>): Int {
    val hay = (t.title + " " + t.artist).lowercase()
    val hits = MoodWords[mood].second.count { hay.contains(it) }
    return hits * 12 + (plays[t.id] ?: 0) * 2 + if (t.id in likedIds) 5 else 0
}


/** Every tool/customize feature: its own icon in Settings and its own page when opened. */
internal class ToolDef(val id: String, val section: String, val title: String, val icon: ImageVector, val about: String)
internal val ToolDefs = listOf(
    ToolDef("spatial", "Sound", "3D Spatial Pro", Icons.Rounded.Sensors, "Position, orbit and rooms"),
    ToolDef("studio", "Sound", "Pro Studio", Icons.Rounded.Tune, "EQ, pitch and tempo"),
    ToolDef("eqgraph", "Sound", "Pro EQ Graph", Icons.Rounded.GraphicEq, "Drag the curve"),
    ToolDef("mastering", "Sound", "Studio Mastering", Icons.Rounded.AutoFixHigh, "Clean, warm, punchy"),
    ToolDef("crossfade", "Sound", "Smart Crossfade Pro", Icons.Rounded.SwapHoriz, "Beat-match transitions"),
    ToolDef("gapless", "Sound", "Gapless Playback", Icons.Rounded.AllInclusive, "No gap between songs"),
    ToolDef("bass", "Sound", "Bass Boost Pro", Icons.Rounded.Speaker, "Low-end power"),
    ToolDef("headphone", "Sound", "Headphone Tuning", Icons.Rounded.Headphones, "Output profiles"),
    ToolDef("concert", "Sound", "Concert Live", Icons.Rounded.Stadium, "Hall and crowd"),
    ToolDef("aidj", "Player", "AI DJ Pro", Icons.Rounded.Album, "A set from your taste"),
    ToolDef("djvoice", "Player", "AI DJ Voice", Icons.Rounded.Mic, "Spoken intros"),
    ToolDef("karaoke", "Player", "Lyrics Karaoke", Icons.Rounded.Lyrics, "Sing along, glowing words"),
    ToolDef("visualizer", "Player", "Visualizer Pro", Icons.Rounded.GraphicEq, "Bars, wave and ring"),
    ToolDef("gesture", "Player", "Gesture Player", Icons.Rounded.Speed, "Double-tap seek"),
    ToolDef("albumtheme", "Player", "Album Art Theme", Icons.Rounded.Contrast, "Colours from the cover"),
    ToolDef("moodroom", "Player", "Mood Room", Icons.Rounded.NightsStay, "Mood sound and songs"),
    ToolDef("voice", "Player", "Voice Request", Icons.Rounded.RecordVoiceOver, "Say a song name"),
    ToolDef("offlinepl", "Music", "Offline AI Playlist", Icons.Rounded.DownloadForOffline, "Mood without internet"),
    ToolDef("smartshuffle", "Music", "Smart Shuffle Pro", Icons.Rounded.Shuffle, "Shuffle that learns"),
    ToolDef("smartqueue", "Music", "Smart Queue", Icons.AutoMirrored.Rounded.QueueMusic, "Queue that fills itself"),
    ToolDef("cover", "Music", "Playlist Cover Studio", Icons.Rounded.Album, "Make playlist art"),
    ToolDef("stats", "Music", "Listening Stats", Icons.Rounded.Insights, "Your listening in numbers"),
    ToolDef("wrapped", "Music", "Wrapped Film", Icons.Rounded.Movie, "Your history as a film"),
    ToolDef("smartdl", "Downloads", "Offline Smart Download", Icons.Rounded.DownloadForOffline, "Favourites, kept offline"),
    ToolDef("sleep", "App", "Sleep Sound Studio", Icons.Rounded.Bedtime, "Rain, ocean and timers"),
    ToolDef("widget", "App", "Widget Pro", Icons.Rounded.PictureInPictureAlt, "Home-screen player"),
    ToolDef("glass", "Look", "Glass Theme Studio", Icons.Rounded.Contrast, "Glass colour and tint"),
    ToolDef("carmode", "Car", "Car Mode Pro", Icons.Rounded.DirectionsCar, "Big driving controls"),
    ToolDef("statuscard", "Player", "Status Song Card", Icons.Rounded.IosShare, "Poster for status and story"),
    ToolDef("storylyrics", "Player", "Story Lyrics Video", Icons.Rounded.Movie, "Lyrics story preview"),
    ToolDef("playlistqr", "Music", "Playlist QR Share", Icons.Rounded.QrCode2, "QR for your playlist"),
    ToolDef("wallpaper", "Look", "Song Wallpaper Live", Icons.Rounded.Wallpaper, "Song poster wallpaper"),
    ToolDef("alarm", "App", "Smart Alarm Song", Icons.Rounded.Alarm, "Wake up to a song"),
    ToolDef("offlinelyrics", "Lyrics", "Offline Lyrics Pack", Icons.Rounded.Lyrics, "Lyrics without internet"),
)

/** Icon grid of tools for one Settings section; tapping opens that tool's own page. */
@Composable
fun ToolGrid(section: String, open: (ToolDef) -> Unit) {
    val tools = remember(section) { ToolDefs.filter { it.section == section } }
    if (tools.isEmpty()) return
    val p = paint
    Column(Modifier.padding(horizontal = side()).fillMaxWidth()) {
        T("Tools", Type.small.copy(fontWeight = FontWeight.SemiBold), Modifier.padding(start = 18.dp, bottom = 8.dp), p.soft)
        tools.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { t ->
                    val sh = RoundedCornerShape(22.dp)
                    Column(
                        Modifier.weight(1f).tap(sh, sink = 0.96f, label = t.title) { open(t) }
                            .inlineGlass(sh, 0.85f).padding(horizontal = 10.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFDB2777)))),
                            contentAlignment = Alignment.Center) { Ic(t.icon, 24.dp, Color.White) }
                        Spacer(Modifier.height(9.dp))
                        T(t.title, Type.small.copy(fontWeight = FontWeight.SemiBold), lines = 2,
                            align = androidx.compose.ui.text.style.TextAlign.Center)
                        T(t.about, Type.tag, color = p.soft, lines = 2,
                            align = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
fun FeatureCards(section: String, only: String? = null) {
    fun show(id: String) = only == null || only == id
    val app = LocalApp.current; val p = paint
    val d by app.library.data.collectAsState(); val s = d.sound
    fun set(f: (SoundSettings) -> SoundSettings) = app.library.sound { f(it.copy(on = true)) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {

        if (section == "Player" && show("aidj")) { ExtraCard(Icons.Rounded.Album, "AI DJ Pro", "The set is built from mood keywords and your taste in plays and likes. Energy is taste-based, not BPM analysis.") {
            var mood by remember { mutableStateOf(0) }
            var arc by remember { mutableStateOf(1) }
            Choice("Mood", MoodWords.map { it.first }, mood) { mood = it }
            Choice("Energy arc", listOf("Chill start", "Rise", "Peak party", "Cool down"), arc) { arc = it }
            val hist by app.library.history.collectAsState()
            val poolSize = remember(d.recent, d.liked, d.downloads, app.own) {
                (d.recent + d.liked + d.downloads.values.map { it.track } + (app.own ?: emptyList())).distinctBy { it.id }.size
            }
            T("The DJ set is built from a pool of $poolSize songs (recent + liked + downloads + device songs).", Type.small, color = p.soft, lines = 2)
            Spacer(Modifier.height(10.dp))
            Pill("Play DJ set", Icons.Rounded.PlayArrow, filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
                val plays = hist.groupingBy { it.i }.eachCount()
                val likedIds = d.liked.map { it.id }.toHashSet()
                val pool = (d.recent + d.liked + d.downloads.values.map { it.track } + (app.own ?: emptyList()))
                    .distinctBy { it.id }
                if (pool.isEmpty()) { app.say("Play some songs first and the DJ will learn your taste"); return@Pill }
                val energy = { t: Track -> (plays[t.id] ?: 0) * 2 + if (t.id in likedIds) 5 else 0 }
                val picked = pool.sortedByDescending { moodScore(it, mood, plays, likedIds) }.take(60)
                val ordered = when (arc) {
                    0 -> picked.sortedBy { energy(it) }.take(40)
                    2 -> picked.sortedByDescending { energy(it) }
                    3 -> picked.sortedByDescending { energy(it) }.let { it.take(it.size / 3) + it.drop(it.size / 3).sortedBy { t -> energy(t) } }
                    else -> picked.sortedBy { energy(it) }
                }
                set { it.copy(crossfade = if (it.crossfade == 0) 6 else it.crossfade, crossMode = 1) }
                app.player.play(ordered.take(50), 0, "AI DJ Pro • ${MoodWords[mood].first}")
                app.say("AI DJ Pro: ${MoodWords[mood].first} set, ${ordered.take(50).size} songs, beat crossfade on")
            }
        } }

        if (section == "Sound" && show("spatial")) { ExtraCard(Icons.Rounded.Sensors, "3D Spatial Pro", "Orbit, width, rooms and a manual position engine run on real DSP. Direction is an approximation and works best on headphones; a phone speaker cannot place sound in real 3D space. Head-tracking uses phone rotation, not earbud tracking.") {
            var preset by remember { mutableStateOf(0) }
            Choice("Spatial preset", listOf("Orbit 8D", "Stage", "Cinema"), preset) { i ->
                preset = i
                set { when (i) {
                    1 -> it.copy(orbit = false, width = 0.65f, room = 0.3f, reverb = 1, crossfeed = 0.25f)
                    2 -> it.copy(orbit = false, width = 0.45f, room = 0.45f, reverb = 1, bass = 0.3f, crossfeed = 0.4f)
                    else -> it.copy(orbit = true, width = 0.2f, room = if (it.room == 0f) 0.2f else it.room)
                } }
            }
            Toggle("3D orbit", "The sound orbits around your head. Best with headphones.", s.orbit) { set { it.copy(orbit = !it.orbit) } }
            Knob("Orbit speed", "How fast it orbits", s.orbitSpeed, 0.2f..2.5f, middle = 1f, step = 0.05f) { v -> set { it.copy(orbitSpeed = v, orbit = true) } }
            Knob("Orbit depth", "How far it travels", s.orbitDepth) { v -> set { it.copy(orbitDepth = v, orbit = true) } }
            Knob("Stereo width", "How wide left and right spread", s.width, -0.5f..1f, middle = 0f, step = 0.05f) { v -> set { it.copy(width = v) } }
            Knob("Crossfeed", "A little of the other side in each ear. For headphones.", s.crossfeed) { v -> set { it.copy(crossfeed = v) } }
            Choice("Room", listOf("Small room", "Large hall", "Plate"), s.reverb) { i -> set { it.copy(reverb = i, room = listOf(0.25f, 0.5f, 0.35f)[i]) } }
            var head by remember { mutableStateOf(SpatialHead.on) }
            Toggle("Head-tracking (phone rotation)", "Turn your phone and the sound leans that way. This is not earbud tracking.", head) { head = !head; app.platform.headTrack(head); if (head) set { it.copy(orbit = true) } }
            Spacer(Modifier.height(6.dp))
            T("Manual spatial position", Type.item, Modifier.padding(horizontal = 4.dp))
            T("Place the sound yourself: left or right, above or below, in front or behind, with the bass on its own direction. Drag on the pad or use the controls below. Best on headphones.", Type.small, color = p.soft, lines = 3, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
            Toggle("Spatial position engine", "Your own direction for the main sound and the bass", s.spatialOn) { set { it.copy(spatialOn = !it.spatialOn) } }
            Choice("Position preset", SpatialPresets.places.map { it.name } + "Custom (by hand)", if (s.spatialPreset >= 0) s.spatialPreset else SpatialPresets.places.size, SpatialPresets.places.getOrNull(s.spatialPreset)?.about ?: "Set every direction yourself") { i ->
                set { if (i < SpatialPresets.places.size) SpatialPresets.apply(it, i) else it.copy(spatialOn = true, spatialPreset = -1) }
            }
            var padMode by remember { mutableStateOf(0) }
            Segments(listOf("Main sound", "Bass"), padMode, Modifier.fillMaxWidth().padding(vertical = 8.dp)) { padMode = it }
            SpatialPad(
                mainX = s.spatialX, mainY = s.spatialY, bassX = s.bassX, bassY = s.bassY, bassMode = padMode == 1,
            ) { x, y ->
                set {
                    if (padMode == 1) it.copy(spatialOn = true, spatialPreset = -1, bassX = x, bassY = y)
                    else it.copy(spatialOn = true, spatialPreset = -1, spatialX = x, spatialY = y)
                }
            }
            Knob("Left - Right", "Main sound from the left ear to the right ear", s.spatialX, -1f..1f, middle = 0f, step = 0.05f) { v -> set { it.copy(spatialOn = true, spatialPreset = -1, spatialX = v) } }
            Knob("Below - Above", "Main sound from below to above your head", s.spatialY, -1f..1f, middle = 0f, step = 0.05f) { v -> set { it.copy(spatialOn = true, spatialPreset = -1, spatialY = v) } }
            Knob("Behind - Front", "Behind your head, or close in front of you", s.spatialZ, -1f..1f, middle = 0f, step = 0.05f) { v -> set { it.copy(spatialOn = true, spatialPreset = -1, spatialZ = v) } }
            Knob("Bass left - Right", "Bass on the left, in the centre, or on the right", s.bassX, -1f..1f, middle = 0f, step = 0.05f) { v -> set { it.copy(spatialOn = true, spatialPreset = -1, bassX = v) } }
            Knob("Bass below - Above", "Low corner weight, or bass lifted up", s.bassY, -1f..1f, middle = 0f, step = 0.05f) { v -> set { it.copy(spatialOn = true, spatialPreset = -1, bassY = v) } }
            Knob("Center focus", "Holds the voice in the middle and pulls the sides in", s.centerFocus) { v -> set { it.copy(spatialOn = true, spatialPreset = -1, centerFocus = v) } }
            Pill("Reset position to centre", big = false) {
                set { it.copy(spatialX = 0f, spatialY = 0f, spatialZ = 0f, bassX = 0f, bassY = 0f, centerFocus = 0f, spatialPreset = -1) }
                app.say("Spatial position is back in the centre")
            }
        } }

        if (section == "Sound" && show("studio")) { ExtraCard(Icons.Rounded.Tune, "Pro Studio", "Parametric EQ, compressor and limiter, reverb, pitch and tempo. The vocal remover is approximate, not studio stems.") {
            var preset by remember { mutableStateOf(0) }
            Choice("Studio preset", listOf("Flat", "Vocal+", "Bass+", "Bright", "Warm"), preset) { i ->
                preset = i
                set { when (i) {
                    1 -> it.copy(parametric = listOf(EqBand(BandType.Peak, 910f, 2f, 1.1f), EqBand(BandType.Peak, 3600f, 3f, 1.1f)), clarity = 0.4f, comp = 0.35f)
                    2 -> it.copy(parametric = listOf(EqBand(BandType.LowShelf, 60f, 5f, 0.9f), EqBand(BandType.Peak, 230f, 2f, 1.1f)), bass = 0.5f, comp = 0.3f)
                    3 -> it.copy(parametric = listOf(EqBand(BandType.HighShelf, 14000f, 4f, 0.8f), EqBand(BandType.Peak, 3600f, 2f, 1.1f)), clarity = 0.6f)
                    4 -> it.copy(parametric = listOf(EqBand(BandType.HighShelf, 14000f, -2f, 0.8f)), warmth = 0.6f, bass = 0.25f)
                    else -> it.copy(parametric = emptyList(), bass = 0f, clarity = 0f, warmth = 0f, comp = 0f)
                } }
            }
            val hz = listOf(60f, 230f, 910f, 3600f, 14000f)
            hz.forEachIndexed { i, f ->
                val gain = s.parametric.firstOrNull { it.hz == f }?.gain ?: 0f
                Knob("${f.roundToInt()} Hz", "5-band parametric EQ", gain, -12f..12f, middle = 0f, step = 0.5f) { v ->
                    set { it.copy(parametric = it.parametric.filterNot { b -> b.hz == f } + if (kotlin.math.abs(v) > 0.1f) listOf(EqBand(if (i == 0) BandType.LowShelf else if (i == 4) BandType.HighShelf else BandType.Peak, f, v, 1.1f)) else emptyList()) }
                }
            }
            Knob("Bass", "Low-end power", s.bass) { v -> set { it.copy(bass = v) } }
            Knob("Clarity", "High-end clarity", s.clarity) { v -> set { it.copy(clarity = v) } }
            Knob("Warmth", "Warm, rounded valve tone", s.warmth) { v -> set { it.copy(warmth = v) } }
            Knob("Compressor", "Even loudness, guarded by the limiter", s.comp) { v -> set { it.copy(comp = v) } }
            Choice("Reverb", listOf("Room", "Hall", "Plate"), s.reverb) { i -> set { it.copy(reverb = i, room = if (it.room == 0f) 0.35f else it.room) } }
            Knob("Reverb amount", "How large the room feels", s.room) { v -> set { it.copy(room = v) } }
            Knob("Pitch", "Pitch and tempo move separately", s.pitch, 0.7f..1.4f, middle = 1f, step = 0.01f) { v -> set { it.copy(pitch = v) } }
            Knob("Tempo", "Speed and pitch move separately", s.speed, 0.6f..1.6f, middle = 1f, step = 0.01f) { v -> set { it.copy(speed = v) } }
            Toggle("Vocal remover (approximate)", "Pushes the centre voice down; it will not be clean on every song", s.sing) { set { it.copy(sing = !it.sing) } }
            Pill("Studio reset", big = false) { preset = 0; set { it.copy(parametric = emptyList(), bass = 0f, clarity = 0f, warmth = 0f, comp = 0f, room = 0f, pitch = 1f, speed = 1f, sing = false) }; app.say("Pro Studio has been reset") }
        } }

        if (section == "Sound" && show("crossfade")) { ExtraCard(Icons.Rounded.GraphicEq, "Smart Crossfade Pro", "Beat-match uses a tight fade with a fast curve in the engine. It is approximate, not true beat-grid analysis.") {
            Knob("Crossfade", if (s.crossfade == 0) "Off" else "${s.crossfade} seconds", s.crossfade.toFloat(), 0f..12f, step = 1f) { v -> set { it.copy(crossfade = v.roundToInt()) } }
            Choice("Transition", listOf("Smooth", "Beat-match (approximate)"), s.crossMode) { i -> set { it.copy(crossMode = i, crossfade = if (i == 1) 4 else if (it.crossfade == 0) 6 else it.crossfade) } }
            var preset by remember { mutableStateOf(-1) }
            Choice("Crossfade preset", listOf("DJ tight (beat-match)", "Radio smooth", "Chill long", "Album gapless (off)"), preset) { i ->
                preset = i
                set { when (i) {
                    0 -> it.copy(crossMode = 1, crossfade = 3)
                    1 -> it.copy(crossMode = 0, crossfade = 6)
                    2 -> it.copy(crossMode = 0, crossfade = 10)
                    else -> it.copy(crossMode = 0, crossfade = 0)
                } }
            }
            T(if (s.crossMode == 1) "Beat-match on: the fade stays tight within 2-5 seconds with a fast curve so the beat does not break." else if (s.crossfade == 0) "Crossfade off: album tracks play without gaps, as recorded." else "Smooth on: a long, even fade. Best for calm songs.", Type.small, color = p.soft, lines = 2)
        } }

        if (section == "Music" && show("offlinepl")) { ExtraCard(Icons.Rounded.DownloadForOffline, "Offline AI Playlist", "No internet needed: downloads and device songs, ranked by mood keywords and plays. If it is empty, it says so. Nothing is faked.") {
            val hist by app.library.history.collectAsState()
            var mood by remember { mutableStateOf(2) }
            Choice("Mood (offline)", MoodWords.map { it.first }, mood) { mood = it }
            val plays = remember(hist) { hist.groupingBy { it.i }.eachCount() }
            val likedIds = remember(d.liked) { d.liked.map { it.id }.toHashSet() }
            val pool = remember(d.downloads, app.own, plays, mood) {
                (d.downloads.values.map { it.track } + (app.own ?: emptyList())).distinctBy { it.id }
                    .sortedByDescending { moodScore(it, mood, plays, likedIds) }
            }
            if (pool.isEmpty()) T("No downloads or device songs yet. Download a song and your offline playlist will be built here.", Type.small, color = p.soft, lines = 3)
            else {
                T("${pool.size} offline songs are ready, arranged for the ${MoodWords[mood].first} mood, most played first.", Type.small, color = p.soft, lines = 2)
                Spacer(Modifier.height(10.dp))
                Pill("Play offline ${MoodWords[mood].first} playlist", Icons.Rounded.PlayArrow, filled = true, big = true, modifier = Modifier.fillMaxWidth()) { app.player.play(pool.take(100), 0, "Offline AI • ${MoodWords[mood].first}") }
                Spacer(Modifier.height(8.dp))
                Pill("Shuffle offline", big = true, modifier = Modifier.fillMaxWidth()) { app.player.play(pool.shuffled().take(100), 0, "Offline Shuffle") }
            }
            if (app.own == null) { Spacer(Modifier.height(8.dp)); Pill("Scan device songs") { app.readOwn() } }
        } }

        if (section == "Sound" && show("concert")) { ExtraCard(Icons.Rounded.Stadium, "Concert Live", "Hall reverb and the crowd layer are generated on your phone, not a real concert recording. The concert finder server is NOT CONFIGURED.") {
            var venue by remember { mutableStateOf(1) }
            Choice("Venue", listOf("Club", "Stadium", "Open air"), venue) { i ->
                venue = i
                set { when (i) {
                    0 -> it.copy(reverb = 0, room = 0.3f, crowd = 0.35f, width = 0.35f, bass = 0.4f)
                    2 -> it.copy(reverb = 1, room = 0.4f, crowd = 0.45f, width = 0.7f, bass = 0.2f)
                    else -> it.copy(reverb = 1, room = 0.55f, crowd = 0.6f, width = 0.55f, bass = 0.3f)
                } }
            }
            Knob("Crowd layer", "How much crowd echo", s.crowd) { v -> set { it.copy(crowd = v) } }
            Knob("Hall size", "How large the space feels", s.room) { v -> set { it.copy(room = v, reverb = 1) } }
            Pill("Turn on concert mode", filled = true, big = true, modifier = Modifier.fillMaxWidth()) {
                set { it.copy(reverb = 1, room = if (it.room == 0f) 0.5f else it.room, crowd = if (it.crowd == 0f) 0.55f else it.crowd, width = 0.5f, bass = 0.25f) }
                app.say("Concert Live on — hall + crowd")
            }
            Spacer(Modifier.height(8.dp))
            Pill("Stop concert", big = false) { set { it.copy(crowd = 0f, room = 0f, width = 0f) } }
            Spacer(Modifier.height(8.dp))
            T("Concert finder: NOT CONFIGURED. A real list of nearby concerts needs a server and key. No fake list is shown.", Type.small, color = p.soft, lines = 3)
        } }

        if (section == "Sound" && show("headphone")) { ExtraCard(Icons.Rounded.Headphones, "Headphone Tuning", "These are output-type profiles for earbuds, headphones, Bluetooth, speaker, car and DAC, not measurements of your exact model.") {
            val profiles = listOf(
                "Earbuds" to EqCurve("Earbuds", -2f, listOf(EqBand(BandType.LowShelf, 90f, 2.5f, 0.8f), EqBand(BandType.Peak, 6500f, -2f, 1.2f))),
                "Headphones" to EqCurve("Headphones", -1.5f, listOf(EqBand(BandType.Peak, 250f, -1.5f, 1f), EqBand(BandType.HighShelf, 9000f, 2f, 0.7f))),
                "Bluetooth" to EqCurve("Bluetooth", -2f, listOf(EqBand(BandType.LowShelf, 100f, 2f, 0.8f), EqBand(BandType.Peak, 3000f, 1.5f, 1f), EqBand(BandType.HighShelf, 10000f, -1.5f, 0.7f))),
                "Speaker" to EqCurve("Speaker", -1f, listOf(EqBand(BandType.LowShelf, 110f, 3f, 0.8f), EqBand(BandType.Peak, 3200f, 1.5f, 0.9f))),
                "Car" to EqCurve("Car", -2f, listOf(EqBand(BandType.LowShelf, 80f, 4f, 0.8f), EqBand(BandType.Peak, 400f, -2f, 1f), EqBand(BandType.HighShelf, 8000f, 2.5f, 0.7f))),
                "USB DAC" to EqCurve("USB DAC", 0f, listOf(EqBand(BandType.Peak, 60f, 0.5f, 1f))),
            )
            val chosen = profiles.indexOfFirst { it.first == s.headphones?.name }
            Choice("Output profile", listOf("Off") + profiles.map { it.first }, chosen + 1) { i -> set { it.copy(headphones = if (i == 0) null else profiles[i - 1].second) } }
            Knob("Fine bass", "Your own touch above the profile", s.bass) { v -> set { it.copy(bass = v) } }
            Knob("Fine treble", "Extra clarity above the profile", s.clarity) { v -> set { it.copy(clarity = v) } }
        } }

        if (section == "App" && show("sleep")) { ExtraCard(Icons.Rounded.Bedtime, "Sleep Sound Studio", "Rain, wind, ocean and fire are generated on your phone. No files, no server. The sound fades out with the timer.") {
            var mix by remember { mutableStateOf(listOf(0f, 0f, 0f, 0f)) }
            fun apply(m: List<Float>) { mix = m; app.platform.sleepSounds(m[0], m[1], m[2], m[3]) }
            var preset by remember { mutableStateOf(0) }
            Choice("Sleep preset", listOf("My mix", "Rainy night", "Seashore", "Campfire"), preset) { i ->
                preset = i
                when (i) {
                    1 -> apply(listOf(0.8f, 0.25f, 0f, 0f))
                    2 -> apply(listOf(0f, 0.35f, 0.85f, 0f))
                    3 -> apply(listOf(0f, 0.15f, 0f, 0.85f))
                }
            }
            val names = listOf("Rain", "Wind", "Ocean", "Fire")
            names.forEachIndexed { i, name ->
                Knob(name, "", mix[i]) { v -> preset = 0; apply(mix.mapIndexed { j, x -> if (j == i) v else x }) }
            }
            var timer by remember { mutableStateOf(0) }
            var fade by remember { mutableStateOf(1) }
            var sleepJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
            Choice("Fade-out length", listOf("10 second", "20 second", "45 second", "90 second"), fade) { i ->
                fade = i
                val mins = listOf(0, 15, 30, 45, 60, 90)[timer]
                if (mins > 0) app.player.sleep(mins, listOf(10, 20, 45, 90)[i])
            }
            Choice("Sleep timer", listOf("Off", "15 min", "30 min", "45 min", "60 min", "90 min"), timer) { i ->
                timer = i; val mins = listOf(0, 15, 30, 45, 60, 90)[i]
                sleepJob?.cancel(); sleepJob = null
                if (mins > 0) {
                    app.player.sleep(mins, listOf(10, 20, 45, 90)[fade])
                    sleepJob = app.scope.launch { delay(mins * 60_000L); app.platform.sleepSounds(0f, 0f, 0f, 0f); mix = listOf(0f, 0f, 0f, 0f) }
                    app.say("Sleep timer: $mins minutes, then everything stops")
                } else app.player.sleep(null)
            }
            Spacer(Modifier.height(8.dp))
            Pill("Stop after this song", Icons.Rounded.Bedtime, big = true, modifier = Modifier.fillMaxWidth()) {
                app.player.sleepAfterSong(); app.say("Music stops when this song ends")
            }
            Spacer(Modifier.height(8.dp))
            Pill("All sleep sounds off", big = false) { sleepJob?.cancel(); sleepJob = null; timer = 0; preset = 0; app.player.sleep(null); apply(listOf(0f, 0f, 0f, 0f)) }
        } }

        if (section == "Music" && show("wrapped")) { ExtraCard(Icons.Rounded.Insights, "Wrapped Film", "A film of your real listening history. What you heard is what you see, with no made-up numbers.") {
            val hist by app.library.history.collectAsState()
            if (hist.isEmpty()) T("Your history is empty. Play some songs and your Wrapped Film will appear here.", Type.small, color = p.soft, lines = 3)
            else {
                val stats = remember(hist) {
                    val songs = hist.groupingBy { it.n }.eachCount().entries.sortedByDescending { it.value }
                    val artists = hist.groupingBy { it.a }.eachCount().entries.sortedByDescending { it.value }
                    Triple(hist.sumOf { it.s } / 60, songs, artists)
                }
                val totalMin = stats.first; val topSongs = stats.second; val topArtists = stats.third
                val slides = listOf(
                    "You played songs ${hist.size} times" to "About $totalMin minutes of music in total",
                    "${topSongs.size} different songs, ${topArtists.size} different artists" to "All of this comes from your real history",
                    "Most played" to "${topSongs.firstOrNull()?.key} — ${topSongs.firstOrNull()?.value} plays",
                    "Top 3 songs" to topSongs.take(3).mapIndexed { i, e -> "${i + 1}. ${e.key} (${e.value}x)" }.joinToString("\n"),
                    "Top artist" to "${topArtists.firstOrNull()?.key} — ${topArtists.firstOrNull()?.value} plays",
                    "R Beat Wrapped" to "Developed by Gyan • This film is made from your real history",
                )
                var at by remember { mutableStateOf(0) }
                var film by remember { mutableStateOf(false) }
                LaunchedEffect(film, at) {
                    if (film) { delay(2600); if (at < slides.lastIndex) at++ else film = false }
                }
                Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFFF59E0B))))
                    .padding(20.dp), contentAlignment = Alignment.CenterStart) {
                    Column {
                        T(slides[at].first, Type.title.copy(fontSize = 26.sp, lineHeight = 31.sp), color = Color.White, lines = 3)
                        Spacer(Modifier.height(8.dp))
                        T(slides[at].second, Type.item, color = Color.White.copy(0.88f), lines = 4)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            slides.indices.forEach { i ->
                                Box(Modifier.height(4.dp).weight(1f).clip(RoundedCornerShape(2.dp))
                                    .background(if (i <= at) Color.White else Color.White.copy(0.35f)))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill(if (film) "Stop film" else "Play film", Icons.Rounded.PlayArrow, filled = true, big = true, modifier = Modifier.weight(1f)) {
                        if (film) film = false else { at = 0; film = true }
                    }
                    Pill("Next", big = true, modifier = Modifier.weight(1f)) { film = false; at = (at + 1) % slides.size }
                }
                Spacer(Modifier.height(8.dp))
                Pill("Share Wrapped", Icons.Rounded.IosShare, big = true, modifier = Modifier.fillMaxWidth()) {
                    app.platform.share("R Beat Wrapped", "My R Beat Wrapped Film\n${hist.size} plays • $totalMin minutes of music\nTop song: ${topSongs.firstOrNull()?.key}\nTop artist: ${topArtists.firstOrNull()?.key}\n— R Beat, Developed by Gyan")
                }
            }
        } }

        if (section == "Music" && show("smartshuffle")) { SmartShuffleCard(app, d) }
        if (section == "Player" && show("karaoke")) { KaraokeCard(app) }
        if (section == "Player" && show("visualizer")) { VisualizerCard(app) }
        if (section == "Music" && show("cover")) { PlaylistCoverCard(app, d) }
        if (section == "Downloads" && show("smartdl")) { SmartDownloadCard(app, d) }
        if (section == "App" && show("widget")) { WidgetProCard(app) }
        if (section == "Player" && show("gesture")) { GesturePlayerCard(app, d) }
        if (section == "Player" && show("albumtheme")) { AlbumThemeCard(app, d) }
        if (section == "Music" && show("stats")) { ListeningStatsCard(app) }
        if (section == "Music" && show("smartqueue")) { SmartQueueCard(app, d) }
        if (section == "Sound" && show("bass")) { BassBoostCard(app, d) }
        if (section == "Sound" && show("gapless")) { GaplessCard(app, d) }
        if (section == "Player" && show("djvoice")) { DjVoiceCard(app) }
        if (section == "Sound" && show("mastering")) { MasteringCard(app, d) }
        if (section == "Sound" && show("eqgraph")) { EqGraphCard(app, d) }
        if (section == "Player" && show("moodroom")) { MoodRoomCard(app, d) }
        if (section == "Car" && show("carmode")) { CarModeCard(app) }
        if (section == "Player" && show("voice")) { VoiceRequestCard(app) }
        if (section == "Player" && show("statuscard")) { StatusSongCard(app, d) }
        if (section == "Player" && show("storylyrics")) { StoryLyricsCard(app, d) }
        if (section == "Music" && show("playlistqr")) { PlaylistQrCard(app, d) }
        if (section == "Look" && show("wallpaper")) { SongWallpaperCard(app, d) }
        if (section == "App" && show("alarm")) { SmartAlarmCard(app, d) }
        if (section == "Lyrics" && show("offlinelyrics")) { OfflineLyricsCard(app, d) }

        if (section == "Look" && show("glass")) { ExtraCard(Icons.Rounded.Contrast, "Glass Theme Studio", "Glass colour and tint are in your hands. The tint is capped so the dock pill never turns opaque; the background stays softly blurred inside it.") {
            val hues = listOf("Violet" to 0xFF8B5CF6, "Pink" to 0xFFDB2777, "Cyan" to 0xFF06B6D4, "Amber" to 0xFFF59E0B, "Green" to 0xFF10B981, "Blue" to 0xFF3B82F6, "Red" to 0xFFEF4444, "Teal" to 0xFF14B8A6, "Gold" to 0xFFD4A017)
            hues.chunked(5).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (name, c) ->
                        Box(Modifier.size(44.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(c), Color(c).copy(alpha = 0.55f))))
                            .border(if (d.settings.accent == c) 3.dp else 1.dp, if (d.settings.accent == c) Color.White else p.line, CircleShape)
                            .tap(CircleShape, label = "$name glass") { app.library.settings { it.copy(accent = c) } })
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            Pill("Back to song colours", big = false) { app.library.settings { it.copy(accent = null) } }
            Knob("Glass tint", "Higher means denser glass, lower means clearer glass. It is capped so the pill never turns opaque.", d.settings.glassTint, 0.6f..1.25f, middle = 1f, step = 0.05f) { v -> app.library.settings { it.copy(glassTint = v) } }
            Toggle("Liquid glass", "Background blur in the dock, header and sheets", d.settings.glass) { app.library.settings { it.copy(glass = !it.glass) } }
        } }
    }
}

@Composable
internal fun ExtraCard(icon: ImageVector, title: String, limit: String, content: @Composable ColumnScope.() -> Unit) {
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

/** The position pad: drag the bright dot to place the sound left/right and
 *  above/below. The other dot shows where the second band sits. The pad is
 *  inline liquid glass; it never samples the page layer it sits in. */
@Composable
internal fun SpatialPad(mainX: Float, mainY: Float, bassX: Float, bassY: Float, bassMode: Boolean, move: (Float, Float) -> Unit) {
    val p = paint
    val sh = RoundedCornerShape(24.dp)
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(220.dp).inlineGlass(sh, 0.85f)
            .pointerInput(bassMode) {
                detectTapGestures { o ->
                    move((o.x / size.width * 2f - 1f).coerceIn(-1f, 1f), (1f - o.y / size.height * 2f).coerceIn(-1f, 1f))
                }
            }
            .pointerInput(bassMode) {
                detectDragGestures { change, _ ->
                    change.consume()
                    move((change.position.x / size.width * 2f - 1f).coerceIn(-1f, 1f), (1f - change.position.y / size.height * 2f).coerceIn(-1f, 1f))
                }
            }
            .padding(14.dp)
    ) {
        val w = maxWidth; val h = maxHeight
        // Centre cross and corner guides.
        Box(Modifier.align(Alignment.Center).width(1.dp).fillMaxHeight().background(p.line))
        Box(Modifier.align(Alignment.Center).height(1.dp).fillMaxWidth().background(p.line))
        Box(Modifier.align(Alignment.Center).size(54.dp).border(1.dp, p.line, CircleShape))
        T("Above", Type.tag, Modifier.align(Alignment.TopCenter), p.faint)
        T("Below", Type.tag, Modifier.align(Alignment.BottomCenter), p.faint)
        T("Left", Type.tag, Modifier.align(Alignment.CenterStart), p.faint)
        T("Right", Type.tag, Modifier.align(Alignment.CenterEnd), p.faint)
        @Composable fun dot(x: Float, y: Float, main: Boolean, active: Boolean) {
            val size = if (active) 30.dp else 20.dp
            Box(
                Modifier.offset {
                    IntOffset(
                        ((x.coerceIn(-1f, 1f) + 1f) / 2f * (w - size).toPx()).roundToInt(),
                        ((1f - y.coerceIn(-1f, 1f)) / 2f * (h - size).toPx()).roundToInt(),
                    )
                }.size(size).clip(CircleShape)
                    .background(if (main) Brush.linearGradient(listOf(p.accent, p.glow)) else Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFDB2777))))
                    .border(if (active) 2.dp else 1.dp, Color.White.copy(if (active) 0.95f else 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (active) T(if (main) "M" else "B", Type.tag, color = Color.White) }
        }
        dot(bassX, bassY, main = false, active = bassMode)
        dot(mainX, mainY, main = true, active = !bassMode)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        T("Main: ${positionWords(mainX, mainY)}", Type.small, color = p.soft)
        T("Bass: ${positionWords(bassX, bassY)}", Type.small, color = p.soft)
    }
}

private fun positionWords(x: Float, y: Float): String {
    val side = when { x < -0.55f -> "far left"; x < -0.15f -> "left"; x > 0.55f -> "far right"; x > 0.15f -> "right"; else -> "centre" }
    val level = when { y > 0.55f -> ", above"; y > 0.15f -> ", high"; y < -0.55f -> ", below"; y < -0.15f -> ", low"; else -> "" }
    return side + level
}
