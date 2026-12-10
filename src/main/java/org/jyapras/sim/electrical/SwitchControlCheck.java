/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.util.*;
import java.nio.file.*;
import org.jyapras.sim.model.EnergyRequest;
import static org.jyapras.sim.electrical.Electrical.*;
public final class SwitchControlCheck {
 static int count;static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);count++;}
 static boolean rejects(Runnable r){try{r.run();return false;}catch(IllegalArgumentException ex){return true;}}
 public static void main(String[] args)throws Exception{var n=Electrical.home();var d=n.device("Core");n.update(new Device(d.id(),Type.SWITCH,d.x(),d.y(),d.volts(),d.amps(),d.watts(),true));var p=Map.of("Core",new ConcurrentDelivery.Pair(1,1));var q=Map.of("Core",new ConcurrentDelivery.Pair(2,1));
 check(SwitchControl.filtered(n,p).cables().containsKey("solar"),"allowed input");check(!SwitchControl.filtered(n,p).cables().containsKey("grid"),"blocked input");check(SwitchControl.filtered(n,p).cables().containsKey("branch"),"allowed output");check(!SwitchControl.filtered(n,Map.of()).cables().containsKey("branch"),"fail closed");check(n.cables().size()==4,"original unchanged");check(SwitchControl.project(n,p,1).graph().link("grid").capacityW()==0,"blocked graph edge");check(SwitchControl.project(n,p,1).graph().links().size()==4,"topology retained");check(SwitchControl.compare(n,p,"Solar","Computer",50,1).electricalFound(),"allowed electrical");check(SwitchControl.compare(n,p,"Solar","Computer",50,1).graphFound(),"allowed graph");check(!SwitchControl.compare(n,q,"Solar","Computer",50,1).electricalFound(),"blocked electrical");check(!SwitchControl.compare(n,q,"Solar","Computer",50,1).graphFound(),"blocked graph");check(!SwitchControl.compare(n,Map.of(),"Solar","Computer",50,1).graphFound(),"closed graph");check(rejects(()->SwitchControl.validate(n,Map.of("Outlet",new ConcurrentDelivery.Pair(1,1)))),"non-switch rejected");check(rejects(()->SwitchControl.validate(n,Map.of("Core",new ConcurrentDelivery.Pair(5,1)))),"invalid port rejected");check(SwitchControl.graphPairs(n,p).get("Core").size()==1,"mapped pair");
 var req=new EnergyRequest("r","Computer",Set.of("Solar"),50,0,1,50);check(SwitchControl.ledger(n,p,.5,2).reserve(req,100).isPresent(),"ledger allowed");check(SwitchControl.ledger(n,q,.5,2).reserve(req,100).isEmpty(),"ledger blocked");check(SwitchControl.ledger(n,Map.of(),.5,2).reserve(req,100).isEmpty(),"ledger fail closed");
 var f=Files.createTempFile("switch-check-",".jye");try{SwitchControl.save(f,n,p);var loaded=SwitchControl.open(f);check(loaded.pairs().equals(p),"switch persistence");check(loaded.network().cables().equals(n.cables()),"cable persistence");check(loaded.network().devices().equals(n.devices()),"device persistence");check(SwitchControl.compare(loaded.network(),loaded.pairs(),"Solar","Computer",50,1).graphFound(),"reload behavior");var rows=new ArrayList<>(Files.readAllLines(f));rows.add("S\tCore\t1\t1");Files.write(f,rows);boolean bad=false;try{SwitchControl.open(f);}catch(java.io.IOException ex){bad=true;}check(bad,"duplicate rejected");n.save(f);check(SwitchControl.open(f).pairs().isEmpty(),"legacy fail closed");}finally{Files.deleteIfExists(f);}System.out.println("SWITCH_CHECKS_PASS="+count);}
}
