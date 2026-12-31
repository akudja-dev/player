package phanan.koel.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import phanan.koel.app.R
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.Artwork
import phanan.koel.app.ui.components.ListPlaceholder
import phanan.koel.app.ui.components.PlaceholderAction
import phanan.koel.app.ui.components.PlayableRow
import phanan.koel.app.ui.components.RefreshableListScaffold
import phanan.koel.app.ui.components.RowLayout
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.components.SectionGapAboveRows
import phanan.koel.app.ui.components.SectionSpacing
import phanan.koel.app.ui.components.SectionTitle
import phanan.koel.app.ui.components.SortMenu
import phanan.koel.app.ui.components.SortSetting
import phanan.koel.app.ui.components.SwipeAction
import phanan.koel.app.ui.components.SwipeActions
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.components.rememberSortSetting
import phanan.koel.app.ui.main.Route
import phanan.koel.shared.models.Podcast
import phanan.koel.shared.models.PodcastSortOption
import phanan.koel.shared.models.SortOptions
import phanan.koel.shared.models.SortOrder
import phanan.koel.shared.models.sorted
import phanan.koel.app.ui.components.LibraryRow

@Composable
fun PodcastsScreen() {
    val app = LocalAppModel.current
    val podcasts by app.core.podcasts.podcasts.collectAsStateWithLifecycle()
    val newEpisodes by app.core.overview.recentlyAddedEpisodes.collectAsStateWithLifecycle()
    val loading = rememberLoading { forceRefresh ->
        coroutineScope {
            launch { runCatching { app.core.overview.refresh() } }
            if (forceRefresh) app.core.podcasts.refresh() else app.core.podcasts.fetchAll()
        }
    }
    val actions = app.entityActions
    var isAdding by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<Podcast?>(null) }
    var pendingUnsubscribe by remember { mutableStateOf<Podcast?>(null) }
    var sort by rememberSortSetting("podcasts.sort", SortSetting(PodcastSortOption.LAST_PLAYED.id, SortOrder.DESC))
    val sorted = remember(podcasts, sort) { podcasts.sorted(PodcastSortOption.withId(sort.field).field, sort.order) }

    if (isAdding) AddPodcastSheet(onDismiss = { isAdding = false })
    menuFor?.let { PodcastMenuSheet(it) { menuFor = null } }
    pendingUnsubscribe?.let { podcast -> PodcastUnsubscribe(podcast, { pendingUnsubscribe = null }) { actions.unsubscribe(podcast) } }

    RefreshableListScaffold(
        title = stringResource(R.string.podcasts),
        loading = loading,
        isEmpty = podcasts.isEmpty(),
        placeholder = {
            ListPlaceholder(
                loading,
                emptyTitle = stringResource(R.string.no_podcasts),
                emptyIcon = Icons.Outlined.Mic,
                emptyDescription = stringResource(R.string.no_podcasts_description),
                emptyAction = PlaceholderAction(stringResource(R.string.add_a_podcast)) { isAdding = true },
            )
        },
        actions = {
            SortMenu(SortOptions.podcasts, sort) { sort = it }
            IconButton(onClick = { isAdding = true }) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_podcast)) }
        },
    ) { topPadding ->
        LazyColumn(contentPadding = PaddingValues(top = topPadding, bottom = ScreenBottomPadding)) {
            if (newEpisodes.isNotEmpty()) {
                item(key = "new-episodes") {
                    SectionTitle(stringResource(R.string.new_episodes), Modifier.padding(top = 8.dp, bottom = SectionGapAboveRows))
                }
                items(newEpisodes, key = { "episode-${it.id}" }) { Box(Modifier.animateItem()) { PlayableRow(it) } }
                if (sorted.isNotEmpty()) {
                    item(key = "podcasts-title") {
                        SectionTitle(stringResource(R.string.all_podcasts), Modifier.padding(top = SectionSpacing, bottom = SectionGapAboveRows))
                    }
                }
            }
            items(sorted, key = { it.id }) { podcast ->
                Box(Modifier.animateItem()) {
                    SwipeActions(
                        trailing = if (app.serverActions.offersLibraryChanges) {
                            listOf(SwipeAction.destructive(stringResource(R.string.unsubscribe), Icons.Default.RemoveCircleOutline) { pendingUnsubscribe = podcast })
                        } else {
                            emptyList()
                        },
                    ) {
                        LibraryRow(
                            title = podcast.title,
                            subtitle = podcast.author,
                            titleLines = 2,
                            artwork = { Artwork(podcast.imageUrl, size = RowLayout.artworkSize, cornerRadius = RowLayout.artworkCornerRadius) },
                            onLongClick = { menuFor = podcast },
                        ) { app.navigator.push(Route.Podcast(podcast.id)) }
                    }
                }
            }
        }
    }
}
