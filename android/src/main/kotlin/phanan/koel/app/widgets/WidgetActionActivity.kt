package phanan.koel.app.widgets

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import phanan.koel.app.audio.PlaybackService
import phanan.koel.shared.player.PlayerController

/** Runs out the widget's command even though the activity that asked for it is already gone. */
private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

/**
 * Runs a playback command from a widget tap, showing nothing of its own.
 *
 * Glance's own way to do this is a callback delivered as a broadcast, and on some phones the tap is
 * sent but the broadcast never arrives: the button then does nothing at all while tapping the card,
 * an activity start, still opens the app. So the buttons start this invisible activity instead,
 * the one way out of a widget that is known to reach the app there.
 */
class WidgetActionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = intent?.action
        val command = commandFor(action)
        if (command == null) {
            finish()
            return
        }
        WidgetTap.report(this, "widget tap: ${labelFor(action)}")
        val context = applicationContext
        scope.launch { PlaybackService.control(context, command) }
        finish()
    }

    private fun commandFor(action: String?): (PlayerController.() -> Unit)? = when (action) {
        ACTION_TOGGLE_PLAYBACK -> { { togglePlayPause() } }
        ACTION_SKIP_NEXT -> { { skipToNext() } }
        else -> null
    }

    private fun labelFor(action: String?): String = when (action) {
        ACTION_TOGGLE_PLAYBACK -> "play/pause"
        ACTION_SKIP_NEXT -> "next"
        else -> action.orEmpty()
    }

    companion object {
        private const val ACTION_TOGGLE_PLAYBACK = "phanan.koel.app.widget.TOGGLE_PLAYBACK"
        private const val ACTION_SKIP_NEXT = "phanan.koel.app.widget.SKIP_NEXT"

        fun togglePlayback(context: Context): Intent = intent(context, ACTION_TOGGLE_PLAYBACK)

        fun skipNext(context: Context): Intent = intent(context, ACTION_SKIP_NEXT)

        /** The data URI keeps each button its own PendingIntent, however many widgets show it. */
        private fun intent(context: Context, action: String): Intent =
            Intent(context, WidgetActionActivity::class.java).setAction(action).setData(Uri.parse("koel://widget/${action.substringAfterLast('.')}"))
    }
}
