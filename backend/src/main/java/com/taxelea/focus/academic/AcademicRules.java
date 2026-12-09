package com.taxelea.focus.academic;

import java.time.*;

/** Pure rules shared by the HTTP adapter and dependency-free regression checks. */
public final class AcademicRules {
    private AcademicRules() {}
    public static boolean validActivity(int attempted, Integer correct, int minutes) {
        return attempted >= 0 && attempted <= 100000 && minutes >= 0 && minutes <= 1440
            && (attempted > 0 || minutes > 0) && (correct == null || (correct >= 0 && correct <= attempted));
    }
    public static boolean validRange(LocalDate from, LocalDate to, int maxDays) {
        return from != null && to != null && !to.isBefore(from)
            && java.time.temporal.ChronoUnit.DAYS.between(from,to) < maxDays;
    }
    public static boolean occurs(LocalDate date, int weekday, LocalDate from, LocalDate until) {
        return !date.isBefore(from) && (until == null || !date.isAfter(until))
            && date.getDayOfWeek().getValue() == weekday;
    }
    public static boolean validSlot(LocalTime start, LocalTime end) {
        return start != null && end != null && start.isBefore(end);
    }
    public static boolean overlaps(LocalTime start, LocalTime end, LocalTime otherStart, LocalTime otherEnd) {
        return start.isBefore(otherEnd) && otherStart.isBefore(end);
    }
    public static boolean sharedOccurrence(int weekday, LocalDate from, LocalDate until, LocalDate otherFrom, LocalDate otherUntil) {
        LocalDate lo=from.isAfter(otherFrom)?from:otherFrom;
        LocalDate hi=otherUntil==null||until.isBefore(otherUntil)?until:otherUntil;
        if(lo.isAfter(hi)) return false;
        int days=Math.floorMod(weekday-lo.getDayOfWeek().getValue(),7);
        return java.time.temporal.ChronoUnit.DAYS.between(lo,hi)>=days;
    }
    public static Double accuracy(long correct, long scoredAttempts) {
        return scoredAttempts == 0 ? null : 100.0 * correct / scoredAttempts;
    }
}
