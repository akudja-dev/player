package phanan.koel.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import phanan.koel.app.AppSheet
import phanan.koel.app.R
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.app.ui.theme.KoelType
import phanan.koel.shared.models.Playable
import phanan.koel.shared.models.Song

/**
 * The long-press and "…" menu for a song or episode, laid out like the iOS context menu: a compact
 * preview, then Favorite, Details and Download side by side, then the rest in groups.
 */
@Composable
fun PlayableActionsSheet(playable: Playable, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    val actions = app.actions
    val state by app.core.player.state.collectAsStateWithLifecycle()
    val user by app.core.auth.currentUser.collectAsStateWithLifecycle()
    val downloaded by app.core.downloads.downloadedIds.collectAsStateWithLifecycle()
    val downloading by app.core.downloads.downloading.collectAsStateWithLifecycle()
    val isCurrent = state.current?.id == playable.id
    val isQueued = state.queue.any { it.id == playable.id }
    val serverActions = app.serverActions
    val song = playable as? Song
    val canDeleteSong = song != null && serverActions.offersDelete(song, canManageSongs = user?.canManageSongs == true)
    var isConfirmingDeletion by remember { mutableStateOf(false) }

    if (isConfirmingDeletion && song != null) {
        SongDeletion(song, onDismiss) { actions.deleteFromLibrary(song) }
        return
    }

    fun run(action: () -> Unit) {
        onDismiss()
        action()
    }

    fun leaveNowPlaying(action: () -> Unit) {
        app.isNowPlayingShown = false
        action()
    }

    val queueActions = buildList {
        if (!isCurrent) {
            add(MenuAction(stringResource(R.string.play_next), Icons.AutoMirrored.Filled.PlaylistPlay) { actions.playNext(playable) })
            add(MenuAction(stringResource(R.string.play_last), Icons.AutoMirrored.Filled.QueueMusic) { actions.playLast(playable) })
        }
        if (isQueued) add(MenuAction(stringResource(R.string.remove_from_queue), Icons.Default.RemoveCircleOutline) { actions.removeFromQueue(playable) })
    }
    val navigationActions = buildList {
        if (serverActions.offersServerLookups) {
            playable.albumLink?.let { album ->
                add(MenuAction(app.texts[album.goToLabel], Icons.Default.LibraryMusic, startsSection = true) { leaveNowPlaying { actions.goTo(album) } })
            }
            val creator = playable.creatorLink
            add(MenuAction(app.texts[creator.goToLabel], Icons.Default.Mic, startsSection = isEmpty()) { leaveNowPlaying { actions.goTo(creator) } })
        }
        if (serverActions.offersLibraryChanges) {
            add(MenuAction(stringResource(R.string.add_to_a_playlist_menu_item), Icons.AutoMirrored.Filled.PlaylistAdd, startsSection = isEmpty()) {
                app.sheet = AppSheet.AddToPlaylist(listOf(playable))
            })
        }
        if (canDeleteSong) {
            add(MenuAction(stringResource(R.string.delete_from_library), Icons.Default.Delete, isDestructive = true, startsSection = true, opensFollowUp = true) {
                isConfirmingDeletion = true
            })
        }
    }

    ActionsSheet(
        onDismiss,
        queueActions + navigationActions,
        accessory = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (serverActions.offersLibraryChanges) {
                    QuickAction(
                        if (playable.favorite) stringResource(R.string.undo_favorite) else stringResource(R.string.favorite),
                        if (playable.favorite) Icons.Default.HeartBroken else Icons.Default.FavoriteBorder,
                    ) { run { actions.toggleFavorite(playable) } }
                }
                QuickAction(stringResource(R.string.details), Icons.Outlined.Info) { run { app.sheet = AppSheet.Details(playable) } }
                if (playable.id in downloaded) {
                    QuickAction(stringResource(R.string.remove_download), Icons.Outlined.RemoveCircleOutline, isDestructive = true) { run { actions.removeDownload(playable) } }
                } else if (serverActions.offersServerLookups) {
                    QuickAction(stringResource(R.string.download), Icons.Outlined.ArrowCircleDown, isEnabled = playable.id !in downloading) {
                        run { actions.download(playable) }
                    }
                }
            }
        },
    ) {
        PreviewCard(playable.artworkUrl, playable.title, "${playable.subtitle} • ${playable.collectionName}")
    }
}

/** The song menu warns that the file goes with it, since servers delete both. */
@Composable
fun SongDeletion(song: Song, onDismiss: () -> Unit, onDelete: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.delete_from_library_question),
        message = stringResource(R.string.delete_song_message, song.title),
        confirmLabel = stringResource(R.string.delete),
        onDismiss = onDismiss,
        onConfirm = onDelete,
    )
}

/** The compact card on top of a long-press menu: cover on the left, title and subtitle beside it. */
@Composable
fun PreviewCard(artworkUrl: String?, title: String, subtitle: String?, isCircular: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(artworkUrl, size = 88.dp, cornerRadius = 8.dp, isCircle = isCircular)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.merge(KoelType.headline),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(it, color = KoelColors.secondaryText, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun RowScope.QuickAction(
    label: String,
    icon: ImageVector,
    isEnabled: Boolean = true,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val color = if (isDestructive) KoelColors.destructiveSwipe else KoelColors.text
    Column(
        Modifier
            .weight(1f)
            .background(KoelColors.placeholder, RoundedCornerShape(12.dp))
            .clickable(enabled = isEnabled, onClick = onClick)
            .alpha(if (isEnabled) 1f else 0.38f)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
