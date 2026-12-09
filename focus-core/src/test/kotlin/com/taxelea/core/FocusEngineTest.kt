package com.taxelea.core

fun main() {
    var count = 0
    fun test(name: String, body: () -> Unit) { body(); println("PASS $name"); count++ }
    val self = "com.taxelea.android"
    val discord = "com.discord"
    val educational = "example.teacher"
    val engine = FocusEngine(self)
    val approved = mutableSetOf(discord, educational)
    test("starts at zero") { engine.start(approved, 100000, 1000); check(engine.elapsed(1000) == 0L) }
    test("allows TAXELEA") { check(engine.foreground(self, 2000)?.status == Status.RUNNING) }
    test("allows Discord") { check(engine.foreground(discord, 3000)?.status == Status.RUNNING) }
    test("allows teacher app") { check(engine.foreground(educational, 4000)?.status == Status.RUNNING) }
    test("allowlist snapshot is immutable from caller changes") { approved.add("other"); check("other" !in engine.session!!.allowed) }
    test("duplicate start rejected") { check(runCatching { engine.start(emptySet(), 100000, 4000) }.isFailure) }
    test("unauthorized app interrupts and preserves earned time") { val s = engine.foreground("other", 5000)!!; check(s.status == Status.INTERRUPTED && s.elapsedMs == 4000L && s.endedAtMs == 104000L) }
    test("returning to Discord does not resume") { check(engine.foreground(discord, 6000)?.status == Status.INTERRUPTED); check(engine.elapsed(7000) == 4000L) }
    test("manual restart uses a new ID and resets time") { val old = engine.session!!.id; check(engine.start(setOf(discord), 200000, 8000).id != old); check(engine.elapsed(8000) == 0L) }
    test("manual stop saves exact duration") { check(engine.complete(12500)?.elapsedMs == 4500L); check(engine.session!!.status == Status.COMPLETED) }
    test("terminal transition is idempotent") { check(engine.interrupt(20000, "SCREEN_OFF")?.status == Status.COMPLETED); check(engine.elapsed(20000) == 4500L) }
    test("screen-off interrupt") { engine.start(emptySet(), 300000, 21000); check(engine.interrupt(22000,"SCREEN_OFF")?.reason == "SCREEN_OFF") }
    test("permission-loss interrupt") { engine.start(emptySet(), 400000, 23000); check(engine.interrupt(24000,"PERMISSION_REVOKED")?.status == Status.INTERRUPTED) }
    test("negative clock delta never counts time") { engine.start(emptySet(), 500000, 25000); check(engine.complete(24000)?.elapsedMs == 0L) }
    test("app times partition earned time") {
        val ledger = AppTimeLedger(self, 1000, setOf(self, discord, educational))
        ledger.switchTo(discord, 2000); ledger.switchTo(educational, 5000)
        check(ledger.finish(9000) == mapOf(self to 1000L, discord to 3000L, educational to 4000L))
    }
    test("repeated foreground event does not double count") {
        val ledger = AppTimeLedger(self, 0, setOf(self, discord))
        ledger.switchTo(discord, 100); ledger.switchTo(discord, 200)
        check(ledger.finish(300).values.sum() == 300L)
    }
    test("unauthorized app never earns time") {
        val ledger = AppTimeLedger(self, 0, setOf(self))
        check(runCatching { ledger.switchTo("blocked", 200) }.isFailure)
        check(ledger.finish(200) == mapOf(self to 200L))
    }
    test("stale events do not change foreground attribution") {
        val ledger = AppTimeLedger(self, 100, setOf(self, discord))
        ledger.switchTo(discord, 200); ledger.switchTo(self, 150)
        check(ledger.finish(400)[discord] == 200L)
    }
    test("ledger terminal result is idempotent") {
        val ledger = AppTimeLedger(self, 0, setOf(self))
        check(ledger.finish(100) == ledger.finish(1000))
        check(runCatching { ledger.switchTo(self, 2000) }.isFailure)
    }
    test("zero duration yields empty breakdown") {
        check(AppTimeLedger(self, 10, setOf(self)).finish(10).isEmpty())
    }
    println("$count tests passed")
}
