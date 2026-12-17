package phanan.koel.app.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Runs the redraw away from the receiver, which must not block the system. */
private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/**
 * Redraws the widgets once the app has been updated.
 *
 * Until something asks for new views the launcher keeps drawing the ones the old build made, and a
 * tap on those goes nowhere: the sizes and the buttons there belong to code that is no longer
 * installed, which is how a widget can look right and answer no tap at all. Glance redraws for this
 * too, but through a scheduler some phones hold back, so this asks at once.
 */
class WidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        WidgetTap.note("app updated: redrawing the widgets")
        val redraw = goAsync()
        scope.launch {
            try {
                NowPlayingWidget().updateAll(context)
                RecentlyPlayedWidget().updateAll(context)
            } finally {
                redraw.finish()
            }
        }
    }
}
