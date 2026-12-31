package phanan.koel.shared

import io.ktor.client.engine.HttpClientEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.json.KoelJson
import phanan.koel.shared.json.decodeList
import phanan.koel.shared.models.Playlist
import phanan.koel.shared.models.PlaylistFolder
import phanan.koel.shared.player.AudioEngine
import phanan.koel.shared.player.MediaRequests
import phanan.koel.shared.player.VolumeNormalizer
import phanan.koel.shared.player.PlayerController
import phanan.koel.shared.models.QueueState
import phanan.koel.shared.session.Feature
import phanan.koel.shared.session.LosslessFormat
import phanan.koel.shared.session.ServerInfo
import phanan.koel.shared.session.ServerInfoPayload
import phanan.koel.shared.session.Session
import phanan.koel.shared.storage.FlutterDataMigration
import phanan.koel.shared.storage.KeyValueStore
import phanan.koel.shared.storage.Preferences
import phanan.koel.shared.stores.AlbumStore
import phanan.koel.shared.stores.ArtistStore
import phanan.koel.shared.stores.AuthStore
import phanan.koel.shared.stores.DownloadStore
import phanan.koel.shared.stores.DownloadSyncStore
import phanan.koel.shared.stores.FavoriteStore
import phanan.koel.shared.stores.GenreStore
import phanan.koel.shared.stores.LibrarySyncStore
import phanan.koel.shared.stores.MediaBrowserStore
import phanan.koel.shared.stores.MoodMixStore
import phanan.koel.shared.stores.MediaInfoStore
import phanan.koel.shared.stores.OverviewStore
import phanan.koel.shared.stores.PlayableStore
import phanan.koel.shared.stores.PlaylistFolderStore
import phanan.koel.shared.stores.PlaybackSettingsStore
import phanan.koel.shared.stores.PlaylistStore
import phanan.koel.shared.stores.PodcastStore
import phanan.koel.shared.stores.RadioStationStore
import phanan.koel.shared.stores.RecentlyPlayedStore
import phanan.koel.shared.stores.Resettable
import phanan.koel.shared.stores.SearchStore

