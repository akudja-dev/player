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
import phanan.koel.app.ui.components.ConfirmDialog
import phanan.koel.app.ui.components.FormField
import phanan.koel.app.ui.components.FormFieldKind
import phanan.koel.app.ui.components.FormSheet
import phanan.koel.app.ui.components.PreviewCard
import phanan.koel.shared.models.RadioStation
import phanan.koel.shared.util.isWebUrl

/** New Station when [station] is null, otherwise Edit Station. */
@Composable
fun RadioStationFormSheet(station: RadioStation?, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    FormSheet(
        title = if (station == null) stringResource(R.string.new_station) else stringResource(R.string.edit_station),
        fields = listOf(
            FormField(stringResource(R.string.station_name), station?.name.orEmpty(), isRequired = true),
            FormField(stringResource(R.string.stream_url), station?.url.orEmpty(), isRequired = true, keyboardType = KeyboardType.Uri),
            FormField(stringResource(R.string.description_optional), station?.description.orEmpty(), isSingleLine = false),
            FormField(stringResource(R.string.accessible_to_all_users), (station?.isPublic ?: false).toString(), kind = FormFieldKind.Toggle),
        ),
        submitLabel = if (station == null) stringResource(R.string.add) else stringResource(R.string.save),
        onDismiss = onDismiss,
    ) { (name, url, description, isPublic) ->
        if (!url.isWebUrl) throw Exception(app.texts[R.string.enter_a_valid_http_or_https_stream])
        val stations = app.core.radioStations
        if (station == null) {
            runCatching { stations.create(name, url, description.ifBlank { null }, isPublic.toBoolean()) }.getOrElse { throw Exception(app.texts[R.string.could_not_add_station]) }
            app.messages.show(app.texts[R.string.station_added])
        } else {
            runCatching { stations.update(station, name, url, description.ifBlank { null }, isPublic.toBoolean()) }.getOrElse { throw Exception(app.texts[R.string.could_not_update_station]) }
            if (app.core.player.state.value.radioStation?.id == station.id) {
                stations.byId(station.id)?.let(app.core.player::refreshRadioStation)
            }
            app.messages.show(app.texts[R.string.station_updated])
        }
    }
}

/** A station's long-press menu, with its Edit sheet and Delete confirmation. */
@Composable
fun RadioStationMenuSheet(station: RadioStation, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    val actions = app.entityActions
    var shown by remember { mutableStateOf<String?>(null) }
    when (shown) {
        "edit" -> RadioStationFormSheet(station, onDismiss)
        "delete" -> RadioStationDeletion(station, onDismiss) { actions.delete(station) }
        else -> ActionsSheet(onDismiss, actions.stationMenu(station, onEdit = { shown = "edit" }, onDelete = { shown = "delete" })) {
            PreviewCard(station.logo, station.name, station.description)
        }
    }
}

@Composable
fun RadioStationDeletion(station: RadioStation, onDismiss: () -> Unit, onDelete: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.delete_station_question),
        message = stringResource(R.string.delete_named_message, station.name),
        confirmLabel = stringResource(R.string.delete),
        onDismiss = onDismiss,
        onConfirm = onDelete,
    )
}
