package app.bbmplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bbmplay.*

/**
 * Listen Together: a room code, the queue everyone would hear, and who is in.
 * The room server is NOT CONFIGURED yet, so no live sync with another phone is
 * claimed here: the code, the queue view and sharing work on this device, and
 * the same code becomes the live room once a server is connected.
 */
@Composable
fun RoomView() {
    val app = LocalApp.current; val p = paint
    val q by app.player.queue.collectAsState()
    var code by rememberSaveable { mutableStateOf("") }
    var hosting by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf<String?>(null) }
    val card = RoundedCornerShape(28.dp)
    fun newCode(): String {
        val chars = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        return "RB-" + (1..6).map { chars.random() }.joinToString("")
    }
    fun join() {
        val c = typed.trim().uppercase().let { if (it.startsWith("RB-")) it else "RB-$it" }
        if (c.length == 9 && c.drop(3).all { it.isLetterOrDigit() }) {
            code = c; hosting = false
            note = "Room $c joined on this phone. Live sync is waiting for the room server (NOT CONFIGURED), so a friend's phone will not follow yet."
        } else note = "That code does not look right. A room code looks like this: RB-ABC123"
    }
    Rows(Modifier.fillMaxSize(), contentPadding = pads(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { PageTop("Listen Together", sub = "One shared queue with a friend") }
        item {
            Column(Modifier.padding(horizontal = side()).fillMaxWidth().clip(card)
                .background(Brush.linearGradient(listOf(p.accent.copy(0.20f), p.accent.copy(0.05f), Color.Transparent)))
                .border(1.dp, Brush.linearGradient(listOf(p.accent.copy(0.45f), p.accent.copy(0.10f))), card)
                .padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(p.accent, p.accent.copy(0.55f)))).padding(11.dp)) {
                        Ic(Icons.Rounded.Groups, 26.dp, Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        T(if (code.isEmpty()) "Create or join a room" else "Room $code", Type.head)
                        T(when { code.isEmpty() -> "Create a code, send it to a friend, watch the queue together"
                                 hosting -> "You are the host • Send the code to a friend"
                                 else -> "You are in this room" }, Type.small, color = p.soft, lines = 2)
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (code.isEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Pill("Create room", Icons.Rounded.Add, filled = true, big = true, modifier = Modifier.weight(1f)) {
                            code = newCode(); hosting = true
                            note = "Room created. Share the code. It will work for live sync once the server is connected."
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Field(typed, "Room code, for example RB-ABC123", Modifier.fillMaxWidth(), icon = Icons.Rounded.Groups, onDone = { join() }) { typed = it.uppercase().take(9) }
                    Spacer(Modifier.height(10.dp))
                    Pill("Join room", big = true, modifier = Modifier.fillMaxWidth()) { join() }
                } else {
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.accent.copy(0.12f))
                        .border(1.dp, p.accent.copy(0.35f), RoundedCornerShape(20.dp)).padding(vertical = 14.dp),
                        contentAlignment = androidx.compose.ui.Alignment.Center) {
                        T(code, Type.hero.copy(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp), color = p.accent)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Pill("Copy code", big = true, modifier = Modifier.weight(1f)) { app.platform.copy(code); app.say("Room code copied") }
                        Pill("Share", Icons.Rounded.IosShare, filled = true, big = true, modifier = Modifier.weight(1f)) {
                            app.platform.share("R Beat room", "Join my R Beat Listen Together room!\nRoom code: $code\nOpen the app, tap Listen Together on Home, and enter the code.")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Pill(if (hosting) "Close room" else "Leave room", big = true, modifier = Modifier.fillMaxWidth()) {
                        code = ""; hosting = false; typed = ""; note = null
                    }
                }
                if (note != null) { Spacer(Modifier.height(12.dp)); T(note!!, Type.small, color = p.soft, lines = 4) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = side()).fillMaxWidth().pane(card).padding(18.dp)) {
                T("Room server: NOT CONFIGURED", Type.item.copy(fontWeight = FontWeight.Bold), color = p.accent)
                Spacer(Modifier.height(6.dp))
                T("No room server is connected yet, so the queue will not sync live with another phone. Nothing here is faked. Creating a code, viewing the queue and sharing the code all work on this phone. This screen will sync live once a server is connected.", Type.small, color = p.soft, lines = 6)
            }
        }
        item {
            Column(Modifier.padding(horizontal = side()).fillMaxWidth().pane(card).padding(18.dp)) {
                T("Who is in the room", Type.head); Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(p.accent, p.accent.copy(0.55f)))).padding(9.dp)) {
                        Ic(Icons.Rounded.Person, 22.dp, Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        T("You", Type.item)
                        T(if (code.isEmpty()) "You become the host when the room is created" else if (hosting) "Host • Queue from your phone" else "Guest", Type.small, color = p.soft)
                    }
                }
                Spacer(Modifier.height(8.dp))
                T(if (code.isEmpty()) "A friend joins with the code. It will show live once the server is connected." else "Waiting for a friend to join. The server is NOT CONFIGURED, so nobody else will appear live here yet.", Type.small, color = p.soft, lines = 3)
            }
        }
        item {
            var chat by rememberSaveable { mutableStateOf(listOf<String>()) }
            var draft by rememberSaveable { mutableStateOf("") }
            fun send(text: String) {
                val t = text.trim(); if (t.isEmpty()) return
                chat = (chat + t).takeLast(50); draft = ""
            }
            Column(Modifier.padding(horizontal = side()).fillMaxWidth().pane(card).padding(18.dp)) {
                T("Room chat", Type.head)
                Spacer(Modifier.height(4.dp))
                T("Chat is on this phone only for now. The room server is NOT CONFIGURED, so messages will not reach a friend's phone live. No fake delivery is shown.", Type.small, color = p.soft, lines = 3)
                Spacer(Modifier.height(12.dp))
                if (chat.isEmpty()) T("No messages yet. Write the first message or send a reaction below.", Type.small, color = p.soft, lines = 2)
                else chat.forEach { m ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.End) {
                        Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(p.accent.copy(0.30f), p.accent.copy(0.16f)))).padding(horizontal = 14.dp, vertical = 9.dp)) {
                            T(m, Type.item, lines = 4)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Fire", "Love it", "Next please", "Repeat").forEach { r ->
                        Pill(r, big = false, modifier = Modifier.weight(1f)) { send(r) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Field(draft, "Write a message in the room", Modifier.fillMaxWidth(), icon = Icons.Rounded.Groups, onDone = { send(draft) }) { draft = it.take(200) }
                Spacer(Modifier.height(10.dp))
                Pill("Send", filled = true, big = true, modifier = Modifier.fillMaxWidth()) { send(draft) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = side())) {
                T("Room queue", Type.head)
                T("What is playing now and what comes next. Everyone in the room sees this.", Type.small, color = p.soft, lines = 2)
            }
        }
        val now = q.current
        if (now == null) item {
            Column(Modifier.padding(horizontal = side()).fillMaxWidth().pane(card).padding(18.dp)) {
                T("Nothing is playing right now", Type.item)
                T("Play a song and it will appear in the room queue here.", Type.small, color = p.soft, lines = 2)
            }
        } else {
            item { SongRow(now, sub = "Now playing • ${now.artist}") { app.nav.show() } }
            items(q.upNext.take(30), key = { it.id }, contentType = { "song" }) { t -> Box(Modifier.animateItem()) { SongRow(t) { val i = q.tracks.indexOf(t); if (i >= 0) app.player.play(q.tracks, i, "Listen Together") } } }
        }
    }
}
