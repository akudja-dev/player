package phanan.koel.shared.stores

import phanan.koel.shared.onMain
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import phanan.koel.shared.api.ApiClient
import phanan.koel.shared.api.SessionChangedException
import phanan.koel.shared.session.ServerInfoPayload
import phanan.koel.shared.session.Session
import phanan.koel.shared.storage.Preferences
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * What the last scan did. [attempt] counts runs, so listeners see two scans in a row as two results
 * rather than the same value arriving twice, and [wasAskedByUser] tells a quiet launch scan from a
 * request someone made in the menu, which is the one worth confirming out loud.
 */
data class LibrarySyncResult(val attempt: Int, val isSuccessful: Boolean, val wasAskedByUser: Boolean)

private class MediaPathWithheldException : Exception("The server no longer tells this user its media path.")

/**
 * Has the server scan the folder it keeps its media in, which is the only way files copied onto the
 * server reach the library. Servers answer the request only once they are done, so this is the one
 * call that can take minutes, and only users allowed to manage settings may make it.
 */
class LibrarySyncStore internal constructor(
    private val api: ApiClient,
    private val session: Session,
    private val preferences: Preferences,
    private val scope: CoroutineScope,
    private val isOffline: () -> Boolean,
    private val onScanned: suspend () -> Unit,
) : Resettable() {
    private val syncingState = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = syncingState.asStateFlow()

    private val lastResultState = MutableStateFlow<LibrarySyncResult?>(null)
    val lastResult: StateFlow<LibrarySyncResult?> = lastResultState.asStateFlow()

    private var attempts = 0
    private var lastAttempt: TimeMark? = null

    /** Whether a scan is possible at all: it needs the media path, which only managers of settings get. */
    val canSync: Boolean get() = !isOffline() && hasMediaPath

    /** Called whenever the app comes up. Skipped when the user turned it off or a scan just ran. */
    fun syncIfDue() {
        if (!preferences.syncLibraryOnLaunch) return
        launchScan(askedByUser = false)
    }

    /** The menu's "Scan media library", which runs even when the launch preference is off. */
    fun syncNow() = launchScan(askedByUser = true)

    private fun launchScan(askedByUser: Boolean) {
        if (syncingState.value || !canSync) return
        if (!askedByUser && lastAttempt?.let { it.elapsedNow() < MIN_INTERVAL } == true) return
        scope.launch { sync(askedByUser) }
    }

    @Throws(Exception::class)
    suspend fun sync(askedByUser: Boolean = false): Unit = onMain {
        if (!hasMediaPath || syncingState.value) return@onMain

        syncingState.value = true
        attempts++
        lastAttempt = TimeSource.Monotonic.markNow()
        val attempt = attempts
        try {
            val path = fetchMediaPath() ?: throw MediaPathWithheldException()
            api.put("settings/media-path", buildJsonObject { put("path", path) }, SCAN_TIMEOUT)
            // What the scan found has to reach the screens, but a hiccup there isn't a failed scan.
            runCatching { onScanned() }
            lastResultState.value = LibrarySyncResult(attempt, isSuccessful = true, wasAskedByUser = askedByUser)
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: SessionChangedException) {
            // Whoever asked for the scan has logged out, so there is nobody to report it to.
        } catch (exception: Exception) {
            lastResultState.value = LibrarySyncResult(attempt, isSuccessful = false, wasAskedByUser = askedByUser)
        } finally {
            syncingState.value = false
        }
    }

    /** Asking for a scan also sets the path, so it has to be the server's latest or it would undo a change made there. */
    private suspend fun fetchMediaPath(): String? {
        val path = api.get("data", ServerInfoPayload.serializer()).toServerInfo().mediaPath
        session.update(session.serverInfo.value?.copy(mediaPath = path))
        return path
    }

    override fun reset() {
        lastResultState.value = null
        lastAttempt = null
    }

    private val hasMediaPath: Boolean get() = session.serverInfo.value?.mediaPath != null

    private companion object {
        /** How close together two scans of the same launch may be. */
        val MIN_INTERVAL: Duration = 5.minutes

        /** Servers scan inside the request, and a big library takes a while to walk through. */
        val SCAN_TIMEOUT: Duration = 10.minutes
    }
}
