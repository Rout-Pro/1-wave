package app.bbmplay

import android.app.*
import android.app.job.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import app.bbmplay.data.Song
import app.bbmplay.data.Tile
import app.bbmplay.data.YtMusic
import kotlinx.coroutines.*
import org.json.JSONArray

/**
 * "New music is out" alerts, like the screenshot Gyan sent: a few times a day
 * (also while the app is closed) the YouTube Music new-releases shelf is
 * checked, anything not seen before is listed in one notification, and a tap
 * opens R Beat and plays the first new song. The first check only sets the
 * baseline, so an update never announces the whole shelf as new.
 */
class NewMusicLookout : JobService() {
    private var work: Job? = null
    override fun onStartJob(p: JobParameters): Boolean {
        val app = (application as BbmApplication).bbm
        if (!app.library.data.value.settings.newMusic) return false
        work = app.scope.launch(Dispatchers.IO) {
            try { check(this@NewMusicLookout) } catch (_: Exception) { }
            finally { runCatching { jobFinished(p, false) } }
        }
        return true
    }
    override fun onStopJob(p: JobParameters): Boolean { work?.cancel(); return true }

    companion object {
        private const val ID = 62
        private const val WAY = "new_music"
        private const val PREFS = "new_music_alerts"
        private const val SEEN = "seen_ids"

        fun plan(c: Context) {
            val s = c.getSystemService(JobScheduler::class.java) ?: return
            // Always (re)schedule so an interval change reaches installed apps.
            s.schedule(
                JobInfo.Builder(ID, ComponentName(c, NewMusicLookout::class.java))
                    .setPeriodic(6 * 3_600_000L)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .build(),
            )
        }

        suspend fun check(c: Context) {
            val feed = withTimeoutOrNull(45_000) { YtMusic.newReleases() } ?: return
            data class Release(val id: String, val line: String, val trackId: String?)
            val releases = feed.shelves.flatMap { it.entries }.mapNotNull { e ->
                when (e) {
                    is Song -> Release(
                        "video:${e.track.id}",
                        if (e.track.artist.isBlank()) e.track.title else "${e.track.title} · ${e.track.artist}",
                        e.track.id,
                    )
                    is Tile -> Release(
                        "card:${e.card.id}",
                        if (e.card.subtitle.isBlank()) e.card.title else "${e.card.title} · ${e.card.subtitle}",
                        null,
                    )
                    else -> null
                }
            }.filter { it.id.isNotBlank() }.distinctBy { it.id }
            if (releases.isEmpty()) return

            val prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val previous = prefs.getString(SEEN, null)?.let { encoded ->
                runCatching { val a = JSONArray(encoded); List(a.length()) { a.getString(it) } }.getOrNull()
            }
            val unseen = if (previous == null) emptyList()
                else releases.filter { it.id !in previous.toHashSet() }
            val seen = (releases.map { it.id } + previous.orEmpty()).distinct().take(1_000)
            prefs.edit().putString(SEEN, JSONArray(seen).toString()).apply()
            if (unseen.isNotEmpty()) tell(c, unseen.map { it.line }, unseen.firstNotNullOfOrNull { it.trackId })
        }

        private fun tell(c: Context, lines: List<String>, firstTrackId: String?) {
            if (Build.VERSION.SDK_INT >= 33 &&
                c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val n = c.getSystemService(NotificationManager::class.java) ?: return
            n.createNotificationChannel(
                NotificationChannel(WAY, "New music releases", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Fresh songs and albums from the new releases shelf" },
            )
            val open = PendingIntent.getActivity(
                c, ID,
                Intent(c, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    if (firstTrackId != null) putExtra("newMusic", firstTrackId)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val shown = lines.take(5)
            val b = Notification.Builder(c, WAY)
                .setSmallIcon(R.drawable.ic_note)
                .setContentTitle("New music is out")
                .setContentText(shown.first())
                .setStyle(Notification.InboxStyle().also { style -> shown.forEach(style::addLine) })
                .setNumber(lines.size)
                .setContentIntent(open)
                .setAutoCancel(true)
                .setColor(0xFF6A5CFF.toInt())
            runCatching { n.notify(ID, b.build()) }
        }
    }
}
