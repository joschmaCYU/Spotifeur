package fr.spotifeur.presentation.screens

import fr.spotifeur.data.Music
import fr.spotifeur.data.MusicKind
import fr.spotifeur.data.PlaylistDates
import fr.spotifeur.data.model.SortOption
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistSortTest {
    private val playlists = listOf("a" to "9 titres", "b" to "2 324 titres", "c" to "118 titres")
        .map { (name, count) -> Music(name, name, count, MusicKind.Playlist) }
    private val dates = mapOf("b" to PlaylistDates(played = 1, filled = 5), "c" to PlaylistDates(played = 2, saved = 3))
    private fun order(option: SortOption) = playlists.sortedFor(option, dates).map(Music::id)

    @Test fun theLatestComesFirstAndUnknownOnesKeepTheirOrder() {
        assertEquals(listOf("c", "b", "a"), order(SortOption.PlaylistRecentlyPlayed))
        assertEquals(listOf("b", "a", "c"), order(SortOption.PlaylistRecentlyFilled))
        assertEquals(listOf("c", "a", "b"), order(SortOption.PlaylistRecentlySaved))
    }

    @Test fun largeCountsAreReadWholly() {
        assertEquals(listOf("b", "c", "a"), order(SortOption.PlaylistTrackCount))
    }
}
