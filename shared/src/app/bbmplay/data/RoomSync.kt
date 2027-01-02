package app.bbmplay.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Listen Together live sync over HTTPS long-polling on port 443.
 * The previous MQTT-over-WebSocket broker used a non-standard port
 * (8884) which many mobile networks block, so rooms stayed on
 * "connecting" forever. This relay works on ordinary HTTPS.
 * Anyone who knows the room code can read it, so only song
 * titles/chat are sent.
 */
object RoomSync {
    data class Msg(val kind: String, val body: String, val from: String)
    private val _msgs = MutableStateFlow<List<Msg>>(emptyList())
    val msgs: StateFlow<List<Msg>> = _msgs
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected
    private val _peers = MutableStateFlow(0)
    val peers: StateFlow<Int> = _peers

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .build()
    @Volatile private var channel = ""
    @Volatile private var running = false
    private var pollCall: Call? = null
    var me: String = "rb" + (100000..999999).random()
        private set
    private val seenPeers = mutableSetOf<String>()

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    fun send(kind: String, body: String) {
        val ch = channel; if (ch.isEmpty()) return
        val payload = "\"" + "$kind|$me|$body".replace("\\", "\\\\").replace("\"", "\\\"") + "\""
        val url = "https://ps.pndsn.com/publish/demo/demo/0/$ch/0/${enc(payload)}"
        client.newCall(Request.Builder().url(url).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) { response.close() }
        })
    }

    fun join(code: String) {
        leave()
        me = "rb" + (100000..999999).random()
        channel = "rbeat-room-" + code.uppercase().replace(Regex("[^A-Z0-9-]"), "")
        seenPeers.clear(); _peers.value = 0; _msgs.value = emptyList()
        running = true
        val ch = channel
        thread(isDaemon = true, name = "room-sync") {
            var tt = "0"
            var failures = 0
            while (running && channel == ch) {
                try {
                    val req = Request.Builder()
                        .url("https://ps.pndsn.com/subscribe/demo/$ch/0/$tt")
                        .build()
                    val call = client.newCall(req); pollCall = call
                    call.execute().use { resp ->
                        val text = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful || text.isEmpty()) throw IOException("relay ${resp.code}")
                        failures = 0
                        if (!_connected.value) { _connected.value = true; send("hello", "") }
                        // [["msg",...],"timetoken"]
                        val newTt = Regex("\"(\\d{10,})\"\\s*]").find(text)?.groupValues?.get(1)
                        if (newTt != null) tt = newTt
                        val inner = text.substringBeforeLast(",\"")
                        for (m in Regex("\"((?:[^\"\\\\]|\\\\.)*)\"").findAll(inner)) {
                            val payload = m.groupValues[1]
                                .replace("\\\"", "\"").replace("\\\\", "\\")
                                .replace("\\/", "/")
                            val parts = payload.split("|", limit = 3)
                            if (parts.size == 3 && parts[1] != me && parts[1].startsWith("rb")) {
                                if (seenPeers.add(parts[1])) _peers.value = seenPeers.size
                                _msgs.value = (_msgs.value + Msg(parts[0], parts[2], parts[1])).takeLast(80)
                                if (parts[0] == "hello") send("here", "")
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (!running || channel != ch) break
                    failures++
                    if (failures >= 3) _connected.value = false
                    Thread.sleep(minOf(2000L * failures, 10000L))
                }
            }
        }
    }

    fun leave() {
        running = false
        runCatching { pollCall?.cancel() }
        pollCall = null; channel = ""
        _connected.value = false; _peers.value = 0; seenPeers.clear()
    }
}
