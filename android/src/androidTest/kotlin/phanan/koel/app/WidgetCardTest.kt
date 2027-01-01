package phanan.koel.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import phanan.koel.app.ui.theme.KoelBars
import phanan.koel.app.widgets.NowPlayingWidget
import phanan.koel.app.widgets.RecentlyPlayedWidget
import phanan.koel.app.widgets.WidgetChrome
import phanan.koel.app.widgets.WidgetPadding

@RunWith(AndroidJUnit4::class)
class WidgetCardTest {
    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val size = DpSize(340.dp, 160.dp)

    private data class Card(val edge: Int, val fill: Int)

    @Test
    fun drawnWidgetsKeepTheCardTheyShowWhileLoading() {
        val loading = cardOf(RemoteViews(context.packageName, R.layout.widget_loading))

        assertNotEquals(loading.edge, loading.fill)
        assertEquals(loading, cardOf(NowPlayingWidget()))
        assertEquals(loading, cardOf(RecentlyPlayedWidget()))
    }

    @Test
    fun theProgressLineRunsAlongTheBottomUpToThePlayedPart() {
        val drawn = draw(render(ChromeOnly(progress = 0.5f)))
        val lineMiddle = drawn.height - pixels(KoelBars.progressLineHeight.value / 2)
        val playedBrightness = Color.red(drawn.getPixel(drawn.width / 4, lineMiddle))
        val aheadBrightness = Color.red(drawn.getPixel(drawn.width * 3 / 4, lineMiddle))

        assertTrue("played $playedBrightness, ahead $aheadBrightness", playedBrightness > aheadBrightness + 50)
    }

    private class ChromeOnly(private val progress: Float) : GlanceAppWidget() {
        override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { WidgetChrome(progress = progress) {} }
    }

    private fun cardOf(widget: GlanceAppWidget): Card = cardOf(render(widget))

    private fun render(widget: GlanceAppWidget): RemoteViews = runBlocking { widget.compose(context, size = size) }

    private fun cardOf(views: RemoteViews): Card {
        val drawn = draw(views)
        val insidePadding = pixels(WidgetPadding.value / 2)
        return Card(edge = drawn.getPixel(drawn.width / 2, 0), fill = drawn.getPixel(drawn.width / 2, insidePadding))
    }

    private fun draw(views: RemoteViews): Bitmap {
        val bitmap = createBitmap(pixels(size.width.value), pixels(size.height.value))
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val host = FrameLayout(context)
            host.addView(views.apply(context, host))
            host.measure(
                MeasureSpec.makeMeasureSpec(bitmap.width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(bitmap.height, MeasureSpec.EXACTLY),
            )
            host.layout(0, 0, bitmap.width, bitmap.height)
            host.draw(Canvas(bitmap))
        }
        return bitmap
    }

    private fun pixels(dp: Float): Int = (dp * context.resources.displayMetrics.density).toInt()
}
