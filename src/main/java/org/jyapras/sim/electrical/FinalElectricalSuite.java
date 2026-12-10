/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.util.*;import java.nio.file.*;
import static org.jyapras.sim.electrical.Electrical.*;
/** Batch sensitivity and controlled allocation comparisons on an explicitly supplied JYE v3. */
public final class FinalElectricalSuite {
 public static void main(String[] args)throws Exception{
  Path root=Path.of(args[0]), out=Path.of(args[2]);Files.createDirectories(out);var p=SwitchControl.open(Path.of(args[1]));var n=p.network();var requests=new ArrayList<SharedDelivery.Request>();for(var e:new TreeMap<>(p.profiles()).entrySet())if(e.getValue().enabled())requests.add(new SharedDelivery.Request("Q"+requests.size(),"",e.getKey(),e.getValue().watts()));var in=new ElectricalExperiments.Input(n,p.pairs(),requests);
  String cable=args[3], solar=args[4], router=args[5], grid=args[6];if(!n.cables().containsKey(cable)||!n.cables().get(cable).from().equals(solar)||!n.cables().get(cable).to().equals(router)||n.device(solar).type()!=Type.SOLAR||n.device(grid).type()!=Type.GRID||!transit(n.device(router).type()))throw new IllegalArgumentException("Invalid target IDs");
  var index=new ArrayList<String>(List.of("experiment,summary,verification"));for(String param:List.of("Cable gauge","Cable length","Source capacity","Router capacity","Cable current limit","Receiving voltage floor")){String target=param.equals("Source capacity")?solar:param.equals("Router capacity")?router:cable;var vals=switch(param){case "Cable gauge"->List.of("10","14","18","22");case "Cable length"->List.of("5","10","20","50","100");case "Cable current limit"->List.of("1","2","4");case "Receiving voltage floor"->List.of("43.2","47.9");default->List.of("50","100","200");};var trials=ElectricalExperiments.sweep(in,param,target,vals);for(var t:trials){var ti=new ElectricalExperiments.Input(t.network(),in.pairs(),t.requests());IndependentVerifier.verify(ti,SharedDelivery.plan(t.network(),t.requests(),in.pairs()));}Path summary=ElectricalExperiments.run(root,in,trials,param,target);index.add(param+","+root.relativize(summary).toString().replace('\\','/')+",shared independent replay PASS");}
  var fixed=requests.stream().map(r->new SharedDelivery.Request(r.id(),solar,r.load(),r.watts())).toList();var split=new ArrayList<>(fixed);if(split.size()<2)throw new IllegalArgumentException("Need at least two active requests for allocation comparison");var last=split.getLast();split.set(split.size()-1,new SharedDelivery.Request(last.id(),grid,last.load(),last.watts()));for(boolean exclusive:List.of(true,false)){var trials=exclusive?ElectricalExperiments.ablation(in,fixed):ElectricalExperiments.sourceComparison(in,split);for(var t:trials)if(!t.exclusive())IndependentVerifier.verify(new ElectricalExperiments.Input(t.network(),in.pairs(),t.requests()),SharedDelivery.plan(t.network(),t.requests(),in.pairs()));Path summary=ElectricalExperiments.run(root,in,trials,exclusive?"Shared vs exclusive":"Source policy",cable);index.add((exclusive?"Shared vs exclusive":"Source policy")+","+root.relativize(summary).toString().replace('\\','/')+",independent granted-trace verification PASS");}
  Files.write(out.resolve("index.csv"),index);SwitchControl.save(out.resolve("baseline.jye"),n,p.pairs(),p.profiles());System.out.println("FINAL_ELECTRICAL_CATEGORIES="+(index.size()-1));
 }
}
