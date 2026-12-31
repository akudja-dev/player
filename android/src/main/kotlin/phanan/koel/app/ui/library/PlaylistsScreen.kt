package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import phanan.koel.app.R
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.ConfirmDialog
import phanan.koel.app.ui.components.FormField
import phanan.koel.app.ui.components.FormSheet
import phanan.koel.app.ui.components.ListPlaceholder
import phanan.koel.app.ui.components.MenuAction
import phanan.koel.app.ui.components.MenuItems
import phanan.koel.app.ui.components.OverflowMenu
import phanan.koel.app.ui.components.PlaceholderAction
import phanan.koel.app.ui.components.SwipeAction
import phanan.koel.app.ui.components.SwipeActions
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.components.RefreshableListScaffold
import phanan.koel.app.ui.components.RowLayout
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.main.Route
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.shared.models.Playlist
import phanan.koel.shared.models.PlaylistFolder
import phanan.koel.app.ui.components.LibraryRow

@Composable
fun PlaylistsScreen() {
    val app = LocalAppModel.current
    val store = app.core.playlists
    val folderStore = app.core.playlistFolders
    val playlists by store.playlists.collectAsStateWithLifecycle()
    val folders by folderStore.folders.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val actions = app.entityActions
    val loading = rememberLoading {
        store.fetchAll()
        folderStore.fetchAll()
    }
    var isCreatingPlaylist by remember { mutableStateOf(false) }
    var isCreatingFolder by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<Playlist?>(null) }
    var pendingDeletion by remember { mutableStateOf<Playlist?>(null) }
    var renamingFolder by remember { mutableStateOf<PlaylistFolder?>(null) }
    var removingFolder by remember { mutableStateOf<PlaylistFolder?>(null) }
    var expandedFolders by rememberSaveable { mutableStateOf(emptySet<String>()) }

    if (isCreatingPlaylist) PlaylistFormSheet(null, onDismiss = { isCreatingPlaylist = false })
    if (isCreatingFolder) FolderFormSheet(onDismiss = { isCreatingFolder = false })
    menuFor?.let { PlaylistMenuSheet(it) { menuFor = null } }
    pendingDeletion?.let { playlist -> PlaylistDeletion(playlist, { pendingDeletion = null }) { actions.delete(playlist) } }
    renamingFolder?.let { folder ->
        FormSheet(title = stringResource(R.string.rename_folder), fields = listOf(FormField(stringResource(R.string.folder_name), folder.name, isRequired = true)), onDismiss = { renamingFolder = null }) { (name) ->
            runCatching { folderStore.rename(folder, name) }.getOrElse { throw Exception(app.texts[R.string.could_not_rename_folder]) }
            app.messages.show(app.texts[R.string.folder_renamed])
        }
    }
    removingFolder?.let { folder ->
        ConfirmDialog(
            title = stringResource(R.string.delete_folder_question),
            message = stringResource(R.string.delete_folder_message, folder.name),
            confirmLabel = stringResource(R.string.delete),
            onDismiss = { removingFolder = null },
        ) {
            scope.launch {
                runCatching {
                    folderStore.remove(folder)
                    store.fetchAll()
                }
                    .onSuccess { app.messages.show(app.texts[R.string.folder_deleted], icon = Icons.Default.Delete) }
                    .onFailure { app.messages.showError(message = app.texts[R.string.could_not_delete_folder]) }
            }
        }
    }

    val sortedFolders = remember(folders) { folders.sortedBy { it.name.lowercase() } }
    val folderIds = remember(folders) { folders.map { it.id }.toSet() }
    val playlistsByFolder = remember(playlists) {
        playlists.groupBy { it.folderId }.mapValues { (_, inFolder) -> inFolder.sortedBy { it.name.lowercase() } }
    }
    val loosePlaylists = remember(playlists, folderIds) {
        playlists.filter { it.folderId !in folderIds }.sortedBy { it.name.lowercase() }
    }

    RefreshableListScaffold(
        title = stringResource(R.string.playlists),
        loading = loading,
        isEmpty = playlists.isEmpty() && folders.isEmpty(),
        placeholder = {
            ListPlaceholder(
                loading,
                emptyTitle = stringResource(R.string.no_playlists),
                emptyIcon = Icons.AutoMirrored.Filled.QueueMusic,
                emptyDescription = stringResource(R.string.no_playlists_description),
                emptyAction = PlaceholderAction(stringResource(R.string.create_playlist)) { isCreatingPlaylist = true },
            )
        },
        actions = {
            OverflowMenu(
                listOf(
                    MenuAction(stringResource(R.string.new_playlist), Icons.AutoMirrored.Filled.QueueMusic) { isCreatingPlaylist = true },
                    MenuAction(stringResource(R.string.new_folder), Icons.Default.CreateNewFolder) { isCreatingFolder = true },
                ),
                icon = Icons.Default.Add,
                label = stringResource(R.string.add),
            )
        },
    ) { topPadding ->
        LazyColumn(contentPadding = PaddingValues(top = topPadding, bottom = ScreenBottomPadding)) {
            sortedFolders.forEach { folder ->
                val inFolder = playlistsByFolder[folder.id].orEmpty()
                val isExpanded = folder.id in expandedFolders
                item(key = "folder-${folder.id}") {
                    FolderRow(
                        folder,
                        playlistCount = inFolder.size,
                        isExpanded = isExpanded,
                        onToggle = { expandedFolders = if (isExpanded) expandedFolders - folder.id else expandedFolders + folder.id },
                        onQueue = { actions.queue(inFolder) },
                        onRename = { renamingFolder = folder },
                        onRemove = { removingFolder = folder },
                    )
                }
                if (isExpanded) {
                    items(inFolder, key = { it.id }) { playlist ->
                        Box(Modifier.animateItem()) {
                            SwipeablePlaylistRow(playlist, Modifier.padding(start = 16.dp), onMenu = { menuFor = playlist }, onDelete = { pendingDeletion = playlist })
                        }
                    }
                }
            }
            items(loosePlaylists, key = { it.id }) { playlist ->
                Box(Modifier.animateItem()) {
                    SwipeablePlaylistRow(playlist, onMenu = { menuFor = playlist }, onDelete = { pendingDeletion = playlist })
                }
            }
        }
    }
}

