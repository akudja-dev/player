package phanan.koel.app

import org.junit.Assert.assertEquals
import org.junit.Test
import phanan.koel.app.audio.page

class MediaTreePagingTest {
    private val items = listOf("a", "b", "c", "d", "e")

    @Test
    fun handsOutEachItemOnceAcrossPages() {
        assertEquals(listOf("a", "b"), items.page(0, 2))
        assertEquals(listOf("c", "d"), items.page(1, 2))
        assertEquals(listOf("e"), items.page(2, 2))
        assertEquals(emptyList<String>(), items.page(3, 2))
    }

    @Test
    fun anUnlimitedPageHoldsEverything() {
        assertEquals(items, items.page(0, Int.MAX_VALUE))
        assertEquals(emptyList<String>(), items.page(3, Int.MAX_VALUE))
    }
}
