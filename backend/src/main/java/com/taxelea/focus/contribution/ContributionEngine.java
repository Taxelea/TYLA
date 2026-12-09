package com.taxelea.focus.contribution;

import java.time.*;
import java.util.*;

/** Pure, deterministic aggregation of recorded activity, independent of Spring. */
public final class ContributionEngine {
    private ContributionEngine() {}
    public enum Metric { QUESTIONS, FOCUS, COMBINED, MOCKS }
    public record Activity(LocalDate date,long questions,long manualMinutes) {}
    public record MockDay(LocalDate date,long count) {}
    public record Interval(long startMs,long endMs) {}
    public record Day(LocalDate date,long questionsAttempted,long manualMinutes,long focusMillis,boolean active,int level,long mocksCompleted) {}
    public record Streak(int current,int longest,LocalDate lastActiveDate) {}
    public record Report(LocalDate from,LocalDate to,String timezone,Metric metric,Streak streak,
                         int activeDays,long questionsAttempted,long manualMinutes,long focusMillis,List<Day> days,long mocksCompleted) {}
    private static final class Totals { long questions,manual,focus,mocks; }

    public static Report report(Collection<Activity> activities,Collection<Interval> sessions,
            ZoneId zone,Instant now,LocalDate from,LocalDate to,Metric metric) {
        return report(activities,sessions,List.of(),zone,now,from,to,metric);
    }
    public static Report report(Collection<Activity> activities,Collection<Interval> sessions,Collection<MockDay> mocks,
            ZoneId zone,Instant now,LocalDate from,LocalDate to,Metric metric) {
        Objects.requireNonNull(metric);
        LocalDate today=now.atZone(zone).toLocalDate();
        if(from.isAfter(to)||to.isAfter(today)||from.plusDays(365).isBefore(to))
            throw new IllegalArgumentException("Select an inclusive range of 1–366 days ending no later than today");
        var totals=new TreeMap<LocalDate,Totals>();
        for(var a:activities) {
            if(a.date().isAfter(to)) continue;
            var t=totals.computeIfAbsent(a.date(),k->new Totals());
            t.questions+=a.questions(); t.manual+=a.manualMinutes();
        }
        for(var m:mocks) if(!m.date().isAfter(to)&&m.count()>0) totals.computeIfAbsent(m.date(),k->new Totals()).mocks+=m.count();
        long cutoff=Math.min(now.toEpochMilli(),to.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli());
        // Union intervals before allocating to dates: duplicate/overlapping device sessions count once.
        var sorted=sessions.stream().filter(s->s.startMs()<Math.min(s.endMs(),cutoff))
            .sorted(Comparator.comparingLong(Interval::startMs)).toList();
        long start=0,end=0; boolean open=false;
        for(var s:sorted) {
            long clippedEnd=Math.min(s.endMs(),cutoff);
            if(!open){start=s.startMs();end=clippedEnd;open=true;}
            else if(s.startMs()<=end) end=Math.max(end,clippedEnd);
            else {allocate(totals,start,end,zone);start=s.startMs();end=clippedEnd;}
        }
        if(open) allocate(totals,start,end,zone);
        // Lifetime-through-to streak, independent of the selected display window.
        int run=0,best=0; LocalDate last=null;
        for(var e:totals.entrySet()) {
            if(!active(e.getValue(),metric)) continue;
            run=last!=null&&last.plusDays(1).equals(e.getKey())?run+1:1;
            best=Math.max(best,run);last=e.getKey();
        }
        // Yesterday's streak survives until the end of today. Historical as-of dates are closed.
        int current=last!=null&&(last.equals(to)||(to.equals(today)&&last.equals(to.minusDays(1))))?run:0;
        List<Day> days=new ArrayList<>(); long q=0,m=0,f=0,mockCount=0; int activeDays=0;
        for(LocalDate d=from;!d.isAfter(to);d=d.plusDays(1)) {
            var t=totals.getOrDefault(d,new Totals()); boolean a=active(t,metric);
            days.add(new Day(d,t.questions,t.manual,t.focus,a,level(t,metric),t.mocks));
            q+=t.questions;m+=t.manual;f+=t.focus;mockCount+=t.mocks;if(a)activeDays++;
        }
        return new Report(from,to,zone.getId(),metric,new Streak(current,best,last),activeDays,q,m,f,List.copyOf(days),mockCount);
    }
    private static void allocate(Map<LocalDate,Totals> totals,long start,long end,ZoneId zone) {
        while(start<end) {
            LocalDate date=Instant.ofEpochMilli(start).atZone(zone).toLocalDate();
            long boundary=date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
            long next=Math.min(end,boundary);
            totals.computeIfAbsent(date,k->new Totals()).focus+=next-start;
            start=next;
        }
    }
    private static boolean active(Totals t,Metric metric) {return level(t,metric)>0;}
    private static int level(Totals t,Metric metric) {
        int q=t.questions==0?0:t.questions<25?1:t.questions<50?2:t.questions<100?3:4;
        int f=t.focus<60_000?0:t.focus<3_600_000?1:t.focus<10_800_000?2:t.focus<21_600_000?3:4;
        return switch(metric){case QUESTIONS->q;case FOCUS->f;case MOCKS->(int)Math.min(4,t.mocks);case COMBINED->Math.max(Math.max(q,f),(int)Math.min(4,t.mocks));};
    }
}
