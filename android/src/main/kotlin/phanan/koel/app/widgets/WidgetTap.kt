package phanan.koel.app.widgets

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast

/**
 * Temporary diagnostics: reports every tap that reaches the app from a widget, so a dead tap is
 * told apart from a system that never delivers it. The toast shows it without a cable; the log
 * line shows it under the tag KoelWidget. Remove with the widget action logging.
 */
object WidgetTap {
    private const val TAG = "KoelWidget"

    /** A tap that should be visible on the phone too. */
    fun report(context: Context, message: String) {
        Log.i(TAG, message)
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }

    /** A redraw, which is worth knowing about but not worth interrupting the user for. */
    fun note(message: String) = Log.i(TAG, message)
}
