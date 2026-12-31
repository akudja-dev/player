package phanan.koel.app.widgets

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.graphics.Color
import phanan.koel.app.KoelApplication
import phanan.koel.app.LaunchAction
import phanan.koel.app.R
import phanan.koel.app.ui.theme.KoelColors

/** What's playing, with play/pause and skip, on the home screen. */
class NowPlayingWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshots = (context.applicationContext as KoelApplication).app.widgetSnapshot
        val preloaded = WidgetArtwork.preload(context, listOf(snapshots.value.nowPlaying?.artworkUrl))

        provideContent {
            val nowPlaying = snapshots.collectAsState().value.nowPlaying
            val cover = rememberWidgetCovers(context, listOf(nowPlaying?.artworkUrl), preloaded)[nowPlaying?.artworkUrl]
            val backdrop = remember(cover) { WidgetArtwork.backdrop(context, cover) }
            WidgetChrome(backdrop, GlanceModifier.clickable(actionStartActivity(LaunchAction.OpenNowPlaying.intent(LocalContext.current)))) {
                when {
                    nowPlaying == null -> NothingPlaying()
                    LocalSize.current.width >= MediumWidth -> Medium(nowPlaying, cover)
                    else -> Small(nowPlaying, cover)
                }
            }
        }
    }
}

/** The covers and buttons, sized as iOS has them, with the gaps the two layouts are built from. */
private val SmallCover = 64.dp
private val MinCover = 32.dp
private val ButtonSize = 40.dp
private val ButtonGap = 12.dp
private val CoverGap = 14.dp
private val MinGap = 8.dp

/** Both buttons side by side: play and skip with the gap between them. */
private val ButtonRow = ButtonSize * 2 + ButtonGap

/** The narrowest widget that shows the medium arrangement without crowding. */
private val MediumWidth = 340.dp

@Composable
private fun Small(nowPlaying: WidgetSnapshot.NowPlaying, cover: Bitmap?) {
    val contentWidth = LocalSize.current.width - WidgetPadding * 2
    // The skip button joins play once both buttons still leave the cover its least size; below that
    // the row keeps play alone and the cover stays as it is. The least cover is small on purpose:
    // a phone that reports the widget's size in units of its own can make a 3 cell widget look
    // narrow to this maths, and the button is wanted at 3 cells on every one of them.
    val skipRoom = contentWidth - ButtonRow - MinGap
    val hasSkip = !nowPlaying.isRadio && skipRoom >= MinCover
    val coverSize = if (hasSkip) minOf(SmallCover, skipRoom) else SmallCover
    Column(GlanceModifier.fillMaxWidth().fillMaxHeight()) {
        Row(GlanceModifier.fillMaxWidth()) {
            WidgetCover(cover, null, GlanceModifier.size(coverSize))
            Spacer(GlanceModifier.defaultWeight())
            PlayPauseButton(nowPlaying.isPlaying)
            if (hasSkip) {
                Spacer(GlanceModifier.width(ButtonGap))
                SkipButton()
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        Titles(nowPlaying)
    }
}

@Composable
private fun Medium(nowPlaying: WidgetSnapshot.NowPlaying, cover: Bitmap?) {
    // The cover is square and takes the height, but never so much of the width that the titles and
    // the buttons beside it have to crowd: on a 4 cell wide widget the row is narrower than tall.
    val coverSize = minOf(
        LocalSize.current.height - WidgetPadding * 2,
        LocalSize.current.width - WidgetPadding * 2 - CoverGap - ButtonRow,
    )
    Row(GlanceModifier.fillMaxWidth().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
        WidgetCover(cover, null, GlanceModifier.size(coverSize), cornerRadius = 10)
        Spacer(GlanceModifier.width(CoverGap))
        Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
            Titles(nowPlaying)
            Spacer(GlanceModifier.defaultWeight())
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayPauseButton(nowPlaying.isPlaying)
                if (!nowPlaying.isRadio) {
                    Spacer(GlanceModifier.width(ButtonGap))
                    SkipButton()
                }
            }
        }
    }
}

/** The skip button, wearing the same circle as play so the two read as one pair. */
@Composable
private fun SkipButton() {
    ControlButton(
        R.drawable.ic_skip_next,
        LocalContext.current.getString(R.string.next),
        actionStartActivity(WidgetActionActivity.skipNext(LocalContext.current)),
        hasBackground = true,
    )
}

@Composable
private fun Titles(nowPlaying: WidgetSnapshot.NowPlaying) {
    Column {
        Text(nowPlaying.title, maxLines = 2, style = WidgetText.primary(14.sp, FontWeight.Bold))
        Spacer(GlanceModifier.height(2.dp))
        Text(nowPlaying.subtitle, maxLines = 1, style = WidgetText.secondary(12.sp))
    }
}

@Composable
private fun NothingPlaying() {
    Column(GlanceModifier.fillMaxWidth().fillMaxHeight()) {
        WidgetCover(null, null, GlanceModifier.size(48.dp))
        Spacer(GlanceModifier.defaultWeight())
        Text(LocalContext.current.getString(R.string.not_playing), style = WidgetText.primary(14.sp, FontWeight.Bold))
        Text(LocalContext.current.getString(R.string.open_koel_to_start_listening), style = WidgetText.secondary(12.sp))
    }
}

@Composable
private fun PlayPauseButton(isPlaying: Boolean) {
    ControlButton(
        if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
        if (isPlaying) LocalContext.current.getString(R.string.pause) else LocalContext.current.getString(R.string.play),
        actionStartActivity(WidgetActionActivity.togglePlayback(LocalContext.current)),
        hasBackground = true,
    )
}

@Composable
private fun ControlButton(icon: Int, description: String, action: Action, hasBackground: Boolean) {
    val shape = if (hasBackground) {
        GlanceModifier.background(ColorProvider(Color.White.copy(alpha = 0.2f))).cornerRadius(ButtonSize / 2)
    } else {
        GlanceModifier
    }
    Box(GlanceModifier.size(ButtonSize).then(shape).clickable(action), contentAlignment = Alignment.Center) {
        Image(
            ImageProvider(icon),
            contentDescription = description,
            colorFilter = ColorFilter.tint(ColorProvider(KoelColors.text)),
            modifier = GlanceModifier.size(22.dp),
        )
    }
}

class NowPlayingWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NowPlayingWidget()
}
