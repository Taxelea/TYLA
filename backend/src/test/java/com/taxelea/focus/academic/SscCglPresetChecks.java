package com.taxelea.focus.academic;
import java.util.*;
public final class SscCglPresetChecks {
    private static int checks;
    private static void check(boolean condition,String label) {
        if(!condition) throw new AssertionError(label); checks++;
    }
    public static void main(String[] args) {
        var blocks=SscCglPreset.blocks();
        check(SscCglPreset.formatTime(java.time.LocalTime.NOON).equals("12:00 PM"),"noon");
        check(SscCglPreset.formatTime(java.time.LocalTime.MIDNIGHT).equals("12:00 AM"),"midnight");
        check(blocks.size()==51,"51 recurring blocks");
        for(int day=1;day<=7;day++) {
            final int d=day;
            var b=blocks.stream().filter(x->x.weekday()==d).toList();
            check(b.get(0).startTime().equals(java.time.LocalTime.of(8,0)),"8 AM start");
            check(b.get(0).getStartTimeDisplay().equals("8:00 AM"),"AM display");
            check(b.get(b.size()-1).getEndTimeDisplay().equals(day<=6?"9:00 PM":"5:00 PM"),"PM display");
            check(b.size()==(day<=6?8:3),"daily block count");
            check(b.stream().mapToLong(SscCglPreset.Block::minutes).sum()==(day<=6?585:210),"daily minutes");
            for(int i=1;i<b.size();i++) check(!b.get(i).startTime().isBefore(b.get(i-1).endTime()),"no overlap");
            if(day<=6) {
                var lectures=b.stream().filter(x->x.activityType().equals("LECTURE")).toList();
                check(lectures.size()==3,"three lectures");
                check(lectures.get(0).subject().equals("Mathematics")&&lectures.get(0).minutes()==120,"maths 2h");
                check(lectures.get(1).subject().equals("GK/GS")&&lectures.get(1).minutes()==120,"GK/GS 2h");
                check(lectures.get(2).subject().equals("English")&&lectures.get(2).minutes()==60,"English 1h");
                check(b.subList(3,7).stream().allMatch(x->x.activityType().equals("PRACTICE")),"practice after lectures");
                check(b.stream().mapToInt(SscCglPreset.Block::targetQuestions).sum()==160,"daily questions");
            }
        }
        check(blocks.stream().mapToLong(SscCglPreset.Block::minutes).sum()==3720,"weekly minutes");
        check(blocks.stream().mapToInt(SscCglPreset.Block::targetQuestions).sum()==960,"weekly questions");
        check(blocks.stream().filter(b->b.activityType().equals("LECTURE")).mapToLong(SscCglPreset.Block::minutes).sum()==1800,"weekly lecture time");
        check(blocks.stream().filter(b->b.activityType().equals("MOCK")).count()==1,"weekly mock");
        System.out.println("SSC CGL preset: "+checks+" checks passed");
    }
}
