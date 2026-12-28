package fr.spotifeur.playback

import fr.spotifeur.data.Music
import fr.spotifeur.data.MusicKind
import fr.spotifeur.presentation.components.lastAddedFirst
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResumeStoreTest {
    private fun track(name: String) = Music("spotify:track:$name", name, "artist", MusicKind.Track, durationMs = 1000)
    private val queue = SavedQueue(listOf("a", "b", "c", "a", "d").map(::track), index = 2, queued = setOf(3),
        shuffle = true, original = listOf(track("d"), track("a")))

    @Test fun theQueueSurvivesEncoding() {
        assertEquals(queue, SavedQueue.decode(queue.encode()))
    }

    @Test fun aDamagedFileGivesNoQueue() {
        assertNull(SavedQueue.decode("{"))
    }

    @Test fun theCurrentTrackIsFoundNearTheSavedIndex() {
        assertEquals(3, queue.indexOf("spotify:track:a"))
        assertEquals(4, queue.indexOf("spotify:track:d"))
        assertEquals(2, queue.indexOf("spotify:track:gone"))
    }

    @Test fun theWindowStillPlayingIsLocated() {
        assertEquals(1, queue.startOfWindow(listOf("spotify:track:b", "spotify:track:c")))
        assertNull(queue.startOfWindow(listOf("spotify:track:c", "spotify:track:b")))
        assertNull(queue.startOfWindow(emptyList()))
    }

    @Test fun theLastUsedPlaylistComesFirst() {
        assertEquals(listOf("c", "a", "b"), listOf("a", "b", "c").lastAddedFirst("c") { it })
        assertEquals(listOf("a", "b", "c"), listOf("a", "b", "c").lastAddedFirst(null) { it })
    }
}
