package io.github.fenrur.signal.operators

import io.github.fenrur.signal.*
import kotlin.test.*

class ArrayTransitionsTest {
    @Test fun indicesForArray() {
        val v = OperatorTransitions(emptyArray<String>(), arrayOf("a"))
        v.check("indices()", { x -> x.indices() }, { x -> x.indices })
    }

    @Test fun indicesForBooleanArray() {
        val v = OperatorTransitions(booleanArrayOf(), booleanArrayOf(true))
        v.check("indices()", { x -> x.indices() }, { x -> x.indices })
    }

    @Test fun indicesForByteArray() {
        val v = OperatorTransitions(byteArrayOf(), byteArrayOf(1))
        v.check("indices()", { x -> x.indices() }, { x -> x.indices })
    }

    @Test fun indicesForCharArray() {
        val v = OperatorTransitions(charArrayOf(), charArrayOf('z'))
        v.check("indices()", { x -> x.indices() }, { x -> x.indices })
    }

    @Test fun indicesForShortArray() {
        val v = OperatorTransitions(shortArrayOf(), shortArrayOf(1))
        v.check("indices()", { x -> x.indices() }, { x -> x.indices })
    }

    @Test fun indicesForIntArray() {
        val v = OperatorTransitions(intArrayOf(), intArrayOf(1))
        v.check("indices()", { x -> x.indices() }, { x -> x.indices })
    }

    @Test fun indicesForLongArray() {
        val v = OperatorTransitions(longArrayOf(), longArrayOf(1))
        v.check("indices()", { x -> x.indices() }, { x -> x.indices })
    }

    @Test fun indicesForFloatArray() {
        val v = OperatorTransitions(floatArrayOf(), floatArrayOf(1f))
        v.check("indices()", { x -> x.indices() }, { x -> x.indices })
    }

    @Test fun indicesForDoubleArray() {
        val v = OperatorTransitions(doubleArrayOf(), doubleArrayOf(1.0))
        v.check("indices()", { x -> x.indices() }, { x -> x.indices })
    }

}
