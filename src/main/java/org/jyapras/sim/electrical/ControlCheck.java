/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.util.*;
import org.jyapras.sim.topology.*;
import org.jyapras.sim.model.*;
import static org.jyapras.sim.electrical.Electrical.*;
import org.jyapras.sim.infrastructure.Infrastructure.Kind;
public final class ControlCheck {
 static int count;static void check(boolean b,String s){if(!b)throw new AssertionError(s);count++;}
 static EnergyRequest req(String id,String load,double wh,int first,int last){return new EnergyRequest(id,load,Set.of("S"),wh,first,last,100);}
 public static void main(String[] args){
 var n=Electrical.home();n.add(new Device("Light",Type.LIGHT,790,100,48,5,30,true));n.connect(new Cable("light","Core",2,"Light",1,"14 AWG",2.08,Material.COPPER,5,5,43.2));
 check(PortLayout.order(n,n.device("Core"),true).equals(List.of(2,1,3,4)),"spatial port order");check(n.cables().get("branch").out()==1,"identity preserved");
 var a=new ConcurrentDelivery.Request("a","Solar","Computer",80);var b=new ConcurrentDelivery.Request("b","Grid","Light",30);var c=new ConcurrentDelivery.Request("c","Solar","Light",30);
 var batch=ConcurrentDelivery.plan(n,List.of(a,b),Map.of());check(batch.decisions().stream().allMatch(ConcurrentDelivery.Decision::granted),"concurrent routes");check(Math.abs(batch.delivered()-110)<1e-8,"total delivery");check(Math.abs(batch.supplied()-batch.delivered()-batch.readings().values().stream().mapToDouble(Reading::loss).sum())<1e-8,"energy conservation");check(!ConcurrentDelivery.plan(n,List.of(a,c),Map.of()).decisions().get(1).granted(),"shared cable rejected");
 var old=n.device("Core");n.update(new Device(old.id(),old.type(),old.x(),old.y(),48,15,100,true));check(!ConcurrentDelivery.plan(n,List.of(a,b),Map.of()).decisions().get(1).granted(),"aggregate device limit");n.update(old);
 n.update(new Device(old.id(),Type.SWITCH,old.x(),old.y(),48,15,500,true));check(!ConcurrentDelivery.plan(n,List.of(a),Map.of()).decisions().getFirst().granted(),"unconfigured switch closed");check(ConcurrentDelivery.plan(n,List.of(a),Map.of("Core",new ConcurrentDelivery.Pair(1,1))).decisions().getFirst().granted(),"authorized switch pair");check(!ConcurrentDelivery.plan(n,List.of(a),Map.of("Core",new ConcurrentDelivery.Pair(2,1))).decisions().getFirst().granted(),"wrong pair");
 var d=Design.empty().add(new org.jyapras.sim.infrastructure.Infrastructure.Device("S",Kind.SOURCE,0,0)).add(new org.jyapras.sim.infrastructure.Infrastructure.Device("R",Kind.ROUTER,1,0)).add(new org.jyapras.sim.infrastructure.Infrastructure.Device("A",Kind.LOAD,2,0)).add(new org.jyapras.sim.infrastructure.Infrastructure.Device("B",Kind.LOAD,2,1)).budget("S",new Design.Budget(100,200)).connect("in","S","R",1,100).connect("a","R","A",1,100).connect("b","R","B",1,100);
 var ledger=new ReservationLedger(d,1,Map.of());var r=req("r","A",60,0,0);check(ledger.reserve(r,10).isPresent(),"first grant");check(ledger.reserve(req("s","B",40,0,0),10).isPresent(),"shared link exact limit");check(ledger.reserve(req("t","B",1,0,0),10).isEmpty(),"capacity rejection");check(ledger.grants().size()==2,"atomic rejection");check(ledger.reserve(r,10).isPresent()&&ledger.grants().size()==2,"idempotent");check(ledger.release("r"),"release");check(ledger.reserve(req("t","B",60,0,0),10).isPresent(),"reuse");
 var sw=new ReservationLedger(d,1,Map.of("R",Set.of(new ReservationLedger.Pair("in","a"),new ReservationLedger.Pair("in","b"))));check(sw.reserve(r,10).isPresent(),"switch allowed");check(sw.reserve(req("u","B",20,0,0),10).isEmpty(),"switch conflict");check(sw.reserve(req("u","B",20,1,1),10).isPresent(),"different slot");check(new ReservationLedger(d,1,Map.of("R",Set.of())).reserve(r,10).isEmpty(),"closed switch");
 var limited=new ReservationLedger(d.budget("S",new Design.Budget(100,70)),1,Map.of());check(limited.reserve(r,10).isPresent(),"budget first");check(limited.reserve(req("v","B",11,1,1),10).isEmpty(),"horizon budget");check(limited.grants().size()==1,"no partial commit");
 System.out.println("CONTROL_CHECKS_PASS="+count);System.out.printf(Locale.ROOT,"CONCURRENT_EXAMPLE supplied=%.6f W delivered=%.6f W loss=%.6f W%n",batch.supplied(),batch.delivered(),batch.loss());
 }
}
