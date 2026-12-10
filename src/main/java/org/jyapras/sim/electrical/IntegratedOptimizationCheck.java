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
/** Development smoke checks, not statistical manuscript experiments. */
public final class IntegratedOptimizationCheck {
 private static int count;
 private static void ok(boolean b){if(!b)throw new AssertionError("Check "+count);count++;}
 private static void near(double a,double b){ok(Math.abs(a-b)<1e-6);}
 @FunctionalInterface interface Run{void run()throws Exception;}
 private static void rejects(Run r)throws Exception{boolean rejected=false;try{r.run();}catch(IllegalArgumentException|IllegalStateException|java.io.IOException expected){rejected=true;}ok(rejected);}
 private static Cable cable(String id,String a,int out,String b,int in){return new Cable(id,a,out,b,in,"14 AWG",2.08,Material.COPPER,5,10,43.2);}
 private static Network fixture(int routers,int loads){var n=new Network();n.add(new Device("Solar",Type.SOLAR,0,0,48,25,1200,true));n.add(new Device("Grid",Type.GRID,0,1,48,25,1200,true));for(int i=0;i<routers;i++){String r="R"+i;n.add(new Device(r,Type.CORE_ROUTER,1,i,48,20,500,true));n.connect(cable("S"+i,"Solar",i+1,r,1));n.connect(cable("G"+i,"Grid",i+1,r,2));for(int j=0;j<loads;j++){String l="L"+i+"_"+j;n.add(new Device(l,Type.LIGHT,2,j,48,5,100,true));n.connect(cable("E"+i+"_"+j,r,j+1,l,1));}}return n;}
 private static List<SharedDelivery.Request> requests(Network n,double w){return n.devices().values().stream().filter(d->d.type()==Type.LIGHT).map(d->new SharedDelivery.Request("Q"+d.id(),"",d.id(),w)).toList();}
 private static void test(Path root)throws Exception{
  var small=fixture(1,2);var req=requests(small,30);var in=new ElectricalExperiments.Input(small,Map.of(),req);var tmp=Files.createTempDirectory("jyapras-integrated-");
  // Backward compatible formats and persisted enabled/disabled appliance profiles.
  var v1=tmp.resolve("v1.jye");small.save(v1);ok(SwitchControl.open(v1).profiles().isEmpty());ok(OptimizedReplay.same(small,SwitchControl.open(v1).network()));
  var v2=tmp.resolve("v2.jye");SwitchControl.save(v2,small,Map.of());ok(Files.readAllLines(v2).getFirst().endsWith("\t2"));ok(SwitchControl.open(v2).profiles().isEmpty());
  var v3=tmp.resolve("v3.jye");var profiles=Map.of("L0_0",new SwitchControl.Profile(30,true),"L0_1",new SwitchControl.Profile(42,false));SwitchControl.save(v3,small,Map.of(),profiles);ok(Files.readAllLines(v3).getFirst().endsWith("\t3"));var p=SwitchControl.open(v3);ok(p.profiles().equals(profiles));ok(OptimizedReplay.same(small,p.network()));
  rejects(()->SwitchControl.save(tmp.resolve("bad.jye"),small,Map.of(),Map.of("Solar",new SwitchControl.Profile(10,true))));rejects(()->new SwitchControl.Profile(Double.NaN,true));
  var bad=tmp.resolve("bad-profile.jye");var rows=new ArrayList<>(Files.readAllLines(v3));rows.add("P\tL0_0\t10\ttrue");Files.write(bad,rows);rejects(()->SwitchControl.open(bad));
  // Sparse path solver: independent small-case exhaustive candidate count/renewable optimum.
  var cap=PathMilp.capacities(small,req);var a=PathMilp.paths(small,req.getFirst(),cap,new StringBuilder());var b=PathMilp.paths(small,req.getLast(),cap,new StringBuilder());ok(a.size()==2&&b.size()==2);
  int max=0;double renewable=0;var aa=new ArrayList<PathMilp.Candidate>(a);aa.add(null);var bb=new ArrayList<PathMilp.Candidate>(b);bb.add(null);for(var x:aa)for(var y:bb){var set=new ArrayList<PathMilp.Candidate>();if(x!=null)set.add(x);if(y!=null)set.add(y);var use=new HashMap<String,Double>();for(var c:set)c.resources().forEach((k,v)->use.merge(k,v,Double::sum));if(use.entrySet().stream().anyMatch(e->e.getValue()>cap.get(e.getKey())+1e-9))continue;double sol=set.stream().mapToDouble(PathMilp.Candidate::solar).sum();if(set.size()>max){max=set.size();renewable=sol;}else if(set.size()==max)renewable=Math.max(renewable,sol);}
  Path path=LiveOptimization.run(root,in,"path","renewable",100).getParent();var applied=OptimizedReplay.load(in,path,"path");near(applied.plan().delivered(),60);near(applied.plan().decisions().stream().filter(SharedDelivery.Decision::granted).count(),max);near(applied.plan().decisions().stream().filter(d->d.granted()&&d.grant().source().equals("Solar")).mapToDouble(d->d.request().watts()).sum(),renewable);ok(Files.readString(path.resolve("path-replay.txt")).startsWith("PASS:"));ok(!applied.resized());ok(OptimizedReplay.same(small,applied.network()));
  // Refuse stale requests, changed electrical data, and malformed trace.
  rejects(()->OptimizedReplay.load(new ElectricalExperiments.Input(small,Map.of(),requests(small,31)),path,"path"));var altered=ElectricalExperiments.copy(small);var s=altered.device("Solar");altered.update(new Device(s.id(),s.type(),s.x(),s.y(),s.volts(),s.amps(),1000,true));rejects(()->OptimizedReplay.load(new ElectricalExperiments.Input(altered,Map.of(),req),path,"path"));
  var trace=path.resolve("path-decisions.csv");var saved=Files.readString(trace);try{Files.writeString(trace,saved.replace("L0_0","L0_1"));rejects(()->OptimizedReplay.load(in,path,"path"));}finally{Files.writeString(trace,saved);}
  // Exceeds old 12-request cap without enumerating whole assignments.
  var big=fixture(4,4);var bigIn=new ElectricalExperiments.Input(big,Map.of(),requests(big,20));Path large=LiveOptimization.run(root,bigIn,"path","energy",100).getParent();var l=OptimizedReplay.load(bigIn,large,"path");near(l.plan().delivered(),320);near(l.plan().decisions().stream().filter(SharedDelivery.Decision::granted).count(),16);ok(Files.readAllLines(large.resolve("path-candidates.csv")).size()==33);ok(Files.readString(large.resolve("path-replay.txt")).startsWith("PASS:"));
  // Aggregate router constraints: not all requests can be admitted.
  var tight=ElectricalExperiments.copy(small);var r=tight.device("R0");tight.update(new Device(r.id(),r.type(),r.x(),r.y(),r.volts(),r.amps(),45,true));var ti=new ElectricalExperiments.Input(tight,Map.of(),req);var tp=LiveOptimization.run(root,ti,"path","admission",100).getParent();near(OptimizedReplay.load(ti,tp,"path").plan().delivered(),30);
  // No candidates is a successful zero-delivery plan, not solver error.
  var off=ElectricalExperiments.copy(small);for(String id:List.of("Solar","Grid")){var d=off.device(id);off.update(new Device(d.id(),d.type(),d.x(),d.y(),d.volts(),d.amps(),d.watts(),false));}var oi=new ElectricalExperiments.Input(off,Map.of(),req);var op=LiveOptimization.run(root,oi,"path","loss",100).getParent();near(OptimizedReplay.load(oi,op,"path").plan().delivered(),0);
  // DAG restriction is explicit; fixed switch incompatibility is excluded before path generation.
  var cyc=fixture(2,1);cyc.connect(cable("loop1","R0",2,"R1",3));cyc.connect(cable("loop2","R1",2,"R0",3));rejects(()->PathMilp.requireDag(cyc));
  var sw=new Network();sw.add(new Device("S",Type.SOLAR,0,0,48,10,200,true));sw.add(new Device("X",Type.SWITCH,1,0,48,10,200,true));sw.add(new Device("L",Type.LIGHT,2,0,48,10,100,true));sw.connect(cable("a","S",1,"X",1));sw.connect(cable("b","X",1,"L",1));var rq=List.of(new SharedDelivery.Request("Q","","L",30));var blocked=new ElectricalExperiments.Input(sw,Map.of(),rq);var bp=LiveOptimization.run(root,blocked,"path","energy",100).getParent();near(OptimizedReplay.load(blocked,bp,"path").plan().delivered(),0);var allowed=new ElectricalExperiments.Input(sw,Map.of("X",new ConcurrentDelivery.Pair(1,1)),rq);var ap=LiveOptimization.run(root,allowed,"path","energy",100).getParent();near(OptimizedReplay.load(allowed,ap,"path").plan().delivered(),30);
  // GP/hybrid apply path: replay and snapshot must match, original not modified.
  var hp=LiveOptimization.run(root,in,"hybrid","loss",100).getParent();var h=OptimizedReplay.load(in,hp,"hybrid");ok(h.resized());near(h.plan().delivered(),60);ok(small.cables().values().stream().allMatch(c->c.area()==2.08));ok(Files.readString(hp.resolve("replay-status.txt")).startsWith("PASS:"));
  System.out.println("INTEGRATED_OPTIMIZATION_CHECKS_PASS="+count);System.out.println("16-request path MILP: "+large);System.out.println("Small fixture path MILP: "+path);
 }
 public static void main(String[] args)throws Exception{test(Path.of(args[0]));}
}
