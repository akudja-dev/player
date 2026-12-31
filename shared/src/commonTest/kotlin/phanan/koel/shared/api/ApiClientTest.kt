package phanan.koel.shared.api

import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.http.HttpMethod
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.json.JsonElement
import phanan.koel.shared.support.BackgroundProbe
import phanan.koel.shared.support.Harness
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class ApiClientTest {
    private val h = Harness()

    @Test
    fun givesUpOnAServerThatDoesNotAnswer() = runTest {
        h.onRequest(HttpMethod.Get, "data") { awaitCancellation() }
        val api = ApiClient(h.engine, h.preferences, stallTimeout = 100.milliseconds)

        assertFailsWith<SocketTimeoutException> { api.get("data") }
    }

    @Test
    fun decodesResponsesInTheBackground() = runTest {
        h.on(HttpMethod.Get, "songs") { "[]" }
        val background = BackgroundProbe()
        val api = ApiClient(h.engine, h.preferences, background = background)
        val wasDecodedInBackground = object : DeserializationStrategy<Boolean> {
            override val descriptor = JsonElement.serializer().descriptor
            override fun deserialize(decoder: Decoder): Boolean {
                decoder.decodeSerializableValue(JsonElement.serializer())
                return background.isRunning
            }
        }

        assertTrue(api.get("songs", wasDecodedInBackground))
    }

    @Test
    fun aResponseDecodedAfterLoggingOutIsDropped() = runTest {
        h.on(HttpMethod.Get, "songs") { "[]" }
        val background = StandardTestDispatcher(testScheduler)
        val api = ApiClient(h.engine, h.preferences, background = background)
        val request = async(start = CoroutineStart.UNDISPATCHED) { runCatching { api.get("songs") } }

        h.preferences.apiToken = null

        assertTrue(request.await().exceptionOrNull() is SessionChangedException)
    }

    @Test
    fun namesWhatAnErrorStatusMeans() = runTest {
        h.on(HttpMethod.Get, "me", status = 401) { "" }
        h.on(HttpMethod.Post, "podcasts", status = 409) { "" }
        h.on(HttpMethod.Get, "songs/s1/waveform", status = 404) { "" }
        h.on(HttpMethod.Get, "data", status = 503) { "" }

        val errors = listOf(
            assertFailsWith<HttpResponseException> { h.api.get("me") },
            assertFailsWith<HttpResponseException> { h.api.post("podcasts") },
            assertFailsWith<HttpResponseException> { h.api.get("songs/s1/waveform") },
            assertFailsWith<HttpResponseException> { h.api.get("data") },
        )

        assertEquals(listOf(true, false, false, false), errors.map { it.isUnauthorized })
        assertEquals(listOf(false, true, false, false), errors.map { it.isConflict })
        assertEquals(listOf(true, true, true, false), errors.map { it.isClientError })
    }
}
