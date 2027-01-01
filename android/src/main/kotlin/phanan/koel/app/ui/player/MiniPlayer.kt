package phanan.koel.app.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import phanan.koel.app.R
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.Artwork
import phanan.koel.app.ui.components.ArtworkWithOverlay
import phanan.koel.app.ui.components.FloatingBar
import phanan.koel.app.ui.components.PlayPauseIcon
import phanan.koel.app.ui.components.RowLayout
import phanan.koel.app.ui.components.describedAs
import phanan.koel.app.ui.components.failureMessage
import phanan.koel.app.ui.theme.KoelBars
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.app.ui.theme.KoelType
import phanan.koel.shared.player.PlaybackState

private val ArtworkSize = 30.dp

/**
 * The mini player, in its own floating card above the dock like iOS's tab bar accessory: a rounded,
 * hairline-edged, brand-purple surface. Tapping it opens Now Playing, and while the dock has slid
 * away ([isCompact]) there is no room to spare, so the skip button drops out.
 */
@Composable
fun MiniPlayer(isCompact: Boolean = false, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val app = LocalAppModel.current
    val state by app.core.player.state.collectAsStateWithLifecycle()
    val station = state.radioStation

    val title = station?.let { state.radioStreamTitle ?: it.name } ?: state.current?.title.orEmpty()
    val subtitle = when {
        station == null -> state.current?.subtitle
        state.isBuffering -> stringResource(R.string.connecting)
        state.radioStreamTitle != null -> station.name
        else -> null
    }

    FloatingBar(KoelBars.playerFill, KoelBars.playerShape, modifier) {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = stringResource(R.string.open_now_playing), onClick = onOpen)
                    .padding(horizontal = 12.dp, vertical = if (isCompact) 6.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiniArtwork(station?.logo ?: state.current?.artworkUrl, state)
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyMedium.merge(KoelType.subheadline).copy(fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    subtitle?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall.merge(KoelType.caption), color = KoelColors.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                MiniButton(if (state.isPlaying) stringResource(R.string.pause) else stringResource(R.string.play), { app.core.player.togglePlayPause() }) {
                    PlayPauseIcon(state.isPlaying, size = 24.dp)
                }
                if (!state.isRadioMode && !isCompact) {
                    MiniButton(stringResource(R.string.next), { app.core.player.skipToNext() }) { MiniIcon(Icons.Default.FastForward) }
                }
            }
            state.current?.takeIf { !state.isRadioMode && it.length > 0 }?.let { TrackProgressLine(it.length, Modifier.align(Alignment.BottomCenter)) }
        }
    }
}

/** Ends where the card's corners start to curve, as they would cut off the beginning of a song. */
@Composable
private fun TrackProgressLine(length: Double, modifier: Modifier = Modifier) {
    val position = LocalAppModel.current.core.player.position.collectAsStateWithLifecycle()
    val label = stringResource(R.string.track_progress)
    fun playedFraction() = Scrubbing.playedFraction(position.value, length)

    Canvas(
        modifier
            .padding(horizontal = KoelBars.playerCornerRadius)
            .fillMaxWidth()
            .height(KoelBars.progressLineHeight)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(playedFraction(), 0f..1f)
            },
    ) {
        drawProgressBar(playedFraction(), size.height)
    }
}

/** The cover, dimmed under a warning when playback failed, or under a spinner while buffering. */
@Composable
private fun MiniArtwork(url: String?, state: PlaybackState) {
    ArtworkWithOverlay(
        size = ArtworkSize,
        isOverlaid = state.hasFailed || state.isBuffering,
        scrimAlpha = 0.55f,
        artwork = { Artwork(url, size = ArtworkSize, cornerRadius = RowLayout.artworkCornerRadius) },
    ) {
        if (state.hasFailed) {
            Icon(
                Icons.Default.Warning,
                contentDescription = stringResource(state.failureMessage),
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
        } else {
            CircularProgressIndicator(Modifier.size(14.dp), color = Color.White, strokeWidth = 1.5.dp)
        }
    }
}

@Composable
private fun MiniButton(label: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        Modifier.size(32.dp).clickable(onClick = onClick).describedAs(label),
        contentAlignment = Alignment.Center,
    ) { icon() }
}

@Composable
private fun MiniIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
}
