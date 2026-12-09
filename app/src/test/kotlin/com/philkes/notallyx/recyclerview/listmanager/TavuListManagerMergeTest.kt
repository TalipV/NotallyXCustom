package com.philkes.notallyx.recyclerview.listmanager

import com.philkes.notallyx.presentation.viewmodel.preference.ListItemSort
import com.philkes.notallyx.test.assertOrder
import com.philkes.notallyx.test.assertSize
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** TAVU: Backspace at the start of an item merges it into the item above. */
class TavuListManagerMergeTest : ListManagerTestBase() {

    @Test
    fun `merges the item into the one above and undo restores both`() {
        setSorting(ListItemSort.NO_AUTO_SORT)

        assertTrue(listManager.tavuMergeWithPrevious(2, "C"))

        items.assertOrder("A", "BC", "D", "E", "F")
        items.assertSize(5)

        changeHistory.undo()
        items.assertOrder("A", "B", "C", "D", "E", "F")
    }

    @Test
    fun `does not merge the first item or an item with children`() {
        setSorting(ListItemSort.NO_AUTO_SORT)
        listManager.changeIsChild(2, true)

        assertFalse(listManager.tavuMergeWithPrevious(0, "A"))
        assertFalse(listManager.tavuMergeWithPrevious(1, "B"))
        items.assertSize(6)
    }
}
