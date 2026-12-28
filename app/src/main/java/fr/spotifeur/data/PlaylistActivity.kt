package fr.spotifeur.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/** When a playlist was last listened to, last received a track and joined the library, in epoch ms; 0 if unknown. */
data class PlaylistDates(val played: Long = 0, val filled: Long = 0, val saved: Long = 0) {
    infix fun latest(other: PlaylistDates) = PlaylistDates(maxOf(played, other.played), maxOf(filled, other.filled), maxOf(saved, other.saved))
}

/** The dates the library sorts playlists by, gathered from Spotify and from what is done in the app. */
internal object PlaylistActivity {
    private val state = MutableStateFlow<Map<String, PlaylistDates>>(emptyMap())
    val dates = state.asStateFlow()
    private var preferences: SharedPreferences? = null

    @Synchronized
    fun load(context: Context) {
        if (preferences != null) return
        val stored = context.applicationContext.getSharedPreferences("playlist_activity", Context.MODE_PRIVATE)
        preferences = stored
        merge(stored.all.mapNotNull { (id, value) ->
            val list = runCatching { JSONArray(value as String) }.getOrNull() ?: return@mapNotNull null
            id to PlaylistDates(list.optLong(0), list.optLong(1), list.optLong(2))
        }.toMap())
    }

    /** Keeps the latest of each date: an older answer of the service never undoes what was done here. */
    fun merge(updates: Map<String, PlaylistDates>) {
        if (updates.isEmpty()) return
        state.update { known -> known + updates.mapValues { (id, dates) -> known[id]?.latest(dates) ?: dates } }
        preferences?.edit()?.apply {
            updates.keys.forEach { id -> state.value[id]?.let { putString(id, JSONArray(listOf(it.played, it.filled, it.saved)).toString()) } }
        }?.apply()
    }

    fun played(id: String, at: Long = System.currentTimeMillis()) = merge(mapOf(id to PlaylistDates(played = at)))
    fun filled(id: String, at: Long = System.currentTimeMillis()) = merge(mapOf(id to PlaylistDates(filled = at)))
}
