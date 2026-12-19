package io.github.fenrur.signal.operators

import io.github.fenrur.signal.*
import kotlin.test.*

class OtherTransitionsTest {
    @Test fun strings() {
        val v = OperatorTransitions(" #abc:xyz# ", "B:de")
        v.check("x + signalOf('!')", { x -> x + signalOf("!") }, { x -> x + "!" })
        v.check("trim()", { x -> x.trim() }, { x -> x.trim() })
        v.check("uppercase()", { x -> x.uppercase() }, { x -> x.uppercase() })
        v.check("lowercase()", { x -> x.lowercase() }, { x -> x.lowercase() })
        v.check("removePrefix(' #')", { x -> x.removePrefix(" #") }, { x -> x.removePrefix(" #") })
        v.check("removeSuffix('# ')", { x -> x.removeSuffix("# ") }, { x -> x.removeSuffix("# ") })
        v.check("removeSurrounding(' ')", { x -> x.removeSurrounding(" ") }, { x -> x.removeSurrounding(" ") })
        v.check("reversed()", { x -> x.reversed() }, { x -> x.reversed() })
        v.check("take(2)", { x -> x.take(2) }, { x -> x.take(2) })
        v.check("takeLast(2)", { x -> x.takeLast(2) }, { x -> x.takeLast(2) })
        v.check("drop(1)", { x -> x.drop(1) }, { x -> x.drop(1) })
        v.check("dropLast(1)", { x -> x.dropLast(1) }, { x -> x.dropLast(1) })
        v.check("replace(':', '-')", { x -> x.replace(":", "-") }, { x -> x.replace(":", "-") })
        v.check("replace(Regex(':'), '_')", { x -> x.replace(Regex(":"), "_") }, { x -> x.replace(Regex(":"), "_") })
        v.check("split(':')", { x -> x.split(":") }, { x -> x.split(":") })
        v.check("split(Regex(':'))", { x -> x.split(Regex(":")) }, { x -> x.split(Regex(":")) })
    }

    @Test fun characters() {
        val v = OperatorTransitions('!', 'a')
        v.check("code()", { x -> x.code() }, { x -> x.code })
        v.check("isLetterOrDigit()", { x -> x.isLetterOrDigit() }, { x -> x.isLetterOrDigit() })
        v.check("isLowerCase()", { x -> x.isLowerCase() }, { x -> x.isLowerCase() })
        v.check("lowercaseChar()", { x -> x.lowercaseChar() }, { x -> x.lowercaseChar() })
    }

    @Test fun pairMapping() {
        val v = OperatorTransitions(1 to 2, 2 to 3)
        v.check("mapFirst { it + 1 }", { x -> x.mapFirst { it + 1 } }, { x -> (x.first + 1) to x.second })
        v.check("toList()", { x -> x.toList() }, { x -> x.toList() })
    }

    @Test fun nullableFallback() {
        val v = OperatorTransitions<Int?>(null, 7)
        v.check("orElse(signalOf(3))", { x -> x.orElse(signalOf(3)) }, { x -> x ?: 3 })
    }

    @Test fun switchAndSample() {
        val v = OperatorTransitions(1, 3)
        v.check("tap { }", { x -> x.tap { } }, { x -> x })
        v.check("switchMap { signalOf(it + 1) }", { x -> x.switchMap { signalOf(it + 1) } }, { x -> x + 1 })
        v.check("withLatestFrom(signalOf(10))", { x -> x.withLatestFrom(signalOf(10)) }, { x -> x to 10 })
    }

    @Test fun manyInputs() {
        val v = OperatorTransitions(1, 5)
        val a = signalOf(2)
        val b = signalOf(4)
        val c = signalOf(6)
        val d = signalOf(8)
        val e = signalOf(10)
        v.check("zip(a, b, x)", { x -> zip(a, b, x) }, { x -> Triple(2, 4, x) })
        v.check("zip(a, b, c, x)", { x -> zip(a, b, c, x) }, { x -> Tuple4(2, 4, 6, x) })
        v.check("combine 4", { x -> combine(a, b, c, x) { p, q, r, s -> p + q + r + s } }, { x -> 12 + x })
        v.check("zip(a, b, c, d, x)", { x -> zip(a, b, c, d, x) }, { x -> Tuple5(2, 4, 6, 8, x) })
        v.check("combine 5", { x -> combine(a, b, c, d, x) { p, q, r, s, t -> p + q + r + s + t } }, { x -> 20 + x })
        v.check("zip(a, b, c, d, e, x)", { x -> zip(a, b, c, d, e, x) }, { x -> Tuple6(2, 4, 6, 8, 10, x) })
        v.check("combine 6", { x -> combine(a, b, c, d, e, x) { p, q, r, s, t, u -> p + q + r + s + t + u } }, { x -> 30 + x })
    }

}