/** Everything the native app talks to, wired together once per launch. */
class KoelCore internal constructor(
    keyValueStore: KeyValueStore,
    private val documentsPath: String,
    audioEngine: AudioEngine,
    httpEngine: HttpClientEngine,
    scope: CoroutineScope = MainScope(),
    losslessFormats: List<LosslessFormat> = emptyList(),
    private val background: CoroutineDispatcher = Dispatchers.Default,
) {
    val preferences = Preferences(keyValueStore)
    val session = Session(preferences, losslessFormats)
    private val api = ApiClient(httpEngine, preferences, background = background)

    val auth = AuthStore(
        api,
        preferences,
        scope,
        onSessionRejected = ::forgetUserData,
        onUserConfirmed = { downloads.adoptFlutterDownloads() },
    )

    private val userDataStores = mutableListOf<Resettable>()

    val playables: PlayableStore = PlayableStore(api, onDeleted = { player.dropDeleted(it) }).clearedOnLogout()
    val albums = AlbumStore(api, playables).clearedOnLogout()
    val artists = ArtistStore(api, playables, albums).clearedOnLogout()
    val genres = GenreStore(api).clearedOnLogout()
    val mediaBrowser = MediaBrowserStore(api, playables)
    val moodMixes = MoodMixStore(api, playables)
    val recentlyPlayed = RecentlyPlayedStore(api, playables).clearedOnLogout()
    val overview = OverviewStore(api, playables, albums, artists, recentlyPlayed).clearedOnLogout()
    val mediaInfo = MediaInfoStore(api).clearedOnLogout()
    val favorites = FavoriteStore(api, playables).clearedOnLogout()
    val playlists = PlaylistStore(api, playables).clearedOnLogout()
    val playlistFolders = PlaylistFolderStore(api).clearedOnLogout()
    val podcasts = PodcastStore(api).clearedOnLogout()
    val radioStations = RadioStationStore(api).clearedOnLogout()
    val search = SearchStore(api, playables, albums, artists, podcasts, radioStations, preferences).clearedOnLogout()
    val downloads = DownloadStore(api, playables, session, preferences, documentsPath, scope, background).clearedOnLogout()
    val downloadSync = DownloadSyncStore(api, downloads, playables, scope).clearedOnLogout()
    val librarySync = LibrarySyncStore(api, session, preferences, scope, { isOffline }, ::refreshLibrary).clearedOnLogout()
    val playbackSettings = PlaybackSettingsStore(api, preferences, scope).clearedOnLogout()

    /** Set by the app while it runs without a server connection, so nothing waits on the network in vain. */
    var isOffline = false

    val player: PlayerController = PlayerController(
        api = api,
        playables = playables,
        session = session,
        preferences = preferences,
        scope = scope,
        engine = audioEngine,
        localFileUrl = downloads::localFileUrl,
        onPlayRegistered = recentlyPlayed::add,
        crossfadeSeconds = { playbackSettings.crossfadeDuration.value },
        normalizationGain = { playable ->
            VolumeNormalizer.gainDecibels(playable, session.isKoelPlus && playbackSettings.normalizeVolume.value)
        },
        playbackSpeed = playbackSettings::playbackSpeed,
        episodeProgress = podcasts::episodeProgress,
        radioNowPlaying = radioStations::nowPlaying,
        isOffline = { isOffline },
    )

    val mediaRequests = MediaRequests(search, playables, playlists, genres, favorites, recentlyPlayed, radioStations, podcasts, player)

    init {
        scope.launch { auth.currentUser.filterNotNull().collect { playbackSettings.seed(it.preferences) } }
        scope.launch { playbackSettings.equalizer.collect(audioEngine::setEqualizer) }
        scope.launch {
            combine(session.serverInfo, playbackSettings.normalizeVolume) { _, _ -> }.collect { player.refreshNormalization() }
        }
        scope.launch {
            combine(playbackSettings.musicPlaybackSpeed, playbackSettings.podcastPlaybackSpeed) { _, _ -> }
                .collect { player.refreshPlaybackSpeed() }
        }
    }

    /** Keeps users who update from the Flutter app logged in, with their downloads. */
    suspend fun migrateFlutterData(): Unit = onMain {
        withContext(background) { FlutterDataMigration(preferences, documentsPath).run() }
        downloads.load()
    }

    /** `GET /data`: server facts, playlists, folders and the saved queue. */
    @Throws(Exception::class)
    suspend fun loadData(): Unit = onMain {
        val data = api.getDecoded("data", LibraryData::parse)

        session.update(data.serverInfo)
        playlists.seed(data.playlists)
        playlistFolders.seed(data.playlistFolders)
        downloads.load()

        if (session.supports(Feature.QUEUE_STATE_SYNC)) {
            data.queueState?.let { player.restore(it.also(playables::sync)) }
        }

        downloadSync.syncAfterDelay()
        librarySync.syncIfDue()
    }

    /** Brings in what the scan just found, so the screens list it without another pull to refresh. */
    private suspend fun refreshLibrary() {
        playables.refreshSongs()
        albums.refresh()
        artists.refresh()
        genres.fetch()
        overview.refresh()
    }

    @Throws(Exception::class)
    suspend fun logout(): Unit = onMain {
        auth.logout()
        forgetUserData()
    }

    private fun forgetUserData() {
        player.cleanUpUponLogout()
        session.update(null)
        userDataStores.forEach(Resettable::reset)
    }

    private fun <T : Resettable> T.clearedOnLogout(): T = also(userDataStores::add)
}

private class LibraryData(
    val serverInfo: ServerInfo,
    val playlists: List<Playlist>,
    val playlistFolders: List<PlaylistFolder>,
    val queueState: QueueState?,
) {
    companion object {
        fun parse(json: JsonElement): LibraryData {
            val data = json.jsonObject
            return LibraryData(
                serverInfo = KoelJson.decodeFromJsonElement(ServerInfoPayload.serializer(), data).toServerInfo(),
                playlists = data.decodeList("playlists", Playlist.serializer()),
                playlistFolders = data.decodeList("playlist_folders", PlaylistFolder.serializer()),
                queueState = data["queue_state"]?.takeIf { it is JsonObject }?.let(QueueState::parse),
            )
        }
    }
}
