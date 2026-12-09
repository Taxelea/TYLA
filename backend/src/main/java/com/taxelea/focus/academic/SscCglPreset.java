package com.taxelea.focus.academic;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** User-selectable study plan, not an official SSC schedule. */
public final class SscCglPreset {
    private SscCglPreset() {}
    public static final String ID = "ssc-cgl-aso-mea-v2";
    public static final String NAME = "SSC CGL — ASO MEA";
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("h:mm a", Locale.US);
    public static String formatTime(LocalTime time) { return time.format(DISPLAY); }
    public record Block(int weekday, String subject, String title, String activityType,
                        LocalTime startTime, LocalTime endTime, int targetQuestions) {
        public String getStartTimeDisplay() { return formatTime(startTime); }
        public String getEndTimeDisplay() { return formatTime(endTime); }
        public long minutes() { return Duration.between(startTime,endTime).toMinutes(); }
    }
    private static Block block(int day,String subject,String title,String type,String start,String end,int target) {
        return new Block(day,subject,title,type,LocalTime.parse(start),LocalTime.parse(end),target);
    }
    public static List<Block> blocks() {
        List<Block> b=new ArrayList<>();
        for(int day=1;day<=6;day++) {
            b.add(block(day,"Mathematics","Maths lecture","LECTURE","08:00","10:00",0));
            b.add(block(day,"GK/GS","GK/GS lecture","LECTURE","10:30","12:30",0));
            b.add(block(day,"English","English lecture","LECTURE","13:00","14:00",0));
            b.add(block(day,"Mathematics","Maths PYQs and practice","PRACTICE","15:00","16:30",50));
            b.add(block(day,"GK/GS","GK/GS MCQs and recall","PRACTICE","16:45","17:45",40));
            b.add(block(day,"English","English PYQs and practice","PRACTICE","18:00","18:45",30));
            b.add(block(day,"Reasoning","Reasoning timed practice","PRACTICE","19:00","20:00",40));
            b.add(block(day,"Revision","Error log and revision","REVISION","20:30","21:00",0));
        }
        b.add(block(7,"Mock Tests","Timed mock / sectional test","MOCK","08:00","09:00",0));
        b.add(block(7,"Mock Tests","Mock analysis and error log","ANALYSIS","09:30","11:00",0));
        b.add(block(7,"Revision","Weekly revision and next-week planning","REVISION","16:00","17:00",0));
        return List.copyOf(b);
    }
}
