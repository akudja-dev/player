package phanan.koel.app.ui.components

import androidx.annotation.StringRes
import phanan.koel.app.R
import phanan.koel.shared.api.HttpResponseException
import phanan.koel.shared.models.AlbumSortField
import phanan.koel.shared.models.Episode
import phanan.koel.shared.models.MoodMix
import phanan.koel.shared.models.PlayableLink
import phanan.koel.shared.models.PlayableSortField
import phanan.koel.shared.models.Playlist
import phanan.koel.shared.models.PodcastSortOption
import phanan.koel.shared.models.SortOption
import phanan.koel.shared.player.PlaybackState
import phanan.koel.shared.ui.HomeBlock
import phanan.koel.shared.ui.SearchSection

/** What the app calls the things the shared module only knows by their identity. */

@get:StringRes
val HomeBlock.title: Int
    get() = when (this) {
        HomeBlock.RECENTLY_ADDED_ALBUMS -> R.string.latest_albums
        HomeBlock.SIMILAR_SONGS -> R.string.you_might_also_like
        HomeBlock.MOST_PLAYED_ALBUMS -> R.string.top_albums
        HomeBlock.MOST_PLAYED_SONGS -> R.string.most_played_songs
        HomeBlock.MOST_PLAYED_ARTISTS -> R.string.top_artists
        HomeBlock.RECENTLY_ADDED_SONGS -> R.string.new_songs
        HomeBlock.RECENTLY_ADDED_ARTISTS -> R.string.new_artists
        HomeBlock.LEAST_PLAYED_SONGS -> R.string.hidden_gems
        HomeBlock.RANDOM_SONGS -> R.string.random_songs
        HomeBlock.RANDOM_ALBUMS -> R.string.random_albums
        HomeBlock.RANDOM_ARTISTS -> R.string.random_artists
    }

@get:StringRes
val SearchSection.title: Int
    get() = when (this) {
        SearchSection.SONGS -> R.string.songs
        SearchSection.ALBUMS -> R.string.albums
        SearchSection.ARTISTS -> R.string.artists
        SearchSection.PODCASTS -> R.string.podcasts
        SearchSection.RADIO_STATIONS -> R.string.radio_stations
    }

@get:StringRes
val MoodMix.title: Int
    get() = when (this) {
        MoodMix.CHILL -> R.string.chill
        MoodMix.FEEL_GOOD -> R.string.feel_good
        MoodMix.ENERGY -> R.string.energy
        MoodMix.ROMANCE -> R.string.romance
        MoodMix.SAD -> R.string.sad
        MoodMix.INTENSE -> R.string.intense
    }

@get:StringRes
val SortOption.label: Int
    get() = when (field) {
        PlayableSortField.TITLE -> R.string.title
        PlayableSortField.ARTIST_NAME -> R.string.artist
        PlayableSortField.ALBUM_NAME -> R.string.album_or_podcast
        PlayableSortField.TRACK -> R.string.track_number
        PlayableSortField.LENGTH -> R.string.duration
        PlayableSortField.POSITION -> R.string.custom_order
        PlayableSortField.CREATED_AT -> R.string.recently_added
        AlbumSortField.NAME -> R.string.name
        AlbumSortField.YEAR -> R.string.year
        PodcastSortOption.LAST_PLAYED.id -> R.string.last_played
        PodcastSortOption.SUBSCRIBED.id -> R.string.subscribed
        PodcastSortOption.AUTHOR.id -> R.string.author
        else -> error("No label for sorting by $field")
    }

@get:StringRes
val PlayableLink.goToLabel: Int
    get() = when (this) {
        is PlayableLink.Album -> R.string.go_to_album
        is PlayableLink.Artist -> R.string.go_to_artist
        is PlayableLink.Podcast -> R.string.go_to_podcast
    }

@get:StringRes
val Playlist.kindLabel: Int
    get() = if (isSmart) R.string.smart_playlist else R.string.standard_playlist

/** What to tell the listener when the current song, episode or station won't play. */
@get:StringRes
val PlaybackState.failureMessage: Int
    get() = when {
        isRadioMode -> R.string.couldnt_play_this_station
        current is Episode -> R.string.couldnt_play_this_episode
        else -> R.string.couldnt_play_this_song
    }

@StringRes
fun podcastAddFailure(error: Throwable): Int =
    if ((error as? HttpResponseException)?.isConflict == true) R.string.you_are_already_subscribed_to_this_podcast else R.string.something_wrong_happened_please_try_again
