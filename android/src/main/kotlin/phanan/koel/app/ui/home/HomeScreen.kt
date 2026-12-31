package phanan.koel.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import phanan.koel.app.AppSheet
import phanan.koel.app.R
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.CardCarousel
import phanan.koel.app.ui.components.title
import phanan.koel.app.ui.library.AlbumCard
import phanan.koel.app.ui.library.ArtistCard
import phanan.koel.app.ui.library.PlayableCard
import phanan.koel.app.ui.player.PlaybackSettingsEntry
import phanan.koel.app.ui.components.Artwork
import phanan.koel.app.ui.components.ConfirmDialog
import phanan.koel.app.ui.components.ListPlaceholder
import phanan.koel.app.ui.components.MenuAction
import phanan.koel.app.ui.components.MenuItems
import phanan.koel.app.ui.components.RefreshableListScaffold
import phanan.koel.app.ui.components.SectionSpacing
import phanan.koel.app.ui.components.PlayableRow
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.components.ToggleMenuItem
import phanan.koel.app.ui.library.RemoveAllDownloadsConfirmation
import phanan.koel.app.ui.main.AppTab
import phanan.koel.app.ui.main.Route
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.shared.ui.HomeBlock

@Composable
fun HomeScreen() {
    val app = LocalAppModel.current
    val overview = app.core.overview
    val user by app.core.auth.currentUser.collectAsStateWithLifecycle()
    val recentlyPlayed by app.core.recentlyPlayed.items.collectAsStateWithLifecycle()
    val serverInfo by app.core.session.serverInfo.collectAsStateWithLifecycle()
    val blocks = HomeBlock.ordered(user?.preferences?.homeBlocksOrder.orEmpty())
    val blockItems = blocks.associateWith { block -> block.collectItems(overview) }
    val isEmpty = recentlyPlayed.isEmpty() && blockItems.values.all { it.isEmpty }
    val loading = rememberLoading { forceRefresh ->
        runCatching { overview.refresh() }
            .onFailure { if (forceRefresh && !isEmpty) app.messages.showError() }
            .getOrThrow()
    }

    RefreshableListScaffold(
        title = stringResource(AppTab.Home.title),
        loading = loading,
        isEmpty = isEmpty,
        placeholder = {
            ListPlaceholder(
                loading,
                emptyTitle = stringResource(R.string.no_activities_yet),
                emptyIcon = Icons.Default.MusicNote,
                emptyDescription = stringResource(R.string.pull_down_to_refresh_this_screen),
            )
        },
        actions = {
            IconButton(onClick = { app.navigator.push(Route.RecentlyPlayed) }) {
                Icon(Icons.Outlined.Schedule, contentDescription = stringResource(R.string.recently_played))
            }
            ProfileMenu()
        },
    ) { topPadding ->
        LazyColumn(
            contentPadding = PaddingValues(top = topPadding + 8.dp, bottom = ScreenBottomPadding),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            if (recentlyPlayed.isNotEmpty()) {
                item(key = "recent") {
                    Box(Modifier.animateItem()) {
                        Column { recentlyPlayed.take(4).forEach { PlayableRow(it, hasQueueSwipes = false) } }
                    }
                }
            }
            if (serverInfo?.usesMoodMixes == true) item(key = "mood-mixes") { Box(Modifier.animateItem()) { MoodMixSection() } }
            blocks.forEach { block ->
                val items = blockItems.getValue(block)
                if (!items.isEmpty) item(key = block.name) { Box(Modifier.animateItem()) { BlockShelf(block, items) } }
            }
        }
    }
}

@Composable
private fun BlockShelf(block: HomeBlock, items: HomeBlockItems) {
    val app = LocalAppModel.current
    val onShowAll = { app.navigator.push(block.seeAll) }
    when (items) {
        is HomeBlockItems.Songs -> CardCarousel(stringResource(block.title), items.playables, key = { it.id }, onShowAll = onShowAll) { PlayableCard(it) }
        is HomeBlockItems.Albums -> CardCarousel(stringResource(block.title), items.albums, key = { it.id }, onShowAll = onShowAll) { AlbumCard(it) }
        is HomeBlockItems.Artists -> CardCarousel(stringResource(block.title), items.artists, key = { it.id }, onShowAll = onShowAll) { ArtistCard(it) }
    }
}

/** The avatar on Home: who is logged in, the media scan, Playback Settings, Remove All Downloads and Log out. */
@Composable
private fun ProfileMenu() {
    val app = LocalAppModel.current
    val user by app.core.auth.currentUser.collectAsStateWithLifecycle()
    val downloaded by app.core.downloads.downloadedIds.collectAsStateWithLifecycle()
    val serverInfo by app.core.session.serverInfo.collectAsStateWithLifecycle()
    val isScanning by app.core.librarySync.syncing.collectAsStateWithLifecycle()
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var isConfirmingLogOut by rememberSaveable { mutableStateOf(false) }
    var isConfirmingRemoveDownloads by rememberSaveable { mutableStateOf(false) }
    // Only a server that names its media folder to this user can be asked to scan it.
    val canScan = serverInfo?.mediaPath != null && !app.isOffline

    Box {
        IconButton(onClick = { isOpen = true }) {
            val avatar = user?.avatar
            if (avatar.isNullOrBlank()) {
                Icon(Icons.Default.AccountCircle, contentDescription = stringResource(R.string.profile))
            } else {
                Artwork(avatar, size = 30.dp, isCircle = true)
            }
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            user?.let {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(it.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = KoelColors.secondaryText)
                    Text(it.email, style = MaterialTheme.typography.labelMedium, color = KoelColors.secondaryText)
                }
                HorizontalDivider(color = KoelColors.hairline)
            }
            MenuItems(
                listOf(
                    MenuAction(stringResource(PlaybackSettingsEntry.label), PlaybackSettingsEntry.icon) { app.sheet = AppSheet.PlaybackSettings },
                ),
            ) { isOpen = false }
            if (canScan) {
                HorizontalDivider(color = KoelColors.hairline)
                MenuItems(
                    listOf(
                        MenuAction(
                            if (isScanning) stringResource(R.string.scanning_media_library) else stringResource(R.string.scan_media_library),
                            Icons.Outlined.ManageSearch,
                            isEnabled = !isScanning,
                        ) { app.core.librarySync.syncNow() },
                    ),
                ) {}
                ToggleMenuItem(
                    stringResource(R.string.sync_on_launch),
                    isOn = app.syncsLibraryOnLaunch,
                    onToggle = { app.syncsLibraryOnLaunch = it },
                )
            }
            MenuItems(
                listOf(
                    MenuAction(stringResource(R.string.remove_all_downloads), Icons.Outlined.DownloadForOffline, isDestructive = true, isEnabled = downloaded.isNotEmpty(), startsSection = true) {
                        isConfirmingRemoveDownloads = true
                    },
                    MenuAction(stringResource(R.string.log_out), Icons.AutoMirrored.Filled.Logout, isDestructive = true) { isConfirmingLogOut = true },
                ),
            ) { isOpen = false }
        }
    }

    if (isConfirmingLogOut) {
        ConfirmDialog(title = stringResource(R.string.log_out_question), confirmLabel = stringResource(R.string.confirm), onDismiss = { isConfirmingLogOut = false }) {
            app.logOut()
        }
    }
    if (isConfirmingRemoveDownloads) RemoveAllDownloadsConfirmation { isConfirmingRemoveDownloads = false }
}
