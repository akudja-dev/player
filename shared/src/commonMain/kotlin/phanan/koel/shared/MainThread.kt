package phanan.koel.shared

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The core's state is confined to the main thread, as the player callbacks it calls require. Every
 * public suspend function hops here first.
 */
internal suspend fun <T> onMain(block: suspend () -> T): T =
    withContext(Dispatchers.Main.immediate) { block() }
