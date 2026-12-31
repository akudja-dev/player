package phanan.koel.app.ui.library

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MicExternalOn
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import phanan.koel.app.AppModel
import phanan.koel.app.R
import phanan.koel.app.ui.components.MenuAction
import phanan.koel.app.ui.main.Route
import phanan.koel.shared.models.Album
import phanan.koel.shared.models.Artist
import phanan.koel.shared.models.Folder
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.Playlist
import phanan.koel.shared.models.Podcast
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.player.PlaybackState
import phanan.koel.shared.session.Feature

/** What the menus and swipes do with albums, artists, playlists, podcasts and stations, with iOS's toasts. */
class EntityActions(private val app: AppModel) {
    private val scope = MainScope()
    private val player get() = app.core.player

    val supportsFavorites: Boolean get() = app.core.session.supports(Feature.FAVORITE_ENTITIES)

    private fun attempt(failureMessage: String? = null, action: suspend () -> Unit) {
        scope.launch { runCatching { action() }.onFailure { app.messages.showError(message = failureMessage) } }
    }

    /** Fetches a collection's songs, then plays or queues them the way the song menus do. */
    private fun withSongs(fetch: suspend () -> List<Playable>, action: (List<Playable>) -> Unit) = attempt {
        val songs = fetch()
        if (songs.isNotEmpty()) action(songs)
    }

    /** Play, Shuffle, Play Next and Play Last: on [playables] a screen already shows, or else on what [fetch] gets when one is picked. */
    private fun queueMenu(playables: List<Playable>?, fetch: suspend () -> List<Playable>, startsSection: Boolean): List<MenuAction> {
        val isEnabled = playables == null || playables.isNotEmpty()
        fun withQueued(action: (List<Playable>) -> Unit) = if (playables == null) withSongs(fetch, action) else action(playables)
        return listOf(
            MenuAction(app.texts[R.string.play], Icons.Default.PlayArrow, isEnabled = isEnabled, startsSection = startsSection) { withQueued { app.actions.play(it) } },
            MenuAction(app.texts[R.string.shuffle], Icons.Default.Shuffle, isEnabled = isEnabled) { withQueued { app.actions.play(it, shuffled = true) } },
            MenuAction(app.texts[R.string.play_next], Icons.AutoMirrored.Filled.PlaylistPlay, isEnabled = isEnabled) { withQueued { app.actions.playNext(it) } },
            MenuAction(app.texts[R.string.play_last], Icons.AutoMirrored.Filled.QueueMusic, isEnabled = isEnabled) { withQueued { app.actions.playLast(it) } },
        )
    }

    private val offersFavorites get() = supportsFavorites && app.serverActions.offersLibraryChanges

    private fun favoriteAction(isFavorite: Boolean, toggle: suspend () -> Unit) =
        MenuAction(if (isFavorite) app.texts[R.string.undo_favorite] else app.texts[R.string.favorite], if (isFavorite) Icons.Default.HeartBroken else Icons.Default.FavoriteBorder) {
            attempt { toggle() }
        }

    fun albumSongs(album: Album): suspend () -> List<Playable> = { app.core.playables.fetchForAlbum(album.id) }

    fun artistSongs(artist: Artist): suspend () -> List<Playable> = { app.core.playables.fetchForArtist(artist.id) }

    fun playLast(artist: Artist) = withSongs(artistSongs(artist)) { app.actions.playLast(it) }

    fun playLast(album: Album) = withSongs(albumSongs(album)) { app.actions.playLast(it) }

    /** [playables] are the album's songs when the screen has them; otherwise the queue actions fetch them. */
    fun albumMenu(album: Album, onEdit: (() -> Unit)?, playables: List<Playable>? = null): List<MenuAction> = buildList {
        if (offersFavorites) add(favoriteAction(album.favorite) { app.core.albums.toggleFavorite(album) })
        addAll(queueMenu(playables, albumSongs(album), startsSection = isNotEmpty()))
        val canGoToArtist = app.serverActions.offersGoToArtist(album)
        if (canGoToArtist) {
            add(MenuAction(app.texts[R.string.go_to_artist], Icons.Outlined.MicExternalOn, startsSection = true) { app.navigator.push(Route.Artist(album.artistId)) })
        }
        if (onEdit != null && app.serverActions.offersEdit(album)) {
            add(MenuAction(app.texts[R.string.edit_menu_item], Icons.Default.Edit, startsSection = !canGoToArtist, opensFollowUp = true, onClick = onEdit))
        }
    }

