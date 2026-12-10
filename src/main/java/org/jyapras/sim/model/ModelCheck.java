/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.model;
import org.jyapras.sim.infrastructure.Infrastructure;
import static org.jyapras.sim.infrastructure.Infrastructure.*;
import java.util.*;
/** Deterministic analytical fixture; not a workload experiment. */
public final class ModelCheck {
    private int count;
    private void near(double actual,double expected){if(!Double.isFinite(actual)||Math.abs(actual-expected)>1e-8)throw new AssertionError(actual+" != "+expected);count++;}
    private void rejects(Runnable action){try{action.run();}catch(IllegalArgumentException expected){count++;return;}throw new AssertionError("Expected rejection");}
    public int run(){
        var ds=List.of(new Device("S",Kind.SOURCE,0,0),new Device("A",Kind.ROUTER,1,0),new Device("B",Kind.ROUTER,1,1),new Device("D",Kind.LOAD,2,0));
        var ps=List.of(new Port("sa","S",Direction.OUTPUT),new Port("sb","S",Direction.OUTPUT),new Port("ai","A",Direction.INPUT),new Port("ao","A",Direction.OUTPUT),new Port("bi","B",Direction.INPUT),new Port("bo","B",Direction.OUTPUT),new Port("da","D",Direction.INPUT),new Port("db","D",Direction.INPUT));
        var ls=List.of(new Link("a1","sa","ai",.98,8),new Link("a2","ao","da",.95,12),new Link("b1","sb","bi",.96,12),new Link("b2","bo","db",.96,12));
        var g=new Infrastructure(ds,ps,ls);var a=new EnergyPath(g,List.of("a1","a2"));var b=new EnergyPath(g,List.of("b1","b2"));var r=new EnergyRequest("Q","D",Set.of("S"),10,0,1,10);
        near(a.efficiency(),.931);near(b.efficiency(),.9216);near(a.suffixEfficiency(1),.95);near(b.inputW(0,10),10/.9216);near(b.lossW(10),10/.9216-10);
        double da=FixedPathBound.deliverableWh(a,r,.5,12,t->12,(id,t)->g.link(id).capacityW(),t->true);
        double db=FixedPathBound.deliverableWh(b,r,.5,12,t->12,(id,t)->g.link(id).capacityW(),t->true);
        near(da,7.448);near(db,10);near(FixedPathBound.deliverableWh(b,r,.5,12,t->12,(id,t)->g.link(id).capacityW(),t->t==0),5);
        near(FixedPathBound.deliverableWh(b,r,.5,4,t->12,(id,t)->g.link(id).capacityW(),t->true),4*.9216);
        rejects(()->new Link("bad","sa","ai",Double.NaN,8));rejects(()->new Link("bad","sa","ai",1.1,8));rejects(()->new Link("bad","sa","ai",.9,-1));rejects(()->new EnergyPath(g,List.of("a1","b2")));rejects(()->new Infrastructure(ds,ps,List.of(ls.getFirst(),new Link("dup","sa","ai",.9,1))));
        rejects(()->FixedPathBound.deliverableWh(b,r,.5,12,t->12,(id,t)->999,t->true));
        System.out.printf(java.util.Locale.ROOT,"Figure 5 analytical fixture: A=%.3f Wh, B=%.3f Wh%n",da,db);return count;
    }
    public static void main(String[] args){System.out.println("MODEL_CHECKS_PASS="+new ModelCheck().run());}
}
