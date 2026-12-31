package phanan.koel.app.ui.library

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicExternalOn
import androidx.compose.material.icons.outlined.Piano
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import phanan.koel.app.R
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.ArtworkCard
import phanan.koel.app.ui.components.Chevron
import phanan.koel.app.ui.components.PlayableRow
import phanan.koel.app.ui.components.RowInsets
import phanan.koel.app.ui.components.SectionContentGap
import phanan.koel.app.ui.components.SectionGapAboveRows
import phanan.koel.app.ui.components.SectionSpacing
import phanan.koel.app.ui.components.SectionTitle
import phanan.koel.app.ui.components.ScreenScaffold
import phanan.koel.app.ui.components.rowDivider
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.main.AppTab
import phanan.koel.app.ui.main.Route
import phanan.koel.app.ui.theme.LocalBrandColor
import phanan.koel.app.ui.theme.KoelType
import phanan.koel.shared.models.Album
import phanan.koel.shared.session.Feature

/** The rows at the top of the Library tab, in Flutter's order. */
enum class LibraryDestination(@get:StringRes val title: Int, val icon: ImageVector, val route: Route) {
    Songs(R.string.songs, Icons.Default.MusicNote, Route.Songs),
    Favorites(R.string.favorites, Icons.Outlined.FavoriteBorder, Route.Favorites),
    Playlists(R.string.playlists, Icons.AutoMirrored.Filled.QueueMusic, Route.Playlists),
    Artists(R.string.artists, Icons.Outlined.MicExternalOn, Route.Artists),
    Albums(R.string.albums, Icons.Outlined.AutoAwesomeMotion, Route.Albums),
    Genres(R.string.genres, Icons.Outlined.Piano, Route.Genres),
    Podcasts(R.string.podcasts, Icons.Outlined.Mic, Route.Podcasts),
    Radio(R.string.radio, Icons.Default.CellTower, Route.RadioStations),
    Downloads(R.string.downloaded, Icons.Outlined.ArrowCircleDown, Route.Downloads),
    MediaBrowser(R.string.media_browser, Icons.Outlined.AccountTree, Route.MediaBrowser(folderId = null, name = ""));

    companion object {
        /** Podcasts, radio and the media browser only show when the server has them; offline, only downloads can play. */
        fun visible(supportsPodcasts: Boolean, supportsRadio: Boolean, usesMediaBrowser: Boolean, isOffline: Boolean): List<LibraryDestination> =
            if (isOffline) {
                listOf(Downloads)
            } else {
                entries.filter { (it != Podcasts || supportsPodcasts) && (it != Radio || supportsRadio) && (it != MediaBrowser || usesMediaBrowser) }
            }
    }
}

@Composable
fun LibraryScreen() {
    val app = LocalAppModel.current
    val destinations = LibraryDestination.visible(
        supportsPodcasts = app.core.session.supports(Feature.PODCASTS),
        supportsRadio = app.core.session.supports(Feature.RADIO_STATIONS),
        usesMediaBrowser = app.core.session.usesMediaBrowser,
        isOffline = app.isOffline,
    )
    val recentlyAddedAlbums by app.core.overview.recentlyAddedAlbums.collectAsStateWithLifecycle()
    val mostPlayedSongs by app.core.overview.mostPlayedSongs.collectAsStateWithLifecycle()
    var albumMenu by remember { mutableStateOf<Album?>(null) }

    albumMenu?.let { AlbumMenuSheet(it) { albumMenu = null } }

    LaunchedEffect(app.isOffline) {
        if (!app.isOffline && recentlyAddedAlbums.isEmpty()) runCatching { app.core.overview.refresh() }
    }

    ScreenScaffold(title = stringResource(AppTab.Library.title)) { padding ->
        LazyColumn(contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = ScreenBottomPadding)) {
            items(destinations, key = { it.name }) { destination ->
                Row(
                    Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .clickable { app.navigator.push(destination.route) }
                        .rowDivider(RowInsets.icon)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(destination.icon, contentDescription = null, tint = LocalBrandColor.current, modifier = Modifier.size(24.dp))
                    Text(stringResource(destination.title), fontSize = KoelType.title3.fontSize, modifier = Modifier.weight(1f))
                    Chevron()
                }
            }
            if (!app.isOffline && recentlyAddedAlbums.isNotEmpty()) {
                item(key = "recently-added") {
                    Box(Modifier.animateItem()) { RecentlyAddedAlbums(recentlyAddedAlbums) { albumMenu = it } }
                }
            }
            if (!app.isOffline && mostPlayedSongs.isNotEmpty()) {
                item(key = "most-played") {
                    Box(Modifier.animateItem()) {
                        SectionTitle(stringResource(R.string.most_played_albums), Modifier.padding(top = SectionSpacing, bottom = SectionGapAboveRows))
                    }
                }
                items(mostPlayedSongs, key = { "most-played-${it.id}" }) { Box(Modifier.animateItem()) { PlayableRow(it) } }
            }
        }
    }
}

/** The albums added last, in a grid like the Albums screen. */
@Composable
private fun RecentlyAddedAlbums(albums: List<Album>, onLongClick: (Album) -> Unit) {
    val app = LocalAppModel.current

    Column(Modifier.padding(top = SectionSpacing)) {
        SectionTitle(stringResource(R.string.recently_added), Modifier.padding(bottom = SectionContentGap))
        BoxWithConstraints(Modifier.padding(horizontal = 16.dp)) {
            val columnCount = AlbumGrid.columnCount(maxWidth)
            Column(verticalArrangement = Arrangement.spacedBy(AlbumGrid.rowSpacing)) {
                albums.chunked(columnCount).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(AlbumGrid.spacing)) {
                        row.forEach { album ->
                            ArtworkCard(album.cover, album.name, Modifier.weight(1f), subtitle = album.artistName, size = null, onLongClick = { onLongClick(album) }) {
                                app.navigator.push(Route.Album(album.id))
                            }
                        }
                        repeat(columnCount - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
