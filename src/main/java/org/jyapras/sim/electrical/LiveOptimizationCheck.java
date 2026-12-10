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
import static org.jyapras.sim.electrical.Electrical.*;
public final class LiveOptimizationCheck {
 private static int count;
 private static void ok(boolean b){if(!b)throw new AssertionError("Check "+count);count++;}
 private static void near(double a,double b){ok(Math.abs(a-b)<1e-6);}
 private static double[] row(Path p,String method)throws Exception{for(var line:Files.readAllLines(p)){var a=line.split(",");if(a[0].equals(method))return Arrays.stream(a).skip(1).mapToDouble(Double::parseDouble).toArray();}throw new AssertionError("Missing method "+method);}
 private static Network fixture(){var n=new Network();for(var d:List.of(new Device("Solar_PV",Type.SOLAR,0,0,48,200./48,200,true),new Device("Grid_DC",Type.GRID,0,1,48,500./48,500,true),new Device("Router",Type.CORE_ROUTER,1,0,48,500./48,500,true),new Device("Computer",Type.COMPUTER,2,0,48,100./48,100,true),new Device("Lighting",Type.LIGHT,2,1,48,100./48,100,true)))n.add(d);String[][] ends={{"Solar_PV","Router"},{"Grid_DC","Router"},{"Router","Computer"},{"Router","Lighting"}};for(int i=0;i<4;i++)n.connect(new Cable("C"+i,ends[i][0],i==3?2:1,ends[i][1],i==1?2:1,"14 AWG",2.08,Material.COPPER,5,200./48,43.2));return n;}
 public static void main(String[] args)throws Exception{var root=Path.of(args[0]);var n=fixture();var req=List.of(new SharedDelivery.Request("Q1","","Computer",80),new SharedDelivery.Request("Q2","","Lighting",30));var in=new ElectricalExperiments.Input(n,Map.of(),req);
  for(String objective:List.of("admission","energy","renewable","loss")){Path p=LiveOptimization.run(root,in,"milp",objective,100);var m=row(p,"MILP");near(m[0],2);near(m[1],110);near(m[4],objective.equals("renewable")?110:80);near(m[3],objective.equals("renewable")?.7049015611349605:.5294502406934145);ok(Files.readString(p.getParent().resolve("milp.json")).contains("\"enumeration_oracle\": \"PASS\""));System.out.println(p);}
  for(String objective:List.of("renewable","loss")){Path p=LiveOptimization.run(root,in,"hybrid",objective,100);var m=row(p,"MILP");var g=row(p,"GP replay");near(g[1],110);near(g[4],m[4]);ok(g[3]<m[3]);ok(Files.readString(p.getParent().resolve("replay-status.txt")).startsWith("PASS:"));ok(Files.readString(p.getParent().resolve("gp.json")).contains("\"oracle\": \"PASS\""));System.out.println(p);}
  Path gp=LiveOptimization.run(root,in,"gp","loss",100);near(row(gp,"GP replay")[3],.5850229074017987);ok(n.cables().values().stream().allMatch(c->c.area()==2.08));ok(in.network().cables().values().stream().allMatch(c->c.area()==2.08));System.out.println(gp);
  boolean rejected=false;try{SharedDelivery.replay(n,req,List.of(new SharedDelivery.Grant(req.getFirst(),"Solar_PV",List.of("C0","C3"))),Map.of());}catch(IllegalArgumentException e){rejected=true;}ok(rejected);
  rejected=false;try{LiveOptimization.run(root,in,"gp","loss",.01);}catch(IllegalStateException e){rejected=e.getMessage().contains("Infeasible budget");}ok(rejected);
  // Narrow solar capacity triggers source fallback; all routes must still satisfy replay checks.
  var constrained=ElectricalExperiments.copy(n);var solar=constrained.device("Solar_PV");constrained.update(new Device(solar.id(),solar.type(),solar.x(),solar.y(),solar.volts(),solar.amps(),50,true));Path cap=LiveOptimization.run(root,new ElectricalExperiments.Input(constrained,Map.of(),req),"milp","renewable",100);near(row(cap,"MILP")[4],30);near(row(cap,"MILP")[1],110);System.out.println(cap);
  // Fixed switching pair must reject a route through the unconfigured switch.
  var sw=new Network();sw.add(new Device("S",Type.SOLAR,0,0,48,10,200,true));sw.add(new Device("X",Type.SWITCH,1,0,48,10,200,true));sw.add(new Device("L",Type.LIGHT,2,0,48,10,100,true));sw.connect(new Cable("a","S",1,"X",1,"14 AWG",2.08,Material.COPPER,5,5,43.2));sw.connect(new Cable("b","X",1,"L",1,"14 AWG",2.08,Material.COPPER,5,5,43.2));var r=new SharedDelivery.Request("Q","","L",30);var grant=new SharedDelivery.Grant(r,"S",List.of("a","b"));rejected=false;try{SharedDelivery.replay(sw,List.of(r),List.of(grant),Map.of());}catch(IllegalArgumentException e){rejected=true;}ok(rejected);near(SharedDelivery.replay(sw,List.of(r),List.of(grant),Map.of("X",new ConcurrentDelivery.Pair(1,1))).delivered(),30);
  Path svg=gp.getParent().resolve("loss.svg");SvgBarChart.save(svg,"Loss (W)",List.of("Greedy","GP & replay"),List.of(.7049,.5850));var factory=javax.xml.parsers.DocumentBuilderFactory.newInstance();factory.setNamespaceAware(true);ok(factory.newDocumentBuilder().parse(svg.toFile()).getDocumentElement().getLocalName().equals("svg"));
  System.out.println("LIVE_OPTIMIZATION_CHECKS_PASS="+count);
 }
}
