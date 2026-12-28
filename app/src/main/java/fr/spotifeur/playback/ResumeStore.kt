package fr.spotifeur.playback

import android.content.Context
import android.util.AtomicFile
import androidx.media3.common.Player
import fr.spotifeur.data.Music
import fr.spotifeur.data.decodePins
import fr.spotifeur.data.encodePins
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

/** The queue as it was left, to bring it back paused at the next start. */
internal data class SavedQueue(
    val tracks: List<Music>,
    /** The current track when the queue was last written. */
    val index: Int,
    /** Positions in [tracks] of the tracks the user queued. */
    val queued: Set<Int> = emptySet(),
    val shuffle: Boolean = false,
    /** Order to restore when shuffle is turned off. */
    val original: List<Music>? = null,
) {
    fun encode(): String = JSONObject()
        .put("tracks", encodePins(tracks)).put("index", index)
        .put("queued", JSONArray(queued.toList())).put("shuffle", shuffle)
        .apply { original?.let { put("original", encodePins(it)) } }
        .toString()

    /**
     * Where [id] is now. Playback may have moved on since the queue was written (the screen closed,
     * the music kept going), and a track can appear twice: the occurrence nearest [index] wins.
     */
    fun indexOf(id: String?): Int = tracks.indices.filter { tracks[it].id == id }
        .minByOrNull { kotlin.math.abs(it - index) } ?: index.coerceIn(0, (tracks.size - 1).coerceAtLeast(0))

    /** Where the run of tracks [ids] the player still holds starts, or null if it is another queue. */
    fun startOfWindow(ids: List<String>): Int? {
        if (ids.isEmpty()) return null
        return (0..tracks.size - ids.size).firstOrNull { start -> ids.indices.all { tracks[start + it].id == ids[it] } }
    }

    companion object {
        fun decode(encoded: String): SavedQueue? = runCatching {
            val json = JSONObject(encoded)
            val tracks = decodePins(json.getString("tracks"))
            val queued = json.getJSONArray("queued")
            SavedQueue(tracks, json.getInt("index"), (0 until queued.length()).map(queued::getInt).toSet(),
                json.optBoolean("shuffle"), if (json.has("original")) decodePins(json.getString("original")) else null)
        }.getOrNull()?.takeIf { it.tracks.isNotEmpty() }
    }
}

/**
 * Two records: the queue, written by the screen's player, which knows the whole context; and the
 * playback point, written by the service, which keeps playing when the screen is gone.
 */
internal object ResumeStore {
    /** One thread, so writes and the delete land in the order they were asked. */
    private val disk = Executors.newSingleThreadExecutor()
    private fun file(context: Context) = AtomicFile(File(context.filesDir, "resume_queue.json"))
    private fun point(context: Context) = context.getSharedPreferences("resume_point", Context.MODE_PRIVATE)

    fun saveQueue(context: Context, queue: SavedQueue) {
        val app = context.applicationContext
        disk.execute {
            val target = file(app)
            val output = runCatching { target.startWrite() }.getOrNull() ?: return@execute
            try { output.write(queue.encode().toByteArray()); target.finishWrite(output) }
            catch (_: java.io.IOException) { target.failWrite(output) }
        }
    }

    suspend fun loadQueue(context: Context): SavedQueue? = withContext(disk.asCoroutineDispatcher()) {
        runCatching { SavedQueue.decode(file(context.applicationContext).readFully().decodeToString()) }.getOrNull()
    }

    fun savePoint(context: Context, player: Player) {
        val id = player.currentMediaItem?.mediaId ?: return
        point(context).edit().putString("id", id).putLong("position", player.currentPosition.coerceAtLeast(0))
            .putInt("repeat", player.repeatMode).apply()
    }

    fun trackId(context: Context): String? = point(context).getString("id", null)
    fun position(context: Context): Long = point(context).getLong("position", 0)
    fun repeat(context: Context): Int = point(context).getInt("repeat", Player.REPEAT_MODE_OFF)

    fun clear(context: Context) {
        val app = context.applicationContext
        point(app).edit().clear().apply()
        disk.execute { file(app).delete() }
    }
}
