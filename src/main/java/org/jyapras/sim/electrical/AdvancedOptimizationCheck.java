/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.nio.file.*;
import java.util.*;
import static org.jyapras.sim.electrical.Electrical.*;
public final class AdvancedOptimizationCheck {
 private static int count;
 private static void ok(boolean b){if(!b)throw new AssertionError("Advanced check "+count);count++;}
 public static void main(String[] args)throws Exception{
  Path root=Path.of(args[0]);var n=new Network();n.add(new Device("S",Type.SOLAR,0,0,48,10,200,true));n.add(new Device("R",Type.CORE_ROUTER,1,0,48,10,45,true));for(String id:List.of("A","B"))n.add(new Device(id,Type.LIGHT,2,0,48,5,100,true));n.connect(new Cable("s","S",1,"R",1,"14 AWG",2.08,Material.COPPER,5,10,43.2));n.connect(new Cable("a","R",1,"A",1,"14 AWG",2.08,Material.COPPER,5,10,43.2));n.connect(new Cable("b","R",2,"B",1,"14 AWG",2.08,Material.COPPER,5,10,43.2));var in=new ElectricalExperiments.Input(n,Map.of(),List.of(new SharedDelivery.Request("QA","","A",30),new SharedDelivery.Request("QB","","B",30)));var w=AdvancedOptimization.parseWeights("B,10",in);ok(w.equals(Map.of("QB",10.)));Path out=AdvancedOptimization.run(root,in,"priority","",w);ok(Files.readString(out.getParent().resolve("trial-1/path-decisions.csv")).contains("QB,B,30.0,true"));ok(Files.readString(out.getParent().resolve("trial-1/path-decisions.csv")).contains("QA,A,30.0,false"));
  var p=AdvancedOptimization.run(root,in,"dispatch","0.5,1,1\n0.5,0,1",w);var rows=Files.readAllLines(p);ok(rows.size()==3);ok(rows.get(1).contains(",15.0,"));ok(rows.get(2).split(",")[5].equals("0.0"));ok(n.device("S").enabled());
  var r=AdvancedOptimization.run(root,in,"renewable","0,60",Map.of());ok(Files.readAllLines(r).getLast().endsWith("INFEASIBLE_LINEAR_MODEL"));
  var b=AdvancedOptimization.run(root,in,"budget","100",Map.of());ok(Files.readAllLines(b).getLast().endsWith("PASS"));
  boolean rejected=false;try{AdvancedOptimization.parseSlots("1,2,1");}catch(IllegalArgumentException ex){rejected=true;}ok(rejected);System.out.println("ADVANCED_OPTIMIZATION_CHECKS_PASS="+count);System.out.println("Evidence: "+out.getParent()+"; "+p.getParent()+"; "+r.getParent()+"; "+b.getParent());
 }
}
