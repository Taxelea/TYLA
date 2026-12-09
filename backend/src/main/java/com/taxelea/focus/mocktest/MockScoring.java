package com.taxelea.focus.mocktest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** All marks are represented in hundredths to avoid floating-point errors. */
public final class MockScoring {
    private MockScoring() {}
    public enum Preset { TIER_I, TIER_II, CUSTOM }
    public enum Subject { MATHEMATICS, REASONING, GK_GS, ENGLISH, COMPUTER }
    public record Rule(Subject subject,int questions,int correctMarkCents,int wrongPenaltyCents,boolean qualifying) {}
    public record Section(Subject subject,int questions,int correct,int incorrect,int correctMarkCents,int wrongPenaltyCents,boolean qualifying) {}
    public record Score(long marksCents,long maximumCents,long penaltyCents,int attempted,int correct,int incorrect,int unattempted,BigDecimal accuracy,BigDecimal percentage) {}
    public record Result(Score main,Score qualifying,Map<Subject,Score> sections) {}
    public static List<Rule> rules(Preset p) {
        return switch(p) {
            case TIER_I -> List.of(new Rule(Subject.MATHEMATICS,25,200,50,false),new Rule(Subject.REASONING,25,200,50,false),new Rule(Subject.GK_GS,25,200,50,false),new Rule(Subject.ENGLISH,25,200,50,false));
            case TIER_II -> List.of(new Rule(Subject.MATHEMATICS,30,300,100,false),new Rule(Subject.REASONING,30,300,100,false),new Rule(Subject.GK_GS,25,300,100,false),new Rule(Subject.ENGLISH,45,300,100,false),new Rule(Subject.COMPUTER,20,300,100,true));
            case CUSTOM -> List.of();
        };
    }
    public static Result calculate(Preset preset,List<Section> sections) {
        if(preset==null||sections==null||sections.isEmpty()||sections.size()>5) throw new IllegalArgumentException("Invalid preset or sections");
        var map=new EnumMap<Subject,Score>(Subject.class);
        var main=new ArrayList<Score>(); var qual=new ArrayList<Score>();
        var expected=rules(preset);
        for(var s:sections) {
            if(s==null||s.subject()==null||s.questions()<1||s.questions()>1000||s.correct()<0||s.incorrect()<0||((long)s.correct()+s.incorrect())>s.questions()||s.correctMarkCents()<1||s.correctMarkCents()>10000||s.wrongPenaltyCents()<0||s.wrongPenaltyCents()>10000) throw new IllegalArgumentException("Invalid section counts or scoring rule");
            if(preset!=Preset.CUSTOM&&!expected.contains(new Rule(s.subject(),s.questions(),s.correctMarkCents(),s.wrongPenaltyCents(),s.qualifying()))) throw new IllegalArgumentException("Section does not match preset");
            var score=score((long)s.correct()*s.correctMarkCents()-(long)s.incorrect()*s.wrongPenaltyCents(),(long)s.questions()*s.correctMarkCents(),(long)s.incorrect()*s.wrongPenaltyCents(),s.correct(),s.incorrect(),s.questions()-s.correct()-s.incorrect());
            if(map.put(s.subject(),score)!=null) throw new IllegalArgumentException("Duplicate section");
            (s.qualifying()?qual:main).add(score);
        }
        if(preset!=Preset.CUSTOM&&map.size()!=expected.size()) throw new IllegalArgumentException("All preset sections required");
        if(main.isEmpty()) throw new IllegalArgumentException("At least one scored section required");
        return new Result(combine(main),combine(qual),Collections.unmodifiableMap(map));
    }
    public static Score combine(Collection<Score> scores) {
        long m=0,max=0,p=0;int c=0,w=0,u=0;
        for(var s:scores){m+=s.marksCents();max+=s.maximumCents();p+=s.penaltyCents();c+=s.correct();w+=s.incorrect();u+=s.unattempted();}
        return score(m,max,p,c,w,u);
    }
    private static Score score(long marks,long max,long penalty,int c,int w,int u) {
        return new Score(marks,max,penalty,c+w,c,w,u,percent(c,(long)c+w),percent(marks,max));
    }
    private static BigDecimal percent(long n,long d) {return d==0?null:BigDecimal.valueOf(n).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(d),2,RoundingMode.HALF_UP);}
}
