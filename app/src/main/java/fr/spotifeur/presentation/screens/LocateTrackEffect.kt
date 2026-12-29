package fr.spotifeur.presentation.screens

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.spotifeur.data.model.Song
import fr.spotifeur.presentation.viewmodel.PlayerViewModel

/**
 * Scrolls a page to the track [PlayerViewModel.locate] asks for, reading further pages until it shows.
 * [leading] is the number of rows the list has above its first track.
 */
@Composable
internal fun LocateTrackEffect(ui: PlayerViewModel, pageId: String, songs: List<Song>, list: LazyListState, leading: Int,
    more: Boolean, loading: Boolean, loadMore: () -> Unit) {
    val request by ui.locate.collectAsStateWithLifecycle()
    LaunchedEffect(request, songs.size, more, loading) {
        val track = request?.takeIf { it.first == pageId }?.second ?: return@LaunchedEffect
        val index = songs.indexOfFirst { it.id == track }
        if (index >= 0) {
            list.scrollToItem(leading + index)
            ui.locate.value = null
        } else if (!loading) {
            if (more) loadMore() else ui.locate.value = null
        }
    }
}
