package phanan.koel.app.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import phanan.koel.app.R
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.ActionsSheet
import phanan.koel.app.ui.components.FormField
import phanan.koel.app.ui.components.FormSheet
import phanan.koel.app.ui.components.PreviewCard
import phanan.koel.shared.models.Album
import phanan.koel.shared.util.YearInput

/** An album's long-press menu, with its Edit sheet. */
@Composable
fun AlbumMenuSheet(album: Album, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    var isEditing by remember { mutableStateOf(false) }
    if (isEditing) {
        AlbumEditSheet(album, onDismiss = onDismiss)
        return
    }
    ActionsSheet(onDismiss, app.entityActions.albumMenu(album, onEdit = { isEditing = true })) {
        PreviewCard(album.cover, album.name, album.artistName)
    }
}

@Composable
fun AlbumEditSheet(album: Album, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    FormSheet(
        title = stringResource(R.string.edit_album),
        fields = listOf(
            FormField(stringResource(R.string.album_name), album.name, isRequired = true),
            FormField(stringResource(R.string.year_optional), album.year?.toString().orEmpty(), keyboardType = KeyboardType.Number, sanitize = YearInput::sanitized),
        ),
        onDismiss = onDismiss,
    ) { (name, year) ->
        runCatching { app.core.albums.update(album, name, YearInput.value(year)) }
            .getOrElse { throw Exception(app.texts[R.string.could_not_update_album]) }
        app.messages.show(app.texts[R.string.album_updated])
    }
}
