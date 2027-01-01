package phanan.koel.app.widgets

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import phanan.koel.app.R
import phanan.koel.app.ui.theme.KoelBars
import phanan.koel.app.ui.theme.KoelColors

/** The room every widget keeps around its content, so a layout can reckon what it has left. */
val WidgetPadding = 16.dp

/** The dark card every widget is drawn on, the same one its loading layout shows. */
@Composable
fun WidgetChrome(modifier: GlanceModifier = GlanceModifier, progress: Float? = null, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxSize().background(ImageProvider(R.drawable.widget_background)).cornerRadius(R.dimen.widget_radius),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(GlanceModifier.fillMaxSize().padding(WidgetPadding)) { content() }
        progress?.let { ProgressLine(it) }
    }
}

/** Ends where the card's corners start to curve, as the mini player's line does. */
@Composable
private fun ProgressLine(progress: Float) {
    val label = LocalContext.current.getString(R.string.track_progress)
    Box(GlanceModifier.fillMaxWidth().padding(horizontal = R.dimen.widget_radius)) {
        LinearProgressIndicator(
            progress,
            GlanceModifier.fillMaxWidth().height(KoelBars.progressLineHeight).semantics { contentDescription = label },
            color = ColorProvider(KoelColors.progressPlayed),
            backgroundColor = ColorProvider(KoelColors.progressTrack),
        )
    }
}

@Composable
fun WidgetCover(cover: Bitmap?, description: String?, modifier: GlanceModifier, cornerRadius: Int = 8) {
    Image(
        provider = cover?.let { ImageProvider(it) } ?: ImageProvider(R.drawable.default_cover),
        contentDescription = description,
        contentScale = ContentScale.Crop,
        modifier = modifier.cornerRadius(cornerRadius.dp),
    )
}

object WidgetText {
    fun primary(size: TextUnit, weight: FontWeight = FontWeight.Medium) =
        TextStyle(color = ColorProvider(KoelColors.text), fontSize = size, fontWeight = weight)

    fun secondary(size: TextUnit) = TextStyle(color = ColorProvider(KoelColors.secondaryText), fontSize = size)
}
