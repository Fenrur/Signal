package io.github.fenrur.signal.impl

private val context = ThreadLocal.withInitial(::GraphContext)
internal actual val graphContext: GraphContext get() = context.get()
