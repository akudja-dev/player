package phanan.koel.shared.stores

import io.ktor.http.HttpMethod
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import phanan.koel.shared.session.SemanticVersion
import phanan.koel.shared.session.ServerInfo
import phanan.koel.shared.support.Harness
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LibrarySyncStoreTest {
    private val h = Harness()
    private var scans = 0

    private fun TestScope.store(isOffline: () -> Boolean = { false }) = LibrarySyncStore(
        h.api, h.session, h.preferences, backgroundScope, isOffline,
        onScanned = { scans++ },
    )

    /** What a server tells a user who manages its settings. */
    private fun serverTellsItsMediaPath(mediaPath: String? = "/music") {
        h.session.update(
            ServerInfo(SemanticVersion(8, 0, 0), cdnUrl = null, useLastFm = false, songCount = 0, mediaPath = mediaPath),
        )
        mediaPathIsNow(mediaPath)
    }

    private fun mediaPathIsNow(mediaPath: String?) = h.on(HttpMethod.Get, "data") {
        buildJsonObject {
            put("current_version", "v8.0.0")
            putJsonObject("settings") { put("media_path", mediaPath) }
        }.toString()
    }

    private fun answersWith(status: Int = 204) {
        h.on(HttpMethod.Put, "settings/media-path", status = status) { "" }
    }

    private val scansAskedFor: Int get() = h.requests.count { it.method == HttpMethod.Put }

    private fun scannedPath() = h.requestsTo(HttpMethod.Put, "settings/media-path").single().json.getValue("path").jsonPrimitive.content

    @Test
    fun asksTheServerToRescanTheFolderItWasGiven() = runTest(UnconfinedTestDispatcher()) {
        serverTellsItsMediaPath()
        answersWith()
        val sync = store()

        sync.syncNow()

        assertEquals("/music", scannedPath())
        assertEquals(1, scans)
        assertEquals(LibrarySyncResult(attempt = 1, isSuccessful = true, wasAskedByUser = true), sync.lastResult.value)
    }

    @Test
    fun aServerThatSharesNoMediaPathIsNeverAsked() = runTest(UnconfinedTestDispatcher()) {
        serverTellsItsMediaPath(mediaPath = null)
        val sync = store()

        sync.syncIfDue()
        sync.syncNow()

        assertFalse(sync.canSync)
        assertEquals(0, scansAskedFor)
        assertNull(sync.lastResult.value)
    }

    @Test
    fun offlineAsksForNothing() = runTest(UnconfinedTestDispatcher()) {
        serverTellsItsMediaPath()
        answersWith()
        val sync = store(isOffline = { true })

        sync.syncNow()

        assertTrue(h.requests.isEmpty())
        assertNull(sync.lastResult.value)
    }

    @Test
    fun turningTheLaunchScanOffStillAllowsAskingByHand() = runTest(UnconfinedTestDispatcher()) {
        serverTellsItsMediaPath()
        answersWith()
        h.preferences.syncLibraryOnLaunch = false
        val sync = store()

        sync.syncIfDue()
        assertEquals(0, scans)

        sync.syncNow()
        assertEquals(1, scans)
    }

    @Test
    fun aScanAskedForTwiceInARowRunsOnce() = runTest(UnconfinedTestDispatcher()) {
        serverTellsItsMediaPath()
        answersWith()
        val sync = store()

        sync.syncIfDue()
        sync.syncIfDue()

        assertEquals(1, scansAskedFor)
        assertEquals(1, scans)
        assertFalse(sync.lastResult.value!!.wasAskedByUser)
    }

    @Test
    fun aRefusedScanCountsAsAnAttemptAndSaysSo() = runTest(UnconfinedTestDispatcher()) {
        serverTellsItsMediaPath()
        answersWith(status = 403)
        val sync = store()

        sync.syncIfDue()
        sync.syncIfDue()

        assertEquals(1, scansAskedFor)
        assertEquals(0, scans)
        assertEquals(LibrarySyncResult(attempt = 1, isSuccessful = false, wasAskedByUser = false), sync.lastResult.value)
    }

    @Test
    fun aMediaPathChangedSinceLaunchIsKept() = runTest(UnconfinedTestDispatcher()) {
        serverTellsItsMediaPath("/music/old")
        answersWith()
        val sync = store()
        mediaPathIsNow("/music/new")

        sync.syncIfDue()

        assertEquals("/music/new", scannedPath())
        assertEquals("/music/new", h.session.serverInfo.value?.mediaPath)
    }

    @Test
    fun aUserWhoNoLongerManagesSettingsScansNothing() = runTest(UnconfinedTestDispatcher()) {
        serverTellsItsMediaPath()
        answersWith()
        val sync = store()
        mediaPathIsNow(null)

        sync.syncNow()

        assertEquals(0, scansAskedFor)
        assertFalse(sync.canSync)
        assertFalse(sync.lastResult.value!!.isSuccessful)
    }

    @Test
    fun loggingOutDuringAScanIsNotAFailedScan() = runTest(UnconfinedTestDispatcher()) {
        serverTellsItsMediaPath()
        val scanEnds = CompletableDeferred<Unit>()
        h.onRequest(HttpMethod.Put, "settings/media-path") {
            scanEnds.await()
            Harness.Reply(204, "")
        }
        val sync = store()
        sync.syncIfDue()

        h.preferences.apiToken = null
        sync.reset()
        scanEnds.complete(Unit)

        assertNull(sync.lastResult.value)
        assertFalse(sync.syncing.value)
    }

    @Test
    fun loggingOutForgetsTheLastScan() = runTest(UnconfinedTestDispatcher()) {
        serverTellsItsMediaPath()
        answersWith()
        val sync = store()
        sync.syncNow()

        sync.reset()

        assertNull(sync.lastResult.value)
    }
}
