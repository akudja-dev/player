package phanan.koel.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WarningAmber
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import phanan.koel.shared.stores.LibrarySyncResult

class MessagesTest {
    private val messages = Messages(EnglishTexts)

    private fun nextToast(post: () -> Unit): Messages.Toast = runBlocking {
        val toast = async(start = CoroutineStart.UNDISPATCHED) { messages.all.first() }
        post()
        toast.await()
    }

    @Test
    fun showsCaptionAndMessageWithTheDefaultCheckmark() {
        val toast = nextToast { messages.show("Queued", "To be played next.") }

        assertEquals(Messages.Toast("Queued", "To be played next.", Icons.Filled.CheckCircle), toast)
    }

    @Test
    fun announcesTheScanSomeoneAskedFor() {
        val success = nextToast { messages.announce(LibrarySyncResult(attempt = 1, isSuccessful = true, wasAskedByUser = true)) }
        val failure = nextToast { messages.announce(LibrarySyncResult(attempt = 2, isSuccessful = false, wasAskedByUser = true)) }

        assertEquals("Library scanned", success.caption)
        assertEquals("Library scan failed", failure.caption)
    }

    @Test
    fun staysQuietAboutScansNobodyAskedFor() {
        val toast = nextToast {
            messages.announce(LibrarySyncResult(attempt = 1, isSuccessful = false, wasAskedByUser = false))
            messages.announce(LibrarySyncResult(attempt = 2, isSuccessful = true, wasAskedByUser = false))
            messages.show("Queued")
        }

        assertEquals("Queued", toast.caption)
    }

    @Test
    fun errorsKeepAnErrorIcon() {
        val toast = nextToast { messages.showError(message = "Could not play station.") }

        assertEquals(Messages.Toast("Error", "Could not play station.", Icons.Default.WarningAmber), toast)
    }
}
