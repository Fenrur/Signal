package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class URIExtensionsTest {
    @Test
    fun nullableComponentsAndRawEscapesSurviveMapping() {
        val x = mutableSignalOf(URI("https://example.org:8443/x%20y?q=a%20b#top"))
        val scheme = x.scheme()
        val host = x.host()
        val port = x.port()
        val path = x.path()
        val query = x.query()
        val fragment = x.fragment()
        val absolute = x.isAbsolute()
        assertEquals("https", scheme.value)
        assertEquals("example.org", host.value)
        assertEquals(8443, port.value)
        assertEquals("/x y", path.value)
        assertEquals("/x%20y", x.rawPath().value)
        assertEquals("q=a b", query.value)
        assertEquals("top", fragment.value)
        assertTrue(absolute.value)
        x.value = URI("café")
        assertEquals("caf%C3%A9", x.toASCIIString().value)
        assertFalse(absolute.value)
        assertNull(scheme.value)
        assertNull(host.value)
        assertEquals(-1, port.value)
        assertNull(query.value)
        assertNull(fragment.value)
        x.value = URI("mailto:user@example.org")
        assertNull(path.value)
    }

    @Test
    fun normalizingAndResolvingRelativeReferencesTracksUpdates() {
        val base = mutableSignalOf(URI("https://example.org/a/../b/"))
        val relative = mutableSignalOf(URI("first"))
        val normalized = base.normalize()
        val resolved = normalized.resolve(relative)
        val child = normalized.relativize(resolved)
        val seen = mutableListOf<URI>()
        resolved.subscribe { seen.add(it.getOrThrow()) }
        assertEquals(URI("https://example.org/b/"), normalized.value)
        assertEquals(normalized.resolve("first").value, resolved.value)
        assertEquals(normalized.resolve(relative.value).value, resolved.value)
        assertEquals(relative.value, normalized.relativize(resolved.value).value)
        relative.value = URI("second")
        assertEquals(relative.value, child.value)
        base.value = URI("https://example.org/c/")
        assertEquals(
            listOf("https://example.org/b/first", "https://example.org/b/second", "https://example.org/c/second"),
            seen.map { it.toString() }
        )
    }
}
