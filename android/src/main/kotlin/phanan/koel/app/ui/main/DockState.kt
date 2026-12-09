package phanan.koel.app.ui.main

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource

/**
 * Whether the content has run down past the dock, the way iOS minimizes the tab bar on the way
 * down. Only scrolling in one direction counts, so the small bounce at the end of a list doesn't
 * flip the bar back and forth.
 */
@Stable
class DockState {
    var isCollapsed by mutableStateOf(false)
        private set

    /** Given to every screen's scrollable, so it can report which way its list moved. */
    val scrollListener: NestedScrollConnection = DockScrollListener(this)

    private var travel = 0f

    /** [scrolled] is what the list took: negative as it moves to later items, positive coming back. */
    fun follow(scrolled: Float) {
        if (scrolled == 0f) return
        if ((scrolled > 0f) != (travel > 0f)) travel = 0f
        travel += scrolled
        if (travel <= -TRAVEL) isCollapsed = true
        else if (travel >= TRAVEL) isCollapsed = false
    }

    /** A screen picked by hand, or a new one pushed, always starts with the dock showing. */
    fun expand() {
        travel = 0f
        isCollapsed = false
    }

    private companion object {
        /** How much deliberate scrolling, in pixels, it takes to hide the dock or bring it back. */
        const val TRAVEL = 120f
    }
}

/** Passes the distance a screen's list scrolled on to [dock], which decides what the dock does. */
private class DockScrollListener(private val dock: DockState) : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput) dock.follow(consumed.y)
        return Offset.Zero
    }
}
