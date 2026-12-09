package com.taxelea.core
import java.time.*
fun main() {
    val zone=ZoneId.of("Asia/Kolkata")
    val day=LocalDate.parse("2026-12-07")
    val time=LocalTime.parse("07:45")
    fun at(d: String,t: String)=LocalDate.parse(d).atTime(LocalTime.parse(t)).atZone(zone).toInstant()
    var n=0
    fun expect(name:String,actual:Instant?,expected:Instant?) {check(actual==expected){"$name: $actual != $expected"};println("PASS $name");n++}
    fun next(repeat:String,after:Instant)=ReminderTiming.next(day,time,repeat,after,zone)
    expect("one-time future",next("ONCE",at("2026-12-07","07:44")),at("2026-12-07","07:45"))
    expect("one-time already fired",next("ONCE",at("2026-12-07","07:45")),null)
    expect("daily before original start",next("DAILY",at("2026-12-01","09:00")),at("2026-12-07","07:45"))
    expect("daily after today's time",next("DAILY",at("2026-12-09","09:00")),at("2026-12-10","07:45"))
    expect("daily after reboot before time",next("DAILY",at("2026-12-09","05:00")),at("2026-12-09","07:45"))
    expect("weekly next Monday",next("WEEKLY",at("2026-12-09","09:00")),at("2026-12-14","07:45"))
    expect("weekly current Monday",next("WEEKLY",at("2026-12-14","07:00")),at("2026-12-14","07:45"))
    expect("weekly already fired",next("WEEKLY",at("2026-12-14","07:46")),at("2026-12-21","07:45"))
    val ny=ZoneId.of("America/New_York")
    val before=LocalDate.parse("2026-03-07").atTime(8,0).atZone(ny).toInstant()
    expect("civil time across daylight saving",ReminderTiming.next(LocalDate.parse("2026-03-07"),LocalTime.of(8,0),"DAILY",before,ny),LocalDate.parse("2026-03-08").atTime(8,0).atZone(ny).toInstant())
    println("$n reminder timing checks passed")
}
