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

/** Explicitly load a verified result, validate the snapshot and replay fixed routes.
 * No solver invocation, no automatic source reassignment, no physical execution. */
public final class OptimizedReplay {
 private OptimizedReplay(){}
 public record Result(Network network,SharedDelivery.Plan plan,boolean resized){}
 public static boolean same(Network a,Network b){return a.devices().equals(b.devices())&&a.cables().equals(b.cables());}
 public static Result load(ElectricalExperiments.Input current,Path dir,String mode)throws Exception{
  if(!Set.of("milp","path","gp","hybrid","path-hybrid").contains(mode)||!Files.isRegularFile(dir.resolve("SUCCESS.txt")))throw new IllegalArgumentException("No completed optimization result");
  var original=SwitchControl.open(dir.resolve("baseline.jye"));if(!same(current.network(),original.network())||!current.pairs().equals(original.pairs()))throw new IllegalArgumentException("Infrastructure changed since optimization; rerun it");
  var requests=current.requests();var reqLines=Files.readAllLines(dir.resolve("requests.csv"));var expected=new ArrayList<String>(List.of("id,source,load,watts"));for(var r:requests)expected.add(String.join(",",r.id(),r.source(),r.load(),""+r.watts()));if(!reqLines.equals(expected))throw new IllegalArgumentException("Active demands changed since optimization; rerun it");
  boolean resized=Set.of("gp","hybrid","path-hybrid").contains(mode);String prefix=mode.equals("path")?"path":resized?"gp-replay":"milp";Network n=original.network();
  if(resized){if(!Files.readString(dir.resolve("replay-status.txt")).startsWith("PASS:"))throw new IllegalArgumentException("GP replay not feasible");var gp=SwitchControl.open(dir.resolve("gp-preview.jye"));if(!gp.pairs().equals(current.pairs())||!gp.network().devices().equals(n.devices())||!gp.network().cables().keySet().equals(n.cables().keySet()))throw new IllegalArgumentException("Unexpected topology changes in GP preview");for(var c:n.cables().values()){var d=gp.network().cables().get(c.id());if(!c.equals(new Cable(d.id(),d.from(),d.out(),d.to(),d.in(),c.gauge(),c.area(),d.material(),d.length(),d.amps(),d.minReceive())))throw new IllegalArgumentException("Unexpected non-area cable modification");}n=gp.network();}
  var byId=new HashMap<String,SharedDelivery.Request>();for(var r:requests)byId.put(r.id(),r);var seen=new HashSet<String>();var grants=new ArrayList<SharedDelivery.Grant>();var rows=Files.readAllLines(dir.resolve(prefix+"-decisions.csv"));if(rows.isEmpty()||!rows.getFirst().equals("request,load,watts,granted,source,path"))throw new IllegalArgumentException("Invalid decision trace");for(String l:rows.subList(1,rows.size())){var a=l.split(",",-1);if(a.length!=6)throw new IllegalArgumentException("Invalid decision row");var r=byId.get(a[0]);if(r==null||!seen.add(a[0])||!r.load().equals(a[1])||r.watts()!=Double.parseDouble(a[2])||!Set.of("true","false").contains(a[3]))throw new IllegalArgumentException("Request trace mismatch");if(a[3].equals("true"))grants.add(new SharedDelivery.Grant(r,a[4],List.of(a[5].split(";",-1))));else if(!a[4].isEmpty()||!a[5].isEmpty())throw new IllegalArgumentException("Unexpected rejected route");}if(seen.size()!=requests.size())throw new IllegalArgumentException("Missing requests in trace");
  var plan=SharedDelivery.replay(n,requests,grants,current.pairs());
  if(resized){var active=plan.readings().keySet();double oldVolume=0,newVolume=0;for(var c:original.network().cables().values()){var modified=n.cables().get(c.id());if(!active.contains(c.id())){if(!c.equals(modified))throw new IllegalArgumentException("Inactive cable changed in GP preview");continue;}if(modified.area()<.1-1e-8||modified.area()>50+1e-8)throw new IllegalArgumentException("Conductor area outside GP bounds");oldVolume+=c.length()*c.area();newVolume+=modified.length()*modified.area();}double budget=Files.readAllLines(dir.resolve("method.txt")).stream().filter(v->v.startsWith("budgetPercent=")).mapToDouble(v->Double.parseDouble(v.substring("budgetPercent=".length()))).findFirst().orElseThrow();if(!Double.isFinite(budget)||budget<=0||budget>1000||newVolume>oldVolume*budget/100+1e-6*Math.max(1,oldVolume*budget/100))throw new IllegalArgumentException("GP material budget mismatch");}
  var summary=Files.readAllLines(dir.resolve("summary.csv")).getLast().split(",",-1);String method=mode.equals("path")?"Path MILP":resized?"GP replay":"MILP";if(summary.length!=6||!summary[0].equals(method)||Integer.parseInt(summary[1])!=grants.size())throw new IllegalArgumentException("Summary mismatch");ElectricalExperiments.check(plan.delivered(),Double.parseDouble(summary[2]));ElectricalExperiments.check(plan.supplied(),Double.parseDouble(summary[3]));ElectricalExperiments.check(plan.loss(),Double.parseDouble(summary[4]));
  return new Result(n,plan,resized);
 }
}
