/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.topology;
import org.jyapras.sim.model.*;
import static org.jyapras.sim.infrastructure.Infrastructure.*;
import java.util.*;import java.nio.file.*;
public final class TopologyCheck {
    private int n;private void check(boolean b){if(!b)throw new AssertionError("Check "+(n+1));n++;}
    public int run() throws Exception {
        var d=Design.figure5();var r=new EnergyRequest("Q","D",Set.of("S"),10,0,1,10);var c=PathAnalysis.analyze(d,r,.5,2);
        check(c.size()==2);check(c.get(0).links().equals(List.of("a1","a2")));check(Math.abs(c.get(0).boundWh()-7.448)<1e-8);check(!c.get(0).feasible());check(Math.abs(c.get(1).boundWh()-10)<1e-8);check(c.get(1).feasible());check(!PathAnalysis.analyze(d,r,.5,1).getFirst().feasible());
        var moved=d.move("A",123,456);check(moved.graph().device("A").x()==123);check(d.graph().device("A").x()==340);
        var f=Files.createTempFile("jyapras-",".jyp");try{moved.save(f);var o=Design.open(f);check(o.graph().devices().equals(moved.graph().devices()));check(o.graph().ports().equals(moved.graph().ports()));check(o.graph().links().equals(moved.graph().links()));check(o.sources().equals(moved.sources()));Files.writeString(f,"bad");try{Design.open(f);throw new AssertionError("Invalid document accepted");}catch(java.io.IOException expected){n++;}}finally{Files.deleteIfExists(f);}
        check(d.deleteDevice("A").graph().links().size()==2);check(d.deleteLink("a1").graph().ports().size()==6);check(PathAnalysis.analyze(d.deleteDevice("A"),r,.5,2).size()==1);
        try{d.connect("bad","D","S",1,1);throw new AssertionError("Invalid direction accepted");}catch(IllegalArgumentException expected){n++;}
        check(PathAnalysis.analyze(d.budget("S",new Design.Budget(12,4)),r,.5,2).stream().noneMatch(PathAnalysis.Candidate::feasible));
        check(PathAnalysis.analyze(d.linkSettings("a1",.98,12),r,.5,2).getFirst().feasible());
        System.out.printf(Locale.ROOT,"Figure 5 topology: A=%.3f Wh, B=%.3f Wh%n",c.get(0).boundWh(),c.get(1).boundWh());return n;
    }
    public static void main(String[] args)throws Exception{System.out.println("TOPOLOGY_CHECKS_PASS="+new TopologyCheck().run());}
}
