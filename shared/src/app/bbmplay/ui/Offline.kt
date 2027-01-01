package app.bbmplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bbmplay.Form
import app.bbmplay.data.Track

/**
 * Home without internet: the songs already on this device come to the top by
 * themselves — cover banner, Play/Shuffle and the whole offline list (device
 * files plus R Beat downloads). When validated internet returns, the online
 * Home takes over again; playback is never touched by the switch.
 */
@Composable
fun OfflineHome() {
    val app = LocalApp.current
    val d by app.library.data.collectAsState()
    val p = paint
    val form = LocalForm.current
    val st = rememberLazyListState()

    // Read the device songs once per offline visit, off the main thread, and
    // never pop the permission dialog by itself — the card below asks first.
    LaunchedEffect(Unit) { app.readOwn(ask = false) }

    val device = app.own
    val songs = remember(device, d.downloads) {
        val own = device.orEmpty()
        val seen = own.mapTo(HashSet()) { it.title.trim().lowercase() + "|" + it.artist.trim().lowercase() }
        val kept = d.downloads.values.sortedByDescending { it.at }.map { it.track }
            .filter { (it.title.trim().lowercase() + "|" + it.artist.trim().lowercase()) !in seen }
        own + kept
    }
    val hero = remember(songs) {
        songs.firstOrNull { it.art?.startsWith("content:") == true } ?: songs.firstOrNull { it.art != null } ?: songs.firstOrNull()
    }
    val queue by app.player.queue.collectAsState()

    Rows(Modifier.fillMaxSize(), st, pads(), verticalArrangement = Arrangement.spacedBy(if (LocalLow.current) 14.dp else 20.dp)) {
        item("offline-chip") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = side()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.clip(CircleShape).background(p.high.part(0.9f)).border(1.dp, p.line, CircleShape)
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Ic(Icons.Rounded.CloudOff, 17.dp, p.accent)
                    Spacer(Modifier.width(7.dp))
                    T("You're offline", Type.item.copy(fontSize = 13.5.sp))
                }
                Spacer(Modifier.weight(1f))
                Pill("Online Home") { app.showOnlineAnyway = true }
            }
        }

        if (hero != null) item("offline-hero") {
            val shape = RoundedCornerShape(26.dp)
            Box(
                Modifier.padding(horizontal = side()).fillMaxWidth()
                    .height(if (form == Form.Phone) 196.dp else 230.dp)
                    .raisedCard(shape).clip(shape)
                    .tap(shape, label = "Play " + hero.title) {
                        app.player.play(songs, songs.indexOf(hero).coerceAtLeast(0), "Offline • On this device")
                    },
            ) {
                // The cover itself, blurred wide behind a clear copy of it.
                Art(
                    hero.art,
                    Modifier.fillMaxSize().graphicsLayer { scaleX = 1.18f; scaleY = 1.18f }.blur(28.dp),
                    RoundedCornerShape(0.dp), 720,
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(0.18f), Color.Black.copy(0.55f), Color.Black.copy(0.86f)),
                        ),
                    ),
                )
                Column(Modifier.fillMaxSize().padding(18.dp)) {
                    T("OFFLINE • ON THIS DEVICE", Type.tag, color = Color.White.copy(0.85f))
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Art(hero.art, Modifier.size(76.dp).border(1.dp, Color.White.copy(0.35f), RoundedCornerShape(16.dp)), RoundedCornerShape(16.dp), 320)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            T(hero.title, Type.head.copy(fontSize = 20.sp, lineHeight = 24.sp), color = Color.White, lines = 2)
                            val sub = listOf(hero.artist, if (songs.size == 1) "1 song" else "${songs.size} songs")
                                .filter { it.isNotBlank() }.joinToString(" • ")
                            T(sub, Type.small, color = Color.White.copy(0.86f))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Pill("Play", Icons.Rounded.PlayArrow, filled = true, big = true) {
                            app.player.play(songs, 0, "Offline • On this device")
                        }
                        Pill("Shuffle", Icons.Rounded.Shuffle, big = true) {
                            app.player.play(songs, 0, "Offline • On this device", shuffle = true)
                        }
                    }
                }
            }
        }

        if (queue.current != null) item("offline-continue") { ContinueCard() }

        when {
            device == null && !app.ownDenied -> item("offline-loading") { Busy() }
            app.ownDenied && songs.isEmpty() -> item("offline-permission") {
                Column(
                    Modifier.padding(horizontal = side()).fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp)).background(p.panel.part(if (p.dark) 0.72f else 0.92f))
                        .border(1.dp, p.line, RoundedCornerShape(24.dp)).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(72.dp).clip(CircleShape).background(p.high), contentAlignment = Alignment.Center) {
                        Ic(Icons.Rounded.Folder, 34.dp, p.accent)
                    }
                    Spacer(Modifier.height(14.dp))
                    T("Songs on this device will appear here", Type.head, lines = 2)
                    Spacer(Modifier.height(6.dp))
                    T(
                        "You are offline. Audio permission is needed to show songs stored on this phone on Home. Allow it once and they will appear automatically every time.",
                        Type.body, color = p.soft, lines = 4,
                    )
                    Spacer(Modifier.height(16.dp))
                    Pill("Allow access", Icons.Rounded.LibraryMusic, filled = true, big = true) { app.readOwn() }
                    Spacer(Modifier.height(10.dp))
                    T(
                        "If no dialog appears, allow Audio in Settings > Apps > R Beat > Permissions.",
                        Type.small, color = p.faint, lines = 3,
                    )
                }
            }
            songs.isEmpty() -> item("offline-empty") {
                Sorry(
                    "No songs were found on this device. Download songs when you are back online and they will be available offline here.",
                    Icons.Rounded.MusicOff, null,
                )
            }
            else -> {
                item("offline-heading") { Heading("On this device", "OFFLINE") }
                items(songs.size, key = { "off-${songs[it].id}" }, contentType = { "song" }) { i ->
                    val t: Track = songs[i]
                    val sub = listOf(t.artist, if (t.seconds > 0) time(t.seconds * 1000L) else "")
                        .filter { it.isNotBlank() }.joinToString(" • ")
                    SongRow(t, sub = sub.ifBlank { null }) {
                        app.player.play(songs, i, "Offline • On this device")
                    }
                }
            }
        }
    }
}
