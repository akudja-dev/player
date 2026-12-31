package phanan.koel.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistRemove
import androidx.compose.material.icons.filled.ArrowCircleDown
import androidx.compose.material.icons.filled.ArrowCircleRight
import androidx.compose.material.icons.filled.Delete
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import phanan.koel.app.AppModel
import phanan.koel.app.R
import phanan.koel.app.ui.main.Route
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.PlayableLink
import phanan.koel.shared.models.Playlist
import phanan.koel.shared.models.Song

/** What the menus and swipes do with a song or an episode. */
class PlayableActions(private val app: AppModel) {
    private val scope = MainScope()
    private val player get() = app.core.player

    fun play(playable: Playable) = player.play(playable)

    fun play(playables: List<Playable>, shuffled: Boolean = false) {
        if (playables.isNotEmpty()) player.replaceQueue(playables, shuffle = shuffled, autoPlay = true)
    }

    /** Plays the list from [playable] on, like tapping a song in a list does. */
    fun playFrom(playable: Playable, playables: List<Playable>) {
        player.replaceQueue(playables, shuffle = false, autoPlay = false)
        play(playable)
    }

    fun playNext(playable: Playable) {
        player.playNext(playable)
        showQueuedNext()
    }

    fun playLast(playable: Playable) {
        player.queueToBottom(playable)
        showQueuedLast()
    }

    fun playNext(playables: List<Playable>) {
        if (playables.isEmpty()) return
        player.playNext(playables)
        showQueuedNext()
    }

    fun playLast(playables: List<Playable>) {
        if (playables.isEmpty()) return
        player.queueToBottom(playables)
        showQueuedLast()
    }

    fun removeFromQueue(playable: Playable) {
        player.removeFromQueue(playable)
        app.messages.show(app.texts[R.string.removed], app.texts[R.string.removed_from_queue], Icons.Filled.PlaylistRemove)
    }

    private fun showQueuedNext() = app.messages.show(app.texts[R.string.queued], app.texts[R.string.to_be_played_next], Icons.Filled.ArrowCircleRight)

    private fun showQueuedLast() = app.messages.show(app.texts[R.string.queued], app.texts[R.string.queued_to_bottom], Icons.Filled.ArrowCircleDown)

    fun toggleFavorite(playable: Playable) {
        scope.launch {
            runCatching { app.core.favorites.toggle(playable) }.onFailure { app.messages.showError() }
        }
    }

    fun download(playable: Playable) {
        scope.launch {
            runCatching { app.core.downloads.download(playable) }.onFailure { app.messages.showError(app.texts[R.string.download_failed]) }
        }
    }

    fun addToPlaylist(playables: List<Playable>, playlist: Playlist) {
        scope.launch {
            runCatching { app.core.playlists.addToPlaylist(playables, playlist) }
                .onSuccess { app.messages.show(app.texts[R.string.added], app.texts[R.string.item_added_to_playlist], Icons.AutoMirrored.Filled.PlaylistAdd) }
                .onFailure { app.messages.showError(message = app.texts[R.string.could_not_add_to_playlist]) }
        }
    }

    fun removeDownload(playable: Playable) = app.core.downloads.remove(playable)

    /**
     * Deletes the song from the server, which takes its file along with it: the sheet asks first.
     * Whatever the app kept of it goes too, so nothing lists or plays a song that isn't there.
     */
    fun deleteFromLibrary(song: Song) {
        scope.launch {
            runCatching { app.core.playables.deleteFromLibrary(listOf(song)) }.onSuccess {
                if (song.id in app.core.downloads.downloadedIds.value) removeDownload(song)
                app.messages.show(app.texts[R.string.deleted], app.texts[R.string.removed_from_the_library], Icons.Default.Delete)
            }.onFailure { app.messages.showError(message = app.texts[R.string.could_not_delete_the_song]) }
        }
    }

    fun goTo(link: PlayableLink) {
        app.navigator.push(
            when (link) {
                is PlayableLink.Album -> Route.Album(link.id)
                is PlayableLink.Artist -> Route.Artist(link.id)
                is PlayableLink.Podcast -> Route.Podcast(link.id)
            },
        )
    }
}