@Composable
private fun SwipeablePlaylistRow(playlist: Playlist, modifier: Modifier = Modifier, onMenu: () -> Unit, onDelete: () -> Unit) {
    val app = LocalAppModel.current
    val actions = app.entityActions
    SwipeActions(
        leading = listOf(SwipeAction.playLast { actions.queue(listOf(playlist)) }),
        trailing = if (app.serverActions.offersDelete(playlist)) listOf(SwipeAction.destructive(stringResource(R.string.delete), Icons.Default.Delete, onDelete)) else emptyList(),
    ) {
        PlaylistRow(playlist, modifier, onLongClick = onMenu) { app.navigator.push(Route.Playlist(playlist.id)) }
    }
}

/** A folder heading: tap to show or hide its playlists, swipe to queue them all, long-press to rename or delete. */
@Composable
private fun FolderRow(
    folder: PlaylistFolder,
    playlistCount: Int,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onQueue: () -> Unit,
    onRename: () -> Unit,
    onRemove: () -> Unit,
) {
    val canChangeFolder = LocalAppModel.current.serverActions.offersLibraryChanges
    var isMenuShown by remember { mutableStateOf(false) }
    Box {
        SwipeActions(leading = listOf(SwipeAction.playLast(onQueue))) {
            LibraryRow(
                title = folder.name,
                subtitle = pluralStringResource(R.plurals.playlists, playlistCount, playlistCount),
                artwork = {
                    Box(Modifier.size(RowLayout.artworkSize), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Folder, contentDescription = null, tint = KoelColors.secondaryText, modifier = Modifier.size(26.dp))
                    }
                },
                trailing = {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) stringResource(R.string.collapse) else stringResource(R.string.expand),
                        tint = KoelColors.faintText,
                        modifier = Modifier.size(22.dp).rotate(if (isExpanded) 0f else -90f),
                    )
                },
                showsChevron = false,
                onLongClick = if (canChangeFolder) ({ isMenuShown = true }) else null,
                onClick = onToggle,
            )
        }
        DropdownMenu(expanded = isMenuShown, onDismissRequest = { isMenuShown = false }) {
            MenuItems(
                listOf(
                    MenuAction(stringResource(R.string.rename_menu_item), Icons.Default.Edit, onClick = onRename),
                    MenuAction(stringResource(R.string.delete), Icons.Default.Delete, isDestructive = true, onClick = onRemove),
                ),
            ) { isMenuShown = false }
        }
    }
}
