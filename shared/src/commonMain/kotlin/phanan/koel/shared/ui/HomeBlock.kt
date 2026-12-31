package phanan.koel.shared.ui

/**
 * The shelves on Home, in koel web's default order. [id]s are what the server stores in the
 * user's `home_blocks_order` preference.
 */
enum class HomeBlock(val id: String) {
    RECENTLY_ADDED_ALBUMS("recently-added-albums"),
    SIMILAR_SONGS("similar-songs"),
    MOST_PLAYED_ALBUMS("most-played-albums"),
    MOST_PLAYED_SONGS("most-played-songs"),
    MOST_PLAYED_ARTISTS("most-played-artists"),
    RECENTLY_ADDED_SONGS("recently-added-songs"),
    RECENTLY_ADDED_ARTISTS("recently-added-artists"),
    LEAST_PLAYED_SONGS("least-played-songs"),
    RANDOM_SONGS("random-songs"),
    RANDOM_ALBUMS("random-albums"),
    RANDOM_ARTISTS("random-artists"),
    ;

    companion object {
        /** Blocks named in [savedOrder] come first, in that order; the rest keep their default order. */
        fun ordered(savedOrder: List<String>): List<HomeBlock> =
            entries.sortedBy { block -> savedOrder.indexOf(block.id).takeIf { it >= 0 } ?: (savedOrder.size + block.ordinal) }
    }
}
