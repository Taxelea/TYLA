package com.taxelea.focus.academic;
import java.time.*;
public class AcademicRulesChecks {
    static int tests=0;
    static void check(String name,boolean ok) { if(!ok) throw new AssertionError(name); tests++; System.out.println("PASS "+name); }
    public static void main(String[] args) {
        var monday=LocalDate.of(2026,12,7); var sunday=monday.plusDays(6);
        check("valid questions",AcademicRules.validActivity(50,40,60));
        check("unknown accuracy allowed",AcademicRules.validActivity(50,null,0));
        check("time-only activity",AcademicRules.validActivity(0,null,60));
        check("empty activity rejected",!AcademicRules.validActivity(0,null,0));
        check("excess correct answers rejected",!AcademicRules.validActivity(50,51,60));
        check("negative count rejected",!AcademicRules.validActivity(-1,null,60));
        check("negative correct rejected",!AcademicRules.validActivity(1,-1,60));
        check("duration beyond day rejected",!AcademicRules.validActivity(10,5,1441));
        check("same-date range",AcademicRules.validRange(monday,monday,31));
        check("reversed range rejected",!AcademicRules.validRange(sunday,monday,31));
        check("31-day inclusive range",AcademicRules.validRange(monday,monday.plusDays(30),31));
        check("32-day range rejected",!AcademicRules.validRange(monday,monday.plusDays(31),31));
        check("weekly recurring occurrence",AcademicRules.occurs(monday.plusWeeks(1),1,monday,null));
        check("wrong weekday excluded",!AcademicRules.occurs(sunday,1,monday,null));
        check("retired occurrence excluded",!AcademicRules.occurs(monday.plusWeeks(1),1,monday,sunday));
        check("retirement date inclusive",AcademicRules.occurs(monday,1,monday,monday));
        check("before effective date excluded",!AcademicRules.occurs(monday.minusWeeks(1),1,monday,null));
        check("same start/end rejected",!AcademicRules.validSlot(LocalTime.NOON,LocalTime.NOON));
        check("overnight slot rejected",!AcademicRules.validSlot(LocalTime.of(22,0),LocalTime.of(1,0)));
        check("adjacent slots do not overlap",!AcademicRules.overlaps(LocalTime.of(9,0),LocalTime.NOON,LocalTime.NOON,LocalTime.of(13,0)));
        check("intersecting slots overlap",AcademicRules.overlaps(LocalTime.of(9,0),LocalTime.NOON,LocalTime.of(11,0),LocalTime.of(13,0)));
        check("shared weekday in intersection",AcademicRules.sharedOccurrence(1,monday,sunday,monday,null));
        check("intersecting ranges without weekday",!AcademicRules.sharedOccurrence(1,monday.plusDays(1),sunday,monday,null));
        check("disjoint dates",!AcademicRules.sharedOccurrence(1,monday,sunday,monday.plusWeeks(1),null));
        check("weighted accuracy",Math.abs(AcademicRules.accuracy(60,100)-60)<0.001);
        check("no scored questions means unknown accuracy",AcademicRules.accuracy(0,0)==null);
        System.out.println(tests+" academic rule checks passed");
    }
}
