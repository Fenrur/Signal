package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PathExtensionsTest {
    @Test
    fun relativeComponentsAndNormalizationAreLexical() {
        val x = mutableSignalOf(Paths.get("reports", "..", "data.txt"))
        val name = x.fileName()
        val parent = x.parent()
        val normalized = x.normalize()
        val count = x.nameCount()
        assertFalse(x.isAbsolute().value)
        assertNull(x.root().value)
        assertEquals(Paths.get("data.txt"), name.value)
        assertEquals(Paths.get("reports", ".."), parent.value)
        assertEquals(name.value, normalized.value)
        assertEquals(3, count.value)
        x.value = Paths.get("single")
        assertNull(parent.value)
        assertEquals(1, count.value)
        assertEquals(x.value, name.value)
        assertEquals(x.value, normalized.value)
    }

    @Test
    fun resolveAndRelativizeFollowBothPaths() {
        val dir = mutableSignalOf(Paths.get("src"))
        val file = mutableSignalOf(Paths.get("one.txt"))
        val path = dir.resolve(file)
        val suffix = dir.relativize(path)
        val seen = mutableListOf<Path>()
        path.subscribe { seen.add(it.getOrThrow()) }
        assertEquals(dir.resolve("one.txt").value, path.value)
        assertEquals(dir.resolve(file.value).value, path.value)
        assertEquals(file.value, dir.relativize(path.value).value)
        val starts = path.startsWith(Paths.get("src"))
        val ends = path.endsWith(Paths.get("one.txt"))
        assertTrue(starts.value)
        assertTrue(ends.value)
        file.value = Paths.get("two.txt")
        dir.value = Paths.get("out")
        assertFalse(starts.value)
        assertFalse(ends.value)
        assertTrue(path.startsWith(dir).value)
        assertTrue(path.endsWith(file).value)
        assertEquals(file.value, suffix.value)
        assertEquals(
            listOf(Paths.get("src", "one.txt"), Paths.get("src", "two.txt"), Paths.get("out", "two.txt")),
            seen
        )
    }
}
