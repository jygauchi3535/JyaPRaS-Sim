/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.topology;
import java.util.*;
import org.jyapras.sim.model.EnergyRequest;
import static org.jyapras.sim.infrastructure.Infrastructure.*;
/** Independent exhaustive single-request feasibility oracle, conditional on fixed existing grants.
 * Does not call PathAnalysis, EnergyPath, FixedPathBound or ReservationLedger.reserve. */
public final class AdmissionOracle {
 public record Answer(boolean feasible,double maximumWh,int paths){}
 private record SlotKey(String id,int slot){}
 private final Design d;private final double h;private final Map<String,Set<ReservationLedger.Pair>> sw;
 private final Map<SlotKey,Double> edges=new HashMap<>(),sources=new HashMap<>();
 private final Map<String,Double> energy=new HashMap<>();
 private final Map<SlotKey,ReservationLedger.Pair> occupied=new HashMap<>();
 private final Map<String,List<Link>> outgoing=new HashMap<>();
 private int visits,paths;private double best;
 private AdmissionOracle(Design d,double h,Map<String,Set<ReservationLedger.Pair>> sw,Collection<ReservationLedger.Grant> grants){
  this.d=d;this.h=h;this.sw=sw;positive(h);
  for(var e:d.graph().links().values())outgoing.computeIfAbsent(d.from(e),x->new ArrayList<>()).add(e);
  for(var g:grants){energy.merge(g.source(),g.sourceWh(),Double::sum);for(var s:g.slots()){
   for(var e:s.inputW().entrySet())edges.merge(new SlotKey(e.getKey(),s.index()),e.getValue(),Double::sum);
   sources.merge(new SlotKey(g.source(),s.index()),s.inputW().get(g.path().getFirst()),Double::sum);
   for(int j=1;j<g.path().size();j++){String node=d.to(d.graph().link(g.path().get(j-1)));if(sw.containsKey(node)){var key=new SlotKey(node,s.index());var pair=new ReservationLedger.Pair(g.path().get(j-1),g.path().get(j));var old=occupied.putIfAbsent(key,pair);if(old!=null&&!old.equals(pair))throw new IllegalArgumentException("Incompatible existing grants");}}
  }}
 }
 public static Answer evaluate(Design d,double hours,Map<String,Set<ReservationLedger.Pair>> switches,Collection<ReservationLedger.Grant> existing,EnergyRequest request){
  if(d.graph().devices().size()>200||(long)request.lastSlot()-request.firstSlot()+1>10000)throw new IllegalArgumentException("Oracle bounds exceeded");
  if(d.graph().device(request.destination()).kind()!=Kind.LOAD)throw new IllegalArgumentException("Destination not load");
  var o=new AdmissionOracle(d,hours,switches,existing);for(String s:new TreeSet<>(request.eligibleSources())){if(!d.sources().containsKey(s))throw new IllegalArgumentException("Unknown source");o.walk(s,s,request,new HashSet<>(Set.of(s)),new ArrayList<>());}
  return new Answer(o.best>0&&o.best+1e-9*Math.max(1,request.energyWh())>=request.energyWh(),o.best,o.paths);
 }
 private void walk(String source,String at,EnergyRequest r,Set<String> seen,List<Link> path){
  if(++visits>100000)throw new IllegalStateException("Oracle search limit exceeded");
  if(at.equals(r.destination())){paths++;measure(source,r,path);return;}
  for(var e:outgoing.getOrDefault(at,List.of()))if(seen.add(d.to(e))){path.add(e);walk(source,d.to(e),r,seen,path);path.removeLast();seen.remove(d.to(e));}
 }
 private void measure(String source,EnergyRequest r,List<Link> path){
  double[] suffix=new double[path.size()];double eta=1;for(int i=path.size()-1;i>=0;i--){eta*=path.get(i).efficiency();suffix[i]=eta;}
  var budget=d.sources().get(source);double sum=0;
  for(long t=r.firstSlot();t<=r.lastSlot();t++){
   int slot=(int)t;double q=Math.min(r.maxPowerW(),Math.max(0,budget.powerW()-sources.getOrDefault(new SlotKey(source,slot),0.0))*eta);
   for(int j=0;j<path.size();j++){var e=path.get(j);q=Math.min(q,Math.max(0,e.capacityW()-edges.getOrDefault(new SlotKey(e.id(),slot),0.0))*suffix[j]);if(j>0&&sw.containsKey(d.from(e))){var p=new ReservationLedger.Pair(path.get(j-1).id(),e.id());var used=occupied.get(new SlotKey(d.from(e),slot));if(!sw.get(d.from(e)).contains(p)||used!=null&&!used.equals(p))q=0;}}
   sum+=q*h;
  }
  best=Math.max(best,Math.min(sum,Math.max(0,budget.energyWh()-energy.getOrDefault(source,0.0))*eta));
 }
}
