package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import phanan.koel.app.R
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.ActionsSheet
import phanan.koel.app.ui.components.ConfirmDialog
import phanan.koel.app.ui.components.FormField
import phanan.koel.app.ui.components.FormFieldKind
import phanan.koel.app.ui.components.FormSheet
import phanan.koel.app.ui.components.MenuAction
import phanan.koel.app.ui.components.PreviewCard
import phanan.koel.app.ui.components.SheetTitle
import phanan.koel.app.ui.components.kindLabel
import phanan.koel.shared.models.Playlist

/** New Playlist when [playlist] is null, otherwise Edit Playlist; both offer a folder when there are folders. */
@Composable
fun PlaylistFormSheet(playlist: Playlist?, onDismiss: () -> Unit, onCreate: (Playlist) -> Unit = {}) {
    val app = LocalAppModel.current
    val folders by app.core.playlistFolders.folders.collectAsStateWithLifecycle()
    val folderField = if (folders.isEmpty()) {
        null
    } else {
        FormField(stringResource(R.string.folder), playlist?.folderId.orEmpty(), kind = FormFieldKind.Picker(listOf("" to stringResource(R.string.no_folder)) + folders.sortedBy { it.name.lowercase() }.map { it.id to it.name }))
    }
    FormSheet(
        title = if (playlist == null) stringResource(R.string.new_playlist) else stringResource(R.string.edit_playlist),
        fields = listOfNotNull(
            FormField(stringResource(R.string.playlist_name), playlist?.name.orEmpty(), isRequired = true),
            FormField(stringResource(R.string.description_optional), playlist?.description.orEmpty(), isSingleLine = false),
            folderField,
        ),
        submitLabel = if (playlist == null) stringResource(R.string.create) else stringResource(R.string.save),
        onDismiss = onDismiss,
    ) { values ->
        val description = values[1].ifBlank { null }
        val folderId = values.getOrNull(2)?.ifBlank { null }
        if (playlist == null) {
            val created = runCatching { app.core.playlists.create(values[0], description, folderId) }.getOrElse { throw Exception(app.texts[R.string.could_not_create_playlist]) }
            app.messages.show(app.texts[R.string.playlist_added])
            onCreate(created)
        } else {
            runCatching { app.core.playlists.update(playlist, values[0], description, folderId) }.getOrElse { throw Exception(app.texts[R.string.could_not_update_playlist]) }
            app.messages.show(app.texts[R.string.playlist_updated])
        }
    }
}

/** A playlist's long-press menu, with its Edit, Move to Folder and Delete flows. */
@Composable
fun PlaylistMenuSheet(playlist: Playlist, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    val actions = app.entityActions
    var shown by remember { mutableStateOf<String?>(null) }
    when (shown) {
        "edit" -> PlaylistFormSheet(playlist, onDismiss)
        "move" -> FolderPickerSheet(playlist, onDismiss) { actions.move(playlist, it) }
        "delete" -> PlaylistDeletion(playlist, onDismiss) { actions.delete(playlist) }
        else -> ActionsSheet(onDismiss, actions.playlistMenu(playlist, onEdit = { shown = "edit" }, onMove = { shown = "move" }, onDelete = { shown = "delete" })) {
            PreviewCard(playlist.cover, playlist.name, stringResource(playlist.kindLabel))
        }
    }
}

@Composable
fun PlaylistDeletion(playlist: Playlist, onDismiss: () -> Unit, onDelete: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.delete_playlist_question),
        message = stringResource(R.string.delete_named_message, playlist.name),
        confirmLabel = stringResource(R.string.delete),
        onDismiss = onDismiss,
        onConfirm = onDelete,
    )
}

@Composable
fun FolderPickerSheet(playlist: Playlist, onDismiss: () -> Unit, onPick: (String?) -> Unit) {
    val app = LocalAppModel.current
    val folders by app.core.playlistFolders.folders.collectAsStateWithLifecycle()
    val options = listOf<Pair<String?, String>>(null to stringResource(R.string.no_folder)) + folders.sortedBy { it.name.lowercase() }.map { it.id to it.name }
    ActionsSheet(
        onDismiss,
        options.map { (id, name) ->
            MenuAction(name, if (playlist.folderId == id) Icons.Default.Check else if (id == null) Icons.Default.FolderOff else Icons.Default.Folder) {
                if (playlist.folderId != id) onPick(id)
            }
        },
    ) {
        SheetTitle(stringResource(R.string.move_to_folder), Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
    }
}

@Composable
fun FolderFormSheet(onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    FormSheet(title = stringResource(R.string.new_folder), fields = listOf(FormField(stringResource(R.string.folder_name), isRequired = true)), submitLabel = stringResource(R.string.create), onDismiss = onDismiss) { (name) ->
        runCatching { app.core.playlistFolders.create(name) }.getOrElse { throw Exception(app.texts[R.string.could_not_create_folder]) }
        app.messages.show(app.texts[R.string.folder_created], icon = Icons.Default.Folder)
    }
}
