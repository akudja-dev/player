package phanan.koel.app.downloads

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import phanan.koel.app.KoelApplication
import phanan.koel.app.MainActivity
import phanan.koel.app.R

/** Keeps Android from closing the app while something downloads. The downloads themselves run in the core. */
class DownloadService : Service() {
    private val scope = MainScope()
    private val downloads get() = (application as KoelApplication).app.core.downloads
    private var latestStartId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationManagerCompat.from(this).createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(getString(R.string.downloads_channel))
                .build(),
        )
        scope.launch {
            combine(downloads.downloading, downloads.progress, DownloadSummary::of)
                .distinctUntilChanged()
                .conflate()
                .collect { summary ->
                    showOrStop(summary)
                    delay(UPDATE_INTERVAL_MS)
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        latestStartId = startId
        val summary = DownloadSummary.of(downloads.downloading.value, downloads.progress.value)
        show(summary ?: DownloadSummary(count = 1, percent = null))
        showOrStop(summary)
        return START_NOT_STICKY
    }

    /** Android allows this kind of service only so many hours a day; what is left downloads while the app is open. */
    override fun onTimeout(startId: Int, foregroundServiceType: Int) = stopSelf()

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    /** Stopping by the latest start leaves the service up for a download that began a moment ago. */
    private fun showOrStop(summary: DownloadSummary?) {
        if (summary == null) stopSelf(latestStartId) else show(summary)
    }

    private fun show(summary: DownloadSummary) =
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification(summary), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)

    private fun notification(summary: DownloadSummary): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_car_downloaded)
            .setContentTitle(resources.getQuantityString(R.plurals.downloading, summary.count, summary.count))
            .setProgress(100, summary.percent ?: 0, summary.percent == null)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val NOTIFICATION_ID = 2001

        /** Android drops notification updates that come faster than a few a second. */
        private const val UPDATE_INTERVAL_MS = 500L

        /** Android refuses this while the app is in the background; the download then goes on without the service. */
        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java))
            } catch (_: IllegalStateException) {
            }
        }
    }
}
