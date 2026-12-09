package phanan.koel.app.ui.main

import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import phanan.koel.app.ui.library.AddToPlaylistSheet
import phanan.koel.app.ui.theme.LocalBrandColor
import phanan.koel.app.ui.theme.KoelBars
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.app.ui.theme.KoelGlass
import phanan.koel.app.ui.components.FloatingBar
import phanan.koel.app.ui.components.GlassButton
import phanan.koel.app.ui.components.ToastHost
import phanan.koel.app.ui.components.ToastSpacing
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import phanan.koel.app.ui.components.ProvideNowPlayingBrandColor
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.retain.retainRetainedValuesStoreRegistry
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import phanan.koel.app.AppSheet
import kotlinx.coroutines.flow.filterNotNull
import phanan.koel.app.perform
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.collections.AlbumScreen
import phanan.koel.app.ui.collections.ArtistScreen
import phanan.koel.app.ui.collections.PlaylistScreen
import phanan.koel.app.ui.collections.PodcastScreen
import phanan.koel.app.ui.components.PlayableActionsSheet
import phanan.koel.app.ui.home.HomeScreen
import phanan.koel.app.ui.library.AlbumsScreen
import phanan.koel.app.ui.library.ArtistSongsScreen
import phanan.koel.app.ui.library.GenreScreen
import phanan.koel.app.ui.library.MediaBrowserScreen
import phanan.koel.app.ui.library.GenresScreen
import phanan.koel.app.ui.library.PodcastsScreen
import phanan.koel.app.ui.library.RadioStationsScreen
import phanan.koel.app.ui.library.SearchSongsScreen
import phanan.koel.app.ui.library.ArtistsScreen
import phanan.koel.app.ui.library.DownloadsScreen
import phanan.koel.app.ui.library.FavoritesScreen
import phanan.koel.app.ui.library.LibraryScreen
import phanan.koel.app.ui.library.PlaylistsScreen
import phanan.koel.app.ui.library.RecentlyPlayedScreen
import phanan.koel.app.ui.library.SongsScreen
import phanan.koel.app.ui.player.DetailsSheet
import phanan.koel.app.ui.player.MiniPlayer
import phanan.koel.app.ui.player.NowPlayingSheet
import phanan.koel.app.ui.player.PlaybackSettingsSheet
import phanan.koel.app.ui.search.SearchScreen
import phanan.koel.shared.session.AppPhase

@Composable
fun MainScreen() {
    val app = LocalAppModel.current
    val navigator = app.navigator
    val state by app.core.player.state.collectAsStateWithLifecycle()
    val hasSomethingToShow = state.current != null || state.isRadioMode
    val phase by app.phase.collectAsStateWithLifecycle()
    val isOffline = phase == AppPhase.OFFLINE
    val tabStates = rememberSaveableStateHolder()
    val tabRetainedValues = retainRetainedValuesStoreRegistry()
    val density = LocalDensity.current
    var bottomBarHeight by remember { mutableStateOf(0.dp) }

    LaunchedEffect(Unit) {
        snapshotFlow { app.pendingLaunch }.filterNotNull().collect { request ->
            app.pendingLaunch = null
            app.perform(request)
        }
    }

    // Picking another tab, or a screen inside it, starts with the dock showing again.
    val navigatorTop = navigator.stack(navigator.selectedTab).lastOrNull()
    LaunchedEffect(navigator.selectedTab, navigatorTop) { app.dock.expand() }

    ProvideNowPlayingBrandColor {
    BackHandler(enabled = !isOffline && navigator.stack(navigator.selectedTab).size > 1) { navigator.pop() }

    Scaffold(
        bottomBar = {
            Column(
                Modifier
                    .onSizeChanged { size -> bottomBarHeight = with(density) { size.height.toDp() } }
                    .navigationBarsPadding()
                    .padding(start = KoelBars.horizontalInset, end = KoelBars.horizontalInset, top = KoelBars.gap),
            ) {
                if (hasSomethingToShow) {
                    MiniPlayer(
                        isCompact = app.dock.isCollapsed,
                        modifier = Modifier.padding(bottom = KoelBars.gap),
                        onOpen = { app.isNowPlayingShown = true },
                    )
                }
                if (isOffline) {
                    ConnectivityBanner()
                } else {
                    // The tabs slide away as a list runs past them, leaving the mini player behind, as iOS does.
                    AnimatedVisibility(
                        visible = !app.dock.isCollapsed || !hasSomethingToShow,
                        enter = slideInVertically { it } + expandVertically(expandFrom = Alignment.Top),
                        exit = slideOutVertically { it } + shrinkVertically(shrinkTowards = Alignment.Top),
                    ) { TabBar() }
                }
            }
        },
    ) { padding ->
        if (isOffline) {
            OfflineDownloads(Modifier.padding(padding))
            return@Scaffold
        }
        val tab = navigator.selectedTab
        tabStates.SaveableStateProvider(tab) {
            tabRetainedValues.LocalRetainedValuesStoreProvider(tab) {
                NavDisplay(
                    backStack = navigator.stack(tab),
                    onBack = { navigator.pop() },
                    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberRetainedValuesNavEntryDecorator()),
                    modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
                    entryProvider = { route -> NavEntry(route) { Destination(route) } },
                )
            }
        }
    }

    val isNowPlayingShown = app.isNowPlayingShown && hasSomethingToShow
    if (isNowPlayingShown) {
        NowPlayingSheet(onDismiss = { app.isNowPlayingShown = false })
    }

    when (val sheet = app.sheet) {
        is AppSheet.Actions -> PlayableActionsSheet(sheet.playable, onDismiss = { app.sheet = null })
        is AppSheet.AddToPlaylist -> AddToPlaylistSheet(sheet.playables, onDismiss = { app.sheet = null })
        is AppSheet.Details -> DetailsSheet(sheet.playable, onDismiss = { app.sheet = null })
        AppSheet.PlaybackSettings -> PlaybackSettingsSheet(onDismiss = { app.sheet = null })
        null -> Unit
    }

    if (!isNowPlayingShown) ToastHost(app.messages, Modifier.padding(bottom = bottomBarHeight + ToastSpacing.aboveBars))
    }
}

