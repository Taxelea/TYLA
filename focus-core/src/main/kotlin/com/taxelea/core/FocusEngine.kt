package com.taxelea.core

import java.util.UUID

enum class Status { RUNNING, COMPLETED, INTERRUPTED }
data class Session(val id: String, val startedAtMs: Long, val startTickMs: Long,
    val allowed: Set<String>, val status: Status = Status.RUNNING,
    val elapsedMs: Long = 0, val endedAtMs: Long? = null, val reason: String? = null)

/** Pure domain logic. Caller serializes commands and supplies a monotonic clock. */
class FocusEngine(private val selfPackage: String) {
    var session: Session? = null
        private set
    fun start(approved: Set<String>, wallMs: Long, tickMs: Long): Session {
        check(session?.status != Status.RUNNING) { "Session already running" }
        require(tickMs >= 0 && wallMs >= 0)
        return Session(UUID.randomUUID().toString(), wallMs, tickMs,
            (approved + selfPackage).toSet()).also { session = it }
    }
    fun elapsed(tickMs: Long): Long = session?.let {
        if (it.status == Status.RUNNING) (tickMs - it.startTickMs).coerceAtLeast(0) else it.elapsedMs
    } ?: 0
    fun foreground(packageName: String, tickMs: Long): Session? {
        val s = session ?: return null
        if (s.status != Status.RUNNING || packageName in s.allowed) return s
        return finish(tickMs, Status.INTERRUPTED, "UNAPPROVED_APP")
    }
    fun complete(tickMs: Long) = finish(tickMs, Status.COMPLETED, "MANUAL_STOP")
    fun interrupt(tickMs: Long, reason: String) = finish(tickMs, Status.INTERRUPTED, reason)
    private fun finish(tickMs: Long, status: Status, reason: String): Session? {
        val s = session ?: return null
        if (s.status != Status.RUNNING) return s
        val duration = (tickMs - s.startTickMs).coerceAtLeast(0)
        return s.copy(status = status, elapsedMs = duration,
            endedAtMs = s.startedAtMs + duration, reason = reason).also { session = it }
    }
}
