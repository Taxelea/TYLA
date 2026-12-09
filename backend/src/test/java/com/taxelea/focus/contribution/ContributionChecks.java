package com.taxelea.focus.contribution;
import java.time.*;
import java.util.*;
import static com.taxelea.focus.contribution.ContributionEngine.*;

public class ContributionChecks {
    static int count;
    static void eq(Object a,Object b,String label){if(!Objects.equals(a,b))throw new AssertionError(label+": "+a+" != "+b);count++;System.out.println("PASS "+label);}
    static final ZoneId IST=ZoneId.of("Asia/Kolkata");
    static final LocalDate TODAY=LocalDate.parse("2026-12-08");
    static final Instant NOW=TODAY.atTime(20,0).atZone(IST).toInstant();
    static Activity a(int offset,long q,long m){return new Activity(TODAY.plusDays(offset),q,m);}
    static long ms(LocalDate d,int h,int m,ZoneId z){return d.atTime(h,m).atZone(z).toInstant().toEpochMilli();}
    static Report r(List<Activity> a,List<Interval> s,Metric m){return report(a,s,IST,NOW,TODAY.minusDays(364),TODAY,m);}
    static Day day(Report r,LocalDate d){return r.days().stream().filter(x->x.date().equals(d)).findFirst().orElseThrow();}
    public static void main(String[] args){
        var empty=r(List.of(),List.of(),Metric.COMBINED);
        eq(empty.days().size(),365,"365-day calendar");eq(empty.activeDays(),0,"empty days");eq(empty.streak().current(),0,"empty current");eq(empty.streak().longest(),0,"empty longest");eq(empty.streak().lastActiveDate(),null,"empty last date");
        var q=r(List.of(a(-6,1,0),a(-5,25,0),a(-4,50,0),a(-2,100,0),a(-1,12,10),a(-1,8,15),a(0,0,60),a(1,500,0)),List.of(),Metric.QUESTIONS);
        eq(q.streak().current(),2,"yesterday grace");eq(q.streak().longest(),3,"longest before gap");eq(q.activeDays(),5,"distinct active dates");eq(q.questionsAttempted(),196L,"question sum and future exclusion");eq(q.manualMinutes(),85L,"manual minutes separate");eq(day(q,TODAY).active(),false,"manual-only does not qualify");eq(day(q,TODAY.minusDays(6)).level(),1,"question level 1");eq(day(q,TODAY.minusDays(5)).level(),2,"question level 2");eq(day(q,TODAY.minusDays(4)).level(),3,"question level 3");eq(day(q,TODAY.minusDays(2)).level(),4,"question level 4");
        eq(r(List.of(a(-2,1,0)),List.of(),Metric.QUESTIONS).streak().current(),0,"missed yesterday breaks streak");
        eq(r(List.of(a(-1,1,0),a(0,1,0)),List.of(),Metric.QUESTIONS).streak().current(),2,"today extends streak");
        long start=ms(TODAY.minusDays(1),23,30,IST), mid=ms(TODAY,0,0,IST), end=ms(TODAY,1,0,IST);
        var sessions=List.of(new Interval(start,mid+1800000),new Interval(mid,end),new Interval(start,mid+1800000),new Interval(end,end));
        var f=r(List.of(),sessions,Metric.FOCUS);
        eq(f.focusMillis(),5400000L,"overlap and duplicate union");eq(day(f,TODAY.minusDays(1)).focusMillis(),1800000L,"before midnight");eq(day(f,TODAY).focusMillis(),3600000L,"after midnight");eq(f.streak().current(),2,"focus streak");eq(day(f,TODAY).level(),2,"one-hour focus level");
        eq(r(List.of(),List.of(new Interval(start,start+59999)),Metric.FOCUS).activeDays(),0,"sub-minute excluded from streak");
        eq(r(List.of(),List.of(new Interval(start,start+60000)),Metric.FOCUS).activeDays(),1,"one minute qualifies");
        eq(r(List.of(a(0,20,0)),sessions,Metric.COMBINED).activeDays(),2,"combined does not double-count dates");
        eq(r(List.of(),sessions,Metric.QUESTIONS).activeDays(),0,"question filter ignores focus");
        eq(r(List.of(a(0,100,0)),List.of(),Metric.FOCUS).activeDays(),0,"focus filter ignores questions");
        var future=r(List.of(),List.of(new Interval(NOW.toEpochMilli()-30000,NOW.toEpochMilli()+30000)),Metric.COMBINED);
        eq(future.focusMillis(),30000L,"clip at now");
        var historical=report(List.of(a(-4,1,0),a(-3,1,0),a(-1,1,0)),List.of(),IST,NOW,TODAY.minusDays(2),TODAY.minusDays(2),Metric.QUESTIONS);
        eq(historical.streak().longest(),2,"lifetime streak outside display range");eq(historical.streak().current(),0,"historical date has no grace");eq(historical.activeDays(),0,"window only totals");
        var dst=ZoneId.of("America/New_York");LocalDate spring=LocalDate.parse("2026-03-08");
        long b=ms(spring,0,0,dst),e=ms(spring.plusDays(1),0,0,dst);
        eq(report(List.of(),List.of(new Interval(b,e)),dst,Instant.ofEpochMilli(e),spring,spring,Metric.FOCUS).focusMillis(),23*3600000L,"DST spring 23-hour day");
        LocalDate fall=LocalDate.parse("2026-11-01");b=ms(fall,0,0,dst);e=ms(fall.plusDays(1),0,0,dst);
        eq(report(List.of(),List.of(new Interval(b,e)),dst,Instant.ofEpochMilli(e),fall,fall,Metric.FOCUS).focusMillis(),25*3600000L,"DST fall 25-hour day");
        eq(r(List.of(a(0,1,0)),List.of(),Metric.QUESTIONS).activeDays(),1,"before deletion");eq(r(List.of(),List.of(),Metric.QUESTIONS).activeDays(),0,"after deletion recomputed");
        try{report(List.of(),List.of(),IST,NOW,TODAY.minusDays(366),TODAY,Metric.COMBINED);throw new AssertionError("range accepted");}catch(IllegalArgumentException ex){count++;System.out.println("PASS oversized range rejected");}
        var mocks=report(List.of(a(0,10,0)),List.of(),List.of(new MockDay(TODAY,2),new MockDay(TODAY.minusDays(1),1),new MockDay(TODAY.plusDays(1),5)),IST,NOW,TODAY.minusDays(1),TODAY,Metric.COMBINED);
        eq(mocks.mocksCompleted(),3L,"mock count excludes future");eq(mocks.questionsAttempted(),10L,"mock questions not added to practice");eq(mocks.streak().current(),2,"mock qualifies combined streak");eq(day(mocks,TODAY).mocksCompleted(),2L,"daily mock count");eq(day(mocks,TODAY).level(),2,"combined mock intensity");
        var only=report(List.of(a(0,10,0)),List.of(),List.of(new MockDay(TODAY.minusDays(1),8)),IST,NOW,TODAY.minusDays(1),TODAY,Metric.MOCKS);
        eq(only.activeDays(),1,"mock-only metric");eq(day(only,TODAY.minusDays(1)).level(),4,"mock level capped");eq(day(only,TODAY).active(),false,"mock metric ignores practice");
        System.out.println(count+" contribution checks passed");
    }
}
