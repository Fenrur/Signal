package io.github.fenrur.signal.impl

// Check inside map/combine so an invalid divisor is a recoverable signal
// failure on every target, including JS and Wasm. Keep primitive arithmetic.
private fun divisionByZero(): Nothing = throw ArithmeticException("Division by zero")

internal fun checkedDivisor(value: Byte): Byte = if (value.toInt() == 0) divisionByZero() else value
internal fun checkedDivisor(value: Short): Short = if (value.toInt() == 0) divisionByZero() else value
internal fun checkedDivisor(value: Int): Int = if (value == 0) divisionByZero() else value
internal fun checkedDivisor(value: Long): Long = if (value == 0L) divisionByZero() else value
internal fun checkedDivisor(value: UByte): UByte = if (value.toInt() == 0) divisionByZero() else value
internal fun checkedDivisor(value: UShort): UShort = if (value.toInt() == 0) divisionByZero() else value
internal fun checkedDivisor(value: UInt): UInt = if (value == 0u) divisionByZero() else value
internal fun checkedDivisor(value: ULong): ULong = if (value == 0uL) divisionByZero() else value
