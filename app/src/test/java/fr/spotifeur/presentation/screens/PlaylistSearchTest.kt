package fr.spotifeur.presentation.screens

import fr.spotifeur.data.Music
import fr.spotifeur.data.MusicKind
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistSearchTest {
    private val playlists = listOf("Soirée", "Rap Poulet", "Techome").map { Music(it, it, "", MusicKind.Playlist) }
    private fun search(query: String) = playlists.matchingTitle(query).map(Music::title)

    @Test fun caseAndAccentsAreIgnored() {
        assertEquals(listOf("Soirée"), search("SOIREE"))
        assertEquals(listOf("Rap Poulet"), search(" poul "))
    }

    @Test fun anEmptyQueryKeepsEverything() {
        assertEquals(3, search("  ").size)
    }
}