    /** [playables] are the artist's songs when the screen has them; otherwise the queue actions fetch them. */
    fun artistMenu(artist: Artist, onInfo: () -> Unit, onEdit: (() -> Unit)?, playables: List<Playable>? = null): List<MenuAction> = buildList {
        if (offersFavorites) add(favoriteAction(artist.favorite) { app.core.artists.toggleFavorite(artist) })
        if (app.serverActions.offersServerLookups) add(MenuAction(app.texts[R.string.info], Icons.Outlined.Info, opensFollowUp = true, onClick = onInfo))
        addAll(queueMenu(playables, artistSongs(artist), startsSection = true))
        if (onEdit != null && app.serverActions.offersEdit(artist)) add(MenuAction(app.texts[R.string.edit_menu_item], Icons.Default.Edit, startsSection = true, opensFollowUp = true, onClick = onEdit))
    }

    /** Every song in [folder] and the folders below it. */
    fun folderMenu(folder: Folder): List<MenuAction> =
        queueMenu(playables = null, fetch = { app.core.mediaBrowser.fetchSongsUnder(folder) }, startsSection = false)

    /** Queues every song of [playlists] at the end, as the Flutter swipe did. */
    fun queue(playlists: List<Playlist>) = attempt {
        val songs = playlists.flatMap { runCatching { app.core.playables.fetchForPlaylist(it.id) }.getOrDefault(emptyList()) }
        if (songs.isEmpty()) app.messages.show(app.texts[R.string.no_songs_found], icon = Icons.Default.RemoveCircleOutline) else app.actions.playLast(songs)
    }

    fun delete(playlist: Playlist) = attempt(app.texts[R.string.could_not_delete_playlist]) {
        app.core.playlists.remove(playlist)
        app.messages.show(app.texts[R.string.playlist_deleted], icon = Icons.Default.Delete)
    }

    fun move(playlist: Playlist, folderId: String?) = attempt(app.texts[R.string.could_not_update_playlist]) {
        app.core.playlists.update(playlist, playlist.name, playlist.description, folderId)
        app.messages.show(app.texts[R.string.playlist_updated])
    }

    /** [playables] are the playlist's songs when the screen has them; otherwise Play Last fetches them. */
    fun playlistMenu(playlist: Playlist, onEdit: () -> Unit, onMove: () -> Unit, onDelete: () -> Unit, playables: List<Playable>? = null): List<MenuAction> = buildList {
        add(
            MenuAction(app.texts[R.string.play_last], Icons.AutoMirrored.Filled.QueueMusic, isEnabled = playables?.isNotEmpty() ?: true) {
                if (playables == null) queue(listOf(playlist)) else app.actions.playLast(playables)
            },
        )
        if (app.serverActions.offersEdit(playlist)) {
            add(MenuAction(app.texts[R.string.edit_menu_item], Icons.Default.Edit, startsSection = true, opensFollowUp = true, onClick = onEdit))
            if (app.core.playlistFolders.folders.value.isNotEmpty()) add(MenuAction(app.texts[R.string.move_to_folder], Icons.Default.Folder, opensFollowUp = true, onClick = onMove))
        }
        if (app.serverActions.offersDelete(playlist)) add(MenuAction(app.texts[R.string.delete], Icons.Default.Delete, isDestructive = true, startsSection = true, opensFollowUp = true, onClick = onDelete))
    }

    /** Picks up the episode in progress if there is one, otherwise plays from the top. [episodes] skips fetching them. */
    fun play(podcast: Podcast, shuffled: Boolean = false, episodes: List<Playable>? = null) = attempt {
        val all = episodes ?: app.core.playables.fetchForPodcast(podcast.id)
        if (all.isEmpty()) return@attempt
        val current = all.firstOrNull { it.id == podcast.state.currentEpisodeId }
        if (!shuffled && current != null) app.actions.playFrom(current, all) else app.actions.play(all, shuffled)
    }

