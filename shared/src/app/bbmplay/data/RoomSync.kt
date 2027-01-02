package app.bbmplay.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * Listen Together live sync over a free public MQTT broker (HiveMQ public
 * broker, no account, no key). Host publishes playback state + chat on
 * rbeat/room/<code>; guests subscribe and follow. Public broker: anyone who
 * knows the room code can read it, so only song titles/chat are sent.
 */
object RoomSync {
    data class Msg(val kind: String, val body: String, val from: String)
    private val _msgs = MutableStateFlow<List<Msg>>(emptyList())
    val msgs: StateFlow<List<Msg>> = _msgs
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected
    private val _peers = MutableStateFlow(0)
    val peers: StateFlow<Int> = _peers

    private var ws: WebSocket? = null
    private var topic = ""
    var me: String = "rb" + (100000..999999).random()
        private set
    private val seenPeers = mutableSetOf<String>()

    private fun encLen(n: Int, out: ByteArrayOutputStream) {
        var x = n
        do { var b = x % 128; x /= 128; if (x > 0) b = b or 0x80; out.write(b) } while (x > 0)
    }
    private fun packet(type: Int, payload: ByteArray): ByteString {
        val out = ByteArrayOutputStream(); out.write(type); encLen(payload.size, out); out.write(payload)
        return out.toByteArray().toByteString()
    }
    private fun str(s: String): ByteArray {
        val b = s.toByteArray(Charsets.UTF_8)
        return byteArrayOf((b.size shr 8).toByte(), b.size.toByte()) + b
    }
    private fun publish(payload: String) {
        if (topic.isEmpty()) return
        ws?.send(packet(0x30, str(topic) + payload.toByteArray(Charsets.UTF_8)))
    }
    fun send(kind: String, body: String) = publish("$kind|$me|$body")

    fun join(code: String) {
        leave()
        topic = "rbeat/room/" + code.uppercase()
        seenPeers.clear(); _peers.value = 0; _msgs.value = emptyList()
        val client = OkHttpClient.Builder().pingInterval(25, TimeUnit.SECONDS).build()
        val req = Request.Builder().url("wss://broker.hivemq.com:8884/mqtt")
            .header("Sec-WebSocket-Protocol", "mqtt").build()
        ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                // MQTT CONNECT: protocol MQTT 3.1.1, clean session, keepalive 60s
                val vh = str("MQTT") + byteArrayOf(4, 0x02, 0, 60)
                webSocket.send(packet(0x10, vh + str(me)))
                // SUBSCRIBE packet id 1, QoS 0
                webSocket.send(packet(0x82, byteArrayOf(0, 1) + str(topic) + byteArrayOf(0)))
                _connected.value = true
                send("hello", "")
            }
            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val b = bytes.toByteArray()
                var i = 0
                while (i < b.size) {
                    val type = b[i].toInt() and 0xF0; i++
                    var len = 0; var shift = 0
                    while (i < b.size) { val d = b[i].toInt() and 0xFF; i++; len = len or ((d and 0x7F) shl shift); shift += 7; if (d and 0x80 == 0) break }
                    if (i + len > b.size) break
                    if (type == 0x30 && len > 2) {
                        val tl = ((b[i].toInt() and 0xFF) shl 8) or (b[i + 1].toInt() and 0xFF)
                        val payload = String(b, i + 2 + tl, len - 2 - tl, Charsets.UTF_8)
                        val parts = payload.split("|", limit = 3)
                        if (parts.size == 3 && parts[1] != me) {
                            if (seenPeers.add(parts[1])) _peers.value = seenPeers.size
                            _msgs.value = (_msgs.value + Msg(parts[0], parts[2], parts[1])).takeLast(80)
                            if (parts[0] == "hello") send("here", "")
                        }
                    }
                    i += len
                }
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { _connected.value = false }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) { _connected.value = false }
        })
    }

    fun leave() {
        runCatching { ws?.close(1000, "bye") }
        ws = null; topic = ""; _connected.value = false; _peers.value = 0; seenPeers.clear()
    }
}
