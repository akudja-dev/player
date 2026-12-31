package phanan.koel.shared.support

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlin.coroutines.CoroutineContext

/** Stands in for a background thread: runs work in place, and tells whether it is running any. */
class BackgroundProbe : CoroutineDispatcher() {
    var isRunning = false
        private set

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        isRunning = true
        try {
            block.run()
        } finally {
            isRunning = false
        }
    }
}
