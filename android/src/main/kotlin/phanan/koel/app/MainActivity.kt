package phanan.koel.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.media3.session.MediaController
import com.google.common.util.concurrent.ListenableFuture
import phanan.koel.app.audio.PlaybackService
import phanan.koel.app.audio.SpokenSearch
import phanan.koel.app.ui.Root
import phanan.koel.app.ui.theme.KoelTheme
import phanan.koel.app.widgets.WidgetTap

class MainActivity : ComponentActivity() {
    private var sessionConnection: ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        val app = (application as KoelApplication).app
        if (savedInstanceState == null) {
            val request = LaunchAction.Request.of(intent)
            app.pendingLaunch = request
            request?.let { WidgetTap.report(this, "app opened: ${describe(it)}") }
            playIfSpoken(intent)
        }
        setContent {
            KoelTheme {
                Root(app)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        LaunchAction.Request.of(intent)?.let {
            (application as KoelApplication).app.pendingLaunch = it
            WidgetTap.report(this, "app opened: ${describe(it)}")
        }
        playIfSpoken(intent)
    }

    private fun playIfSpoken(intent: Intent) {
        SpokenSearch.of(intent)?.let { (application as KoelApplication).app.playInBackground(it) }
    }

    /** Which launch request a tap carried, id included: two cells firing the same id would be a bug. */
    private fun describe(request: LaunchAction.Request): String =
        request.playableId?.let { "${request.action} $it" } ?: request.action.toString()

    override fun onStart() {
        super.onStart()
        sessionConnection = PlaybackService.connect(this)
        (application as KoelApplication).app.syncLibraryIfNeeded()
    }

    override fun onStop() {
        sessionConnection?.let(MediaController::releaseFuture)
        sessionConnection = null
        super.onStop()
    }
}
