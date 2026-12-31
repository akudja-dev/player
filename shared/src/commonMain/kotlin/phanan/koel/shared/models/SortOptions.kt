package phanan.koel.shared.models

data class SortOption(val field: String)

/** The sort fields each list offers, matching the Flutter app's sort menus. */
object SortOptions {
    private val title = SortOption(PlayableSortField.TITLE)
    private val artist = SortOption(PlayableSortField.ARTIST_NAME)
    private val album = SortOption(PlayableSortField.ALBUM_NAME)
    private val track = SortOption(PlayableSortField.TRACK)
    private val length = SortOption(PlayableSortField.LENGTH)
    private val customOrder = SortOption(PlayableSortField.POSITION)
    private val recentlyAdded = SortOption(PlayableSortField.CREATED_AT)
    private val name = SortOption(AlbumSortField.NAME)
    private val year = SortOption(AlbumSortField.YEAR)

    val songs = listOf(title, artist, length, recentlyAdded)
    val albums = listOf(name, artist, year, recentlyAdded)
    val artists = listOf(name, recentlyAdded)
    val genreSongs = listOf(title, artist, album, length)
    val albumSongs = listOf(track, title, length, recentlyAdded)
    val artistSongs = listOf(title, album, length, recentlyAdded)
    val podcastEpisodes = listOf(title, recentlyAdded)
    val podcasts = PodcastSortOption.entries.map { SortOption(it.id) }

    /** Servers that keep a custom order offer it first, as the default. */
    fun playlistSongs(supportsCustomOrder: Boolean) = customOrderable(supportsCustomOrder)

    fun favorites(supportsCustomOrder: Boolean) = customOrderable(supportsCustomOrder)

    private fun customOrderable(supportsCustomOrder: Boolean) =
        (if (supportsCustomOrder) listOf(customOrder) else emptyList()) + listOf(title, artist, length, recentlyAdded)
}

/** The ways Podcasts can be sorted. [id] is the field a saved sort keeps. */
enum class PodcastSortOption(val id: String, val field: PodcastSortField) {
    LAST_PLAYED("lastPlayedAt", PodcastSortField.LAST_PLAYED_AT),
    SUBSCRIBED("subscribedAt", PodcastSortField.SUBSCRIBED_AT),
    TITLE("title", PodcastSortField.TITLE),
    AUTHOR("author", PodcastSortField.AUTHOR),
    ;

    companion object {
        fun withId(id: String) = entries.firstOrNull { it.id == id } ?: LAST_PLAYED
    }
}
