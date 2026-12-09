package com.philkes.notallyx.recyclerview.listmanager

import com.philkes.notallyx.presentation.viewmodel.preference.ListItemSort
import com.philkes.notallyx.test.assertOrder
import com.philkes.notallyx.test.assertSize
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** TAVU: Enter and Backspace in list items behave like line breaks in a text. */
class TavuListManagerEditTest : ListManagerTestBase() {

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

    @Test
    fun `splits the item at the cursor and undo restores it`() {
        setSorting(ListItemSort.NO_AUTO_SORT)
        items[1].body = "Hallo Bello"

        listManager.tavuSplit(1, "Hallo Bello", 6)

        items.assertOrder("A", "Hallo ", "Bello", "C", "D", "E", "F")

        changeHistory.undo()
        items.assertOrder("A", "Hallo Bello", "C", "D", "E", "F")
    }

    @Test
    fun `cursor at the end adds an empty item`() {
        setSorting(ListItemSort.NO_AUTO_SORT)

        listManager.tavuSplit(1, "B", 1)

        items.assertOrder("A", "B", "", "C", "D", "E", "F")
    }
}
