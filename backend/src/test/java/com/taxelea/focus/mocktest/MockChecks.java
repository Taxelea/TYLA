package com.taxelea.focus.mocktest;
import java.util.*;
import java.math.BigDecimal;
import static com.taxelea.focus.mocktest.MockScoring.*;
public class MockChecks {
    static int count;
    static void eq(Object a,Object b,String label){if(!Objects.equals(a,b))throw new AssertionError(label+": "+a+" != "+b);count++;System.out.println("PASS "+label);}
    static void reject(Runnable r,String label){try{r.run();throw new AssertionError(label);}catch(IllegalArgumentException e){count++;System.out.println("PASS "+label);}}
    static List<Section> sections(Preset p,int correct,int wrong){return rules(p).stream().map(r->new Section(r.subject(),r.questions(),correct,wrong,r.correctMarkCents(),r.wrongPenaltyCents(),r.qualifying())).toList();}
    static Section custom(int q,int c,int w,int points,int penalty){return new Section(Subject.MATHEMATICS,q,c,w,points,penalty,false);}
    public static void main(String[] args){
        var i=calculate(Preset.TIER_I,sections(Preset.TIER_I,20,3));
        eq(i.main().marksCents(),15400L,"tier I score");eq(i.main().maximumCents(),20000L,"tier I max");eq(i.main().attempted(),92,"attempted");eq(i.main().unattempted(),8,"unattempted");eq(i.main().correct(),80,"correct");eq(i.main().incorrect(),12,"incorrect");eq(i.main().penaltyCents(),600L,"negative marking");eq(i.main().accuracy(),new BigDecimal("86.96"),"weighted accuracy");eq(i.main().percentage(),new BigDecimal("77.00"),"score percentage");eq(i.qualifying().maximumCents(),0L,"no qualifying section tier I");
        var ii=calculate(Preset.TIER_II,sections(Preset.TIER_II,15,3));
        eq(ii.main().maximumCents(),39000L,"tier II merit max");eq(ii.qualifying().maximumCents(),6000L,"computer max");eq(ii.main().marksCents(),16800L,"tier II merit score");eq(ii.qualifying().marksCents(),4200L,"computer score separate");eq(ii.main().attempted(),72,"computer attempts excluded");eq(ii.sections().size(),5,"five tier II sections");
        var empty=calculate(Preset.TIER_I,sections(Preset.TIER_I,0,0));eq(empty.main().accuracy(),null,"unattempted accuracy unknown");eq(empty.main().marksCents(),0L,"zero score");
        var negative=calculate(Preset.TIER_I,sections(Preset.TIER_I,0,25));eq(negative.main().marksCents(),-5000L,"negative scores retained");
        var c=calculate(Preset.CUSTOM,List.of(custom(10,3,2,175,25)));eq(c.main().marksCents(),475L,"custom hundredths exact");eq(c.main().maximumCents(),1750L,"custom max");
        reject(()->calculate(Preset.CUSTOM,List.of(custom(10,10,1,200,50))),"excess attempts rejected");reject(()->calculate(Preset.CUSTOM,List.of(custom(10,-1,1,200,50))),"negative counts rejected");reject(()->calculate(Preset.CUSTOM,List.of(custom(10,1,1,0,50))),"zero positive marks rejected");reject(()->calculate(Preset.CUSTOM,List.of(custom(10,1,1,200,-1))),"negative penalty rejected");reject(()->calculate(Preset.CUSTOM,List.of(custom(10,1,1,200,50),custom(10,1,1,200,50))),"duplicate sections rejected");reject(()->calculate(Preset.TIER_I,sections(Preset.TIER_I,1,1).subList(0,3)),"missing preset section rejected");reject(()->calculate(Preset.TIER_II,sections(Preset.TIER_I,1,1)),"wrong preset rejected");reject(()->calculate(Preset.CUSTOM,List.of()),"empty test rejected");reject(()->calculate(Preset.CUSTOM,List.of(new Section(Subject.COMPUTER,20,10,0,300,100,true))),"qualifying only rejected");
        var weighted=combine(List.of(c.main(),i.main()));eq(weighted.correct(),83,"aggregate correct");eq(weighted.attempted(),97,"aggregate attempts");eq(weighted.accuracy(),new BigDecimal("85.57"),"aggregate weighted accuracy");eq(combine(List.of()).percentage(),null,"empty analytics no percentage");
        System.out.println(count+" mock checks passed");
    }
}
