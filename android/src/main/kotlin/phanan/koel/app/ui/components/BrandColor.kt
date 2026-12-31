package phanan.koel.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.map
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.app.ui.theme.LocalBrandColor
import phanan.koel.shared.player.PlaybackState

private val PlaybackState.shownArtworkUrl: String? get() = radioStation?.logo ?: current?.artworkUrl

/** Follows what's playing and publishes its cover color as [LocalBrandColor], as the iOS app does. */
@Composable
fun ProvideNowPlayingBrandColor(content: @Composable () -> Unit) {
    val app = LocalAppModel.current
    val player = app.core.player
    // Only the artwork decides the brand color, so watch just its URL. This wraps the whole app, so
    // recomposing it on every unrelated player-state change would be wasted work.
    val initialArtworkUrl = remember(player) { player.state.value.shownArtworkUrl }
    val artworkUrl by remember(player) { player.state.map { it.shownArtworkUrl } }.collectAsStateWithLifecycle(initialArtworkUrl)
    val coverColor by rememberCoverColor(artworkUrl)
    val brandColor = lerp(KoelColors.highlight, coverColor.copy(alpha = 1f), coverColor.alpha)
    CompositionLocalProvider(LocalBrandColor provides brandColor, content = content)
}
