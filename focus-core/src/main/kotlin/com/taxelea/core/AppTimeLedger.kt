package com.taxelea.core

/** Exclusive foreground-time attribution. Caller supplies ordered monotonic events.
 * Unknown or unauthorized packages must terminate the session, not accrue time. */
class AppTimeLedger(initialPackage: String, private val startTick: Long, allowed: Set<String>) {
    private val approved = allowed.toSet()
    private var current = initialPackage
    private var cursor = startTick
    private var closed = false
    private val totals = linkedMapOf<String, Long>()
    init { require(initialPackage in approved && startTick >= 0) }
    fun switchTo(pkg: String, tick: Long) {
        check(!closed)
        require(pkg in approved)
        // Stale events never rewrite already attributed intervals.
        if (tick < cursor) return
        accrue(tick)
        current = pkg
    }
    private fun accrue(tick: Long) {
        val end = tick.coerceAtLeast(cursor)
        totals[current] = (totals[current] ?: 0L) + end - cursor
        cursor = end
    }
    fun finish(tick: Long): Map<String, Long> {
        if (!closed) { accrue(tick); closed = true }
        return totals.filterValues { it > 0 }.toMap()
    }
}
