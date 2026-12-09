package com.taxelea.core
import java.time.*

/** Computes the next scheduled occurrence, using civil time rather than adding 24h milliseconds. */
object ReminderTiming {
    fun next(date: LocalDate, time: LocalTime, repeat: String, after: Instant, zone: ZoneId): Instant? {
        require(repeat in setOf("ONCE", "DAILY", "WEEKLY"))
        var day = date
        val today = after.atZone(zone).toLocalDate()
        if (repeat != "ONCE" && day < today) {
            day = if (repeat == "DAILY") today else today.plusDays(((date.dayOfWeek.value - today.dayOfWeek.value + 7)%7).toLong())
        }
        var target = day.atTime(time).atZone(zone).toInstant()
        if (target <= after) {
            if (repeat == "ONCE") return null
            target = day.plusDays(if (repeat == "WEEKLY") 7 else 1).atTime(time).atZone(zone).toInstant()
        }
        return target
    }
}
