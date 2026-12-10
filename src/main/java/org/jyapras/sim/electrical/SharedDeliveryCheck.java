/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.util.*;
import static org.jyapras.sim.electrical.Electrical.*;
public final class SharedDeliveryCheck {
 static int count;static void check(boolean b,String s){if(!b)throw new AssertionError(s);count++;}static void near(double a,double b,String s){check(Math.abs(a-b)<1e-7,s);}
 static SharedDelivery.Request r(String id,String source,String load,double w){return new SharedDelivery.Request(id,source,load,w);}
 static SharedDelivery.Plan plan(Network n,SharedDelivery.Request... r){return SharedDelivery.plan(n,List.of(r),Map.of());}
 public static void main(String[] args){var n=home();n.add(new Device("Light",Type.LIGHT,790,100,48,5,30,true));n.connect(new Cable("light","Core",2,"Light",1,"14 AWG",2.08,Material.COPPER,5,5,43.2));var a=r("a","Solar","Computer",80);var b=r("b","Solar","Light",30);var single=plan(n,a);var both=plan(n,a,b);check(both.decisions().stream().allMatch(SharedDelivery.Decision::granted),"shared source cable grants");near(both.delivered(),110,"total");check(both.readings().size()==4,"shared cable counted once");near(both.supplied()-both.delivered(),both.loss(),"conservation");var trunk=both.readings().get("solar");near(trunk.loss(),trunk.current()*trunk.current()*n.cables().get("solar").resistance(),"aggregate I squared R");check(trunk.loss()>single.readings().get("solar").loss()+plan(n,b).readings().get("solar").loss(),"cross term included");near(both.sources().get("Solar"),both.supplied(),"source total");near(single.supplied(),Electrical.route(n,"Solar","Computer",80).supplied(),"single regression");var separate=plan(n,a,r("b","Grid","Light",30));check(separate.decisions().stream().allMatch(SharedDelivery.Decision::granted),"two sources");near(separate.delivered(),110,"two sources total");near(separate.supplied(),ConcurrentDelivery.plan(n,List.of(new ConcurrentDelivery.Request("a","Solar","Computer",80),new ConcurrentDelivery.Request("b","Grid","Light",30)),Map.of()).supplied(),"exclusive baseline agreement");
 var old=n.cables().get("solar");n.updateCable(new Cable(old.id(),old.from(),old.out(),old.to(),old.in(),old.gauge(),old.area(),old.material(),old.length(),2,old.minReceive()));var rejected=plan(n,a,b);check(rejected.decisions().getFirst().granted()&&!rejected.decisions().getLast().granted(),"aggregate cable rejection");near(rejected.supplied(),single.supplied(),"atomic rollback");var auto=plan(n,a,r("b","","Light",30));check(auto.decisions().getLast().granted()&&auto.decisions().getLast().grant().source().equals("Grid"),"automatic fallback");n.updateCable(old);
 var core=n.device("Core");n.update(new Device(core.id(),core.type(),core.x(),core.y(),48,15,100,true));check(!plan(n,a,b).decisions().getLast().granted(),"aggregate device rejection");n.update(core);var out=n.device("Outlet");n.update(new Device(out.id(),out.type(),out.x(),out.y(),48,5,200,false));check(!plan(n,a).decisions().getFirst().granted(),"ERO off");n.update(out);check(!plan(n,a,r("dup","Grid","Computer",10)).decisions().getLast().granted(),"duplicate appliance");near(plan(n).supplied(),0,"empty stop");near(plan(n,b).delivered(),30,"appliance release replan");
 n.update(new Device(core.id(),Type.SWITCH,core.x(),core.y(),48,15,500,true));check(!plan(n,a).decisions().getFirst().granted(),"fail closed");check(SharedDelivery.plan(n,List.of(a,b),Map.of("Core",new ConcurrentDelivery.Pair(1,1))).decisions().getFirst().granted(),"switch allow");check(!SharedDelivery.plan(n,List.of(a,b),Map.of("Core",new ConcurrentDelivery.Pair(1,1))).decisions().getLast().granted(),"switch deny");
 System.out.println("SHARED_CHECKS_PASS="+count);System.out.printf(Locale.ROOT,"SHARED_EXAMPLE supplied=%.6f delivered=%.6f loss=%.6f trunk_current=%.6f%n",both.supplied(),both.delivered(),both.loss(),trunk.current());
 }
}
