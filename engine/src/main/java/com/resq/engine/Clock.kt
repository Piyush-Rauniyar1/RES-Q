package com.resq.engine

/** Time source for the engine. Monotonic milliseconds, used for scheduling. */
interface Clock {
    fun nowMs(): Long
}

/** A clock tests can move by hand. */
class ManualClock(var now: Long = 0L) : Clock {
    override fun nowMs(): Long = now
    fun advance(ms: Long) { now += ms }
}
