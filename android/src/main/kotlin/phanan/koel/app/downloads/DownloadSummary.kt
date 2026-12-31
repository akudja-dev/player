package phanan.koel.app.downloads

/** The running downloads as one line of progress. [percent] is null until the size of each is known. */
data class DownloadSummary(val count: Int, val percent: Int?) {
    companion object {
        /** Null when nothing is downloading. */
        fun of(downloading: Set<String>, progress: Map<String, Double>): DownloadSummary? {
            if (downloading.isEmpty()) return null
            val fractions = downloading.mapNotNull(progress::get)
            val percent = if (fractions.size == downloading.size) (fractions.average() * 100).toInt() else null
            return DownloadSummary(downloading.size, percent)
        }
    }
}
