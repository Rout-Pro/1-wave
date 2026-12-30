package app.bbmplay.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
        } else note = "Code sahi nahi lag raha. Room code aisa hota hai: RB-ABC123"
    }
    Rows(Modifier.fillMaxSize(), contentPadding = pads(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { PageTop("Listen Together", sub = "Dost ke saath ek hi queue") }
        item {
            Column(Modifier.padding(horizontal = side()).fillMaxWidth().pane(card).padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ic(Icons.Rounded.Groups, 26.dp, p.accent); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        T(if (code.isEmpty()) "Room banao ya join karo" else "Room $code", Type.head)
                        T(when { code.isEmpty() -> "Ek code banao, dost ko bhejo, queue saath dekho"
                                 hosting -> "Tum host ho • code dost ko bhejo"
                                 else -> "Tum is room me ho" }, Type.small, color = p.soft, lines = 2)
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (code.isEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Pill("Create room", Icons.Rounded.Add, filled = true, big = true, modifier = Modifier.weight(1f)) {
                            code = newCode(); hosting = true
                            note = "Room ban gaya. Code share karo — live sync server lagne par yehi code kaam karega."
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Field(typed, "Room code, jaise RB-ABC123", Modifier.fillMaxWidth(), icon = Icons.Rounded.Groups, onDone = { join() }) { typed = it.uppercase().take(9) }
                    Spacer(Modifier.height(10.dp))
                    Pill("Join room", big = true, modifier = Modifier.fillMaxWidth()) { join() }
                } else {
                    T(code, Type.hero.copy(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold), color = p.accent)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Pill("Copy code", big = true, modifier = Modifier.weight(1f)) { app.platform.copy(code); app.say("Room code copied") }
                        Pill("Share", Icons.Rounded.IosShare, filled = true, big = true, modifier = Modifier.weight(1f)) {
                            app.platform.share("R Beat room", "Mere R Beat Listen Together room me aao!\nRoom code: $code\nApp kholo, Home par Listen Together, code daalo.")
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
                T("Abhi koi room server connected nahi hai, isliye dusre phone se live queue sync nahi hoga — ye fake nahi dikhaya jayega. Code banana, queue dekhna aur code share karna yahin pura kaam karta hai. Server lagte hi yehi screen live sync karegi.", Type.small, color = p.soft, lines = 6)
            }
        }
        item {
            Column(Modifier.padding(horizontal = side()).fillMaxWidth().pane(card).padding(18.dp)) {
                T("Room me kaun hai", Type.head); Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Ic(Icons.Rounded.Person, 24.dp, p.accent); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        T("You", Type.item)
                        T(if (code.isEmpty()) "Room bante hi tum host hoge" else if (hosting) "Host • queue tumhare phone se" else "Guest", Type.small, color = p.soft)
                    }
                }
                Spacer(Modifier.height(8.dp))
                T(if (code.isEmpty()) "Dost code daal kar join karega (server lagne ke baad live dikhega)." else "Dost ke join ka wait ho raha hai — server NOT CONFIGURED hai, isliye abhi koi aur yahan live nahi dikhega.", Type.small, color = p.soft, lines = 3)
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
                T("Chat abhi sirf is phone par hai — room server NOT CONFIGURED hai, isliye message dost ke phone tak live nahi jayega. Fake delivery nahi dikhayi jayegi.", Type.small, color = p.soft, lines = 3)
                Spacer(Modifier.height(12.dp))
                if (chat.isEmpty()) T("Abhi koi message nahi. Pehla message likho ya neeche se reaction bhejo.", Type.small, color = p.soft, lines = 2)
                else chat.forEach { m ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.End) {
                        Box(Modifier.clip(RoundedCornerShape(18.dp)).background(p.accent.copy(0.18f)).padding(horizontal = 14.dp, vertical = 9.dp)) {
                            T(m, Type.item, lines = 4)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("🔥 Fire!", "❤️ Love it", "⏭️ Next please", "🔁 Repeat").forEach { r ->
                        Pill(r, big = false, modifier = Modifier.weight(1f)) { send(r) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Field(draft, "Room me message likho", Modifier.fillMaxWidth(), icon = Icons.Rounded.Groups, onDone = { send(draft) }) { draft = it.take(200) }
                Spacer(Modifier.height(10.dp))
                Pill("Bhejo", filled = true, big = true, modifier = Modifier.fillMaxWidth()) { send(draft) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = side())) {
                T("Room queue", Type.head)
                T("Jo ab chal raha hai aur uske baad kya aayega — room me sabko yehi dikhega.", Type.small, color = p.soft, lines = 2)
            }
        }
        val now = q.current
        if (now == null) item {
            Column(Modifier.padding(horizontal = side()).fillMaxWidth().pane(card).padding(18.dp)) {
                T("Abhi kuch nahi chal raha", Type.item)
                T("Koi gaana chalao, phir yahan room queue me dikhega.", Type.small, color = p.soft, lines = 2)
            }
        } else {
            item { SongRow(now, sub = "Now playing • ${now.artist}") { app.nav.show() } }
            items(q.upNext.take(30), key = { it.id }, contentType = { "song" }) { t -> SongRow(t) { val i = q.tracks.indexOf(t); if (i >= 0) app.player.play(q.tracks, i, "Listen Together") } }
        }
    }
}