    suspend fun checkForNewEpisodes(podcast: Podcast) {
        runCatching { app.core.playables.fetchForPodcast(podcast.id, checkForNewEpisodes = true) }
            .onSuccess { app.messages.show(app.texts[R.string.feed_refreshed], icon = Icons.Default.Refresh) }
            .onFailure { app.messages.showError(app.texts[R.string.refresh_failed]) }
    }

    fun unsubscribe(podcast: Podcast) = attempt(app.texts[R.string.could_not_unsubscribe]) {
        app.core.podcasts.unsubscribe(podcast)
        app.messages.show(app.texts[R.string.unsubscribed], icon = Icons.Default.RemoveCircleOutline)
    }

    /** [episodes] are the podcast's episodes when the screen has them; otherwise playing fetches them. */
    fun podcastMenu(podcast: Podcast, onUnsubscribe: () -> Unit, episodes: List<Playable>? = null): List<MenuAction> = buildList {
        val canPlay = episodes?.isNotEmpty() ?: true
        add(MenuAction(if (podcast.state.currentEpisodeId == null) app.texts[R.string.play_all] else app.texts[R.string.continue_podcast], Icons.Default.PlayArrow, isEnabled = canPlay) { play(podcast, episodes = episodes) })
        add(MenuAction(app.texts[R.string.shuffle], Icons.Default.Shuffle, isEnabled = canPlay) { play(podcast, shuffled = true, episodes = episodes) })
        if (offersFavorites) add(favoriteAction(podcast.favorite) { app.core.podcasts.toggleFavorite(podcast) }.withSectionStart())
        if (app.serverActions.offersServerLookups) {
            add(MenuAction(app.texts[R.string.refresh], Icons.Default.Refresh, startsSection = !offersFavorites) { scope.launch { checkForNewEpisodes(podcast) } })
        }
        if (app.serverActions.offersLibraryChanges) {
            add(MenuAction(app.texts[R.string.unsubscribe], Icons.Default.RemoveCircleOutline, isDestructive = true, startsSection = true, opensFollowUp = true, onClick = onUnsubscribe))
        }
    }

    fun isCurrent(station: RadioStation, state: PlaybackState = player.state.value) = state.radioStation?.id == station.id

    fun isLive(station: RadioStation, state: PlaybackState = player.state.value) = isCurrent(station, state) && (state.isPlaying || state.isBuffering)

    fun play(station: RadioStation) = attempt(app.texts[R.string.could_not_play_station]) { player.playRadio(station) }

    fun delete(station: RadioStation) = attempt(app.texts[R.string.could_not_delete_station]) {
        app.core.radioStations.remove(station)
        app.messages.show(app.texts[R.string.station_deleted], icon = Icons.Default.Delete)
    }

    fun stationMenu(station: RadioStation, onEdit: () -> Unit, onDelete: () -> Unit): List<MenuAction> = buildList {
        if (isLive(station)) {
            add(MenuAction(app.texts[R.string.stop], Icons.Default.Stop) { player.stopRadio() })
        } else {
            add(MenuAction(app.texts[R.string.play], Icons.Default.PlayArrow) { play(station) })
        }
        if (offersFavorites) add(favoriteAction(station.favorite) { app.core.radioStations.toggleFavorite(station) })
        val canEdit = app.serverActions.offersEdit(station)
        if (canEdit) add(MenuAction(app.texts[R.string.edit_menu_item], Icons.Default.Edit, startsSection = true, opensFollowUp = true, onClick = onEdit))
        if (app.serverActions.offersDelete(station)) add(MenuAction(app.texts[R.string.delete], Icons.Default.Delete, isDestructive = true, startsSection = !canEdit, opensFollowUp = true, onClick = onDelete))
    }
}

private fun MenuAction.withSectionStart() = MenuAction(label, icon, isDestructive, isEnabled, startsSection = true, opensFollowUp = opensFollowUp, onClick = onClick)
