package io.github.fenrur.signal.impl

import kotlin.native.concurrent.ThreadLocal

@ThreadLocal
internal actual val graphContext = GraphContext()
