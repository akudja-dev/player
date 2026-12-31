package phanan.koel.app.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import phanan.koel.app.R
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.Artwork
import phanan.koel.app.ui.components.ContentUnavailable
import phanan.koel.app.ui.components.HtmlText
import phanan.koel.app.ui.components.LoadingSpinner
import phanan.koel.app.ui.components.RowLayout
import phanan.koel.app.ui.components.SegmentedTabs
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.app.ui.theme.KoelType
import phanan.koel.shared.models.Episode
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.Song
import phanan.koel.shared.stores.AlbumInfo

/**
 * Artist and album information for songs; the description for episodes. Opens half
 * way up and can be pulled to full height, like the iOS sheet's medium and large sizes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsSheet(playable: Playable, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = Color.Black,
    ) {
        Column(Modifier.fillMaxSize()) {
            DetailsHeader(playable)
            when (playable) {
                is Song -> SongDetails(playable)
                is Episode -> InfoScroll { HtmlText(playable.description) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
/** The cover with the title and artist beside it, like Apple Music's sheets. */
@Composable
private fun DetailsHeader(playable: Playable) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(RowLayout.artworkTextGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(playable.artworkUrl, size = 56.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                playable.title,
                style = MaterialTheme.typography.titleMedium.merge(KoelType.headline),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(playable.subtitle, color = KoelColors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SongDetails(song: Song) {
    var pane by rememberSaveable { mutableIntStateOf(0) }
    SegmentedTabs(listOf(stringResource(R.string.artist), stringResource(R.string.album)), selectedIndex = pane, onSelect = { pane = it }, modifier = Modifier.padding(16.dp))
    when (pane) {
        0 -> ArtistPane(song)
        else -> AlbumPane(song)
    }
}

@Composable
private fun ArtistPane(song: Song) {
    val app = LocalAppModel.current
    val biography by produceState<Result<String>?>(null, song.artistId) {
        value = runCatching { app.core.mediaInfo.fetchForArtist(song.artistId).biography }
    }
    InfoPane(biography, emptyTitle = stringResource(R.string.no_artist_information_available), isEmpty = { it.isBlank() }) { HtmlText(it) }
}

@Composable
private fun AlbumPane(song: Song) {
    val app = LocalAppModel.current
    val info by produceState<Result<AlbumInfo>?>(null, song.albumId) {
        value = runCatching { app.core.mediaInfo.fetchForAlbum(song.albumId) }
    }
    InfoPane(info, emptyTitle = stringResource(R.string.no_album_information_available), isEmpty = { it.information.isBlank() && it.tracks.isEmpty() }) { album ->
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            if (album.information.isNotBlank()) HtmlText(album.information)
            if (album.tracks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.tracks), style = MaterialTheme.typography.titleMedium.merge(KoelType.headline))
                    val trackStyle = MaterialTheme.typography.bodyMedium.merge(KoelType.subheadline).copy(fontFeatureSettings = "tnum")
                    album.tracks.forEachIndexed { index, track ->
                        Row {
                            Text("${index + 1}", style = trackStyle, color = KoelColors.secondaryText, modifier = Modifier.width(28.dp))
                            Text(track.title, style = trackStyle, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text(track.length.toDouble().playbackTime, style = trackStyle, color = KoelColors.secondaryText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> InfoPane(result: Result<T>?, emptyTitle: String, isEmpty: (T) -> Boolean, content: @Composable (T) -> Unit) {
    val value = result?.getOrNull()
    when {
        result == null -> LoadingSpinner(Modifier.fillMaxSize())
        value == null || isEmpty(value) -> ContentUnavailable(emptyTitle, Icons.Outlined.Info)
        else -> InfoScroll { content(value) }
    }
}

@Composable
private fun InfoScroll(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) { content() }
}
