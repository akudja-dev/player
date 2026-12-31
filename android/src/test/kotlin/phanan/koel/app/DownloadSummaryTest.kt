package phanan.koel.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import phanan.koel.app.downloads.DownloadSummary

class DownloadSummaryTest {
    @Test
    fun nothingDownloadingHasNoSummary() {
        assertNull(DownloadSummary.of(emptySet(), emptyMap()))
    }

    @Test
    fun averagesTheProgressOfEveryDownload() {
        assertEquals(DownloadSummary(2, 50), DownloadSummary.of(setOf("a", "b"), mapOf("a" to 0.25, "b" to 0.75)))
    }

    @Test
    fun aDownloadOfUnknownSizeLeavesThePercentOut() {
        assertEquals(DownloadSummary(2, null), DownloadSummary.of(setOf("a", "b"), mapOf("a" to 0.25)))
    }
}
