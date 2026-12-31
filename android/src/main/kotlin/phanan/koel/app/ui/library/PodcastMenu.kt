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
import phanan.koel.app.ui.components.FormSheet
import phanan.koel.app.ui.components.PreviewCard
import phanan.koel.app.ui.components.podcastAddFailure
import phanan.koel.shared.models.Podcast
import phanan.koel.shared.util.isWebUrl

/** A podcast's long-press menu, with its Unsubscribe confirmation. */
@Composable
fun PodcastMenuSheet(podcast: Podcast, onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    val actions = app.entityActions
    var isConfirming by remember { mutableStateOf(false) }
    if (isConfirming) {
        PodcastUnsubscribe(podcast, onDismiss) { actions.unsubscribe(podcast) }
        return
    }
    ActionsSheet(onDismiss, actions.podcastMenu(podcast, onUnsubscribe = { isConfirming = true })) {
        PreviewCard(podcast.imageUrl, podcast.title, podcast.author)
    }
}

@Composable
fun PodcastUnsubscribe(podcast: Podcast, onDismiss: () -> Unit, onUnsubscribe: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.unsubscribe_question),
        message = stringResource(R.string.unsubscribe_message, podcast.title),
        confirmLabel = stringResource(R.string.unsubscribe),
        onDismiss = onDismiss,
        onConfirm = onUnsubscribe,
    )
}

@Composable
fun AddPodcastSheet(onDismiss: () -> Unit) {
    val app = LocalAppModel.current
    FormSheet(
        title = stringResource(R.string.add_podcast),
        fields = listOf(FormField(stringResource(R.string.podcast_rss_url), isRequired = true, keyboardType = KeyboardType.Uri)),
        submitLabel = stringResource(R.string.add),
        onDismiss = onDismiss,
    ) { (url) ->
        if (!url.isWebUrl) throw Exception(app.texts[R.string.enter_a_valid_http_or_https_address])
        runCatching { app.core.podcasts.add(url) }.getOrElse { throw Exception(app.texts[podcastAddFailure(it)]) }
        app.messages.show(app.texts[R.string.podcast_added])
    }
}