/** The tabs, in a pill inset from the screen edges like iOS's floating tab bar, tinted with the playing cover's color. */
@Composable
private fun TabBar() {
    FloatingBar(KoelBars.dockFill, KoelBars.dockShape, Modifier.padding(bottom = KoelBars.gap)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabItem(AppTab.Home, Icons.Default.Home)
            TabItem(AppTab.Library, Icons.Default.LibraryMusic)
            TabItem(AppTab.Search, Icons.Default.Search)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(tab: AppTab, icon: ImageVector) {
    val navigator = LocalAppModel.current.navigator
    val brandColor = LocalBrandColor.current
    val isSelected = navigator.selectedTab == tab
    val tint = if (isSelected) brandColor else Color.White.copy(alpha = 0.54f)
    // iOS gives its search tab no caption: the icon is the field tapping it opens.
    val caption = tab.title.takeIf { tab != AppTab.Search }
    Column(
        Modifier.weight(1f).clickable(onClickLabel = tab.title, onClick = { navigator.select(tab) }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isSelected) {
                Box(Modifier.size(36.dp).background(KoelGlass.fill, KoelBars.indicator))
            }
            // A tab without a caption still needs a name: the caption would have given it one.
            Icon(icon, contentDescription = if (caption == null) tab.title else null, tint = tint)
        }
        // The space is reserved even without a caption, so the icon-only tab lines up with the others.
        Text(
            caption.orEmpty(),
            modifier = Modifier.height(KoelBars.labelHeight),
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 1,
        )
    }
}

/** Keeps what a screen loaded while another screen covers it, its tab is hidden, or the activity is recreated, until it is popped. */
@Composable
private fun <T : Any> rememberRetainedValuesNavEntryDecorator(): NavEntryDecorator<T> {
    val registry = retainRetainedValuesStoreRegistry()
    return remember(registry) {
        NavEntryDecorator(onPop = registry::clearChild) { entry ->
            registry.LocalRetainedValuesStoreProvider(entry.contentKey) { entry.Content() }
        }
    }
}

@Composable
private fun Destination(route: Route) {
    when (route) {
        Route.Home -> HomeScreen()
        Route.Library -> LibraryScreen()
        Route.Search -> SearchScreen()
        Route.Songs -> SongsScreen()
        Route.Albums -> AlbumsScreen()
        Route.Artists -> ArtistsScreen()
        Route.Playlists -> PlaylistsScreen()
        Route.Favorites -> FavoritesScreen()
        Route.Downloads -> DownloadsScreen()
        Route.RecentlyPlayed -> RecentlyPlayedScreen()
        is Route.Album -> AlbumScreen(route.id)
        is Route.Artist -> ArtistScreen(route.id)
        is Route.Playlist -> PlaylistScreen(route.id)
        is Route.Podcast -> PodcastScreen(route.id)
        is Route.ArtistSongs -> ArtistSongsScreen(route.id)
        is Route.Genre -> GenreScreen(route.id, route.name)
        is Route.SearchSongs -> SearchSongsScreen(route.keywords)
        is Route.MediaBrowser -> MediaBrowserScreen(route.folderId, route.name)
        Route.Genres -> GenresScreen()
        Route.Podcasts -> PodcastsScreen()
        Route.RadioStations -> RadioStationsScreen()
    }
}

/** Without a connection, only downloaded songs can play. */
@Composable
private fun OfflineDownloads(modifier: Modifier) {
    Box(modifier) { DownloadsScreen() }
}

/** Under the mini player while offline, like iOS: a quiet notice, then a way back in once the connection returns. */
@Composable
private fun ConnectivityBanner() {
    val app = LocalAppModel.current
    val isRestored by app.connectionRestored.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        if (isRestored) {
            GlassButton("Connection restored! Tap to refresh.", onClick = app::reconnect, icon = Icons.Default.Wifi)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.WifiOff, contentDescription = null, tint = KoelColors.secondaryText, modifier = Modifier.size(16.dp))
                Text("No internet connection", style = MaterialTheme.typography.bodyMedium, color = KoelColors.secondaryText)
            }
        }
    }
}
