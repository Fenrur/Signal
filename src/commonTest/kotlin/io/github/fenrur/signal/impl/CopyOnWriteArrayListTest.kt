package io.github.fenrur.signal.impl

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CopyOnWriteArrayListTest {
    @Test
    fun editsReturnPreviousValuesAndKeepExistingIteratorsStable() {
        val list = CopyOnWriteArrayList<String>()
        assertTrue(list.add("first"))
        list.add(1, "second")
        val snapshot = list.iterator()

        assertEquals("first", list.set(0, "new"))
        assertEquals("second", list.removeAt(1))
        assertFalse(list.remove("absent"))
        assertEquals(listOf("new"), list.toList())
        assertTrue(list.remove("new"))
        assertTrue(list.isEmpty())
        assertEquals(listOf("first", "second"), snapshot.asSequence().toList())
    }
}
