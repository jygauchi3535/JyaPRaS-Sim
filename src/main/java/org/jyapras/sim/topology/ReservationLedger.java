/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.topology;
import java.util.*;
import org.jyapras.sim.model.*;
import org.jyapras.sim.infrastructure.Infrastructure.*;
/** Atomic fixed-path slot reservations on an immutable design snapshot.
 * A configured switch admits only listed incoming/outgoing link pairs, one distinct pair per slot.
 * Unconfigured routers are unrestricted. Requests are processed in caller order. */
public final class ReservationLedger {
 public record Pair(String incoming,String outgoing){}
 public record Slot(int index,double deliveredW,Map<String,Double> inputW){public Slot{inputW=Map.copyOf(inputW);}}
 public record Grant(EnergyRequest request,String source,List<String> path,List<Slot> slots,double sourceWh){public Grant{path=List.copyOf(path);slots=List.copyOf(slots);}}
 private final Design d;private final double hours;private final Map<String,Set<Pair>> switches;
 private final Map<String,Grant> grants=new LinkedHashMap<>();
 public ReservationLedger(Design d,double hours,Map<String,Set<Pair>> switches){this.d=Objects.requireNonNull(d);org.jyapras.sim.infrastructure.Infrastructure.positive(hours);this.hours=hours;var m=new HashMap<String,Set<Pair>>();switches.forEach((id,pairs)->{if(d.graph().device(id).kind()!=Kind.ROUTER)throw new IllegalArgumentException("Switch must be transit node");for(var p:pairs){if(!d.to(d.graph().link(p.incoming())).equals(id)||!d.from(d.graph().link(p.outgoing())).equals(id))throw new IllegalArgumentException("Invalid switch pair");}m.put(id,Set.copyOf(pairs));});this.switches=Map.copyOf(m);}
 public synchronized Map<String,Grant> grants(){return Map.copyOf(grants);}
 public synchronized boolean release(String id){return grants.remove(id)!=null;}
 private Map<String,Pair> pairs(List<String> path){var r=new HashMap<String,Pair>();for(int j=1;j<path.size();j++){String node=d.to(d.graph().link(path.get(j-1)));if(switches.containsKey(node))r.put(node,new Pair(path.get(j-1),path.get(j)));}return r;}
 private boolean compatible(Map<String,Pair> p,int t){for(var e:p.entrySet())if(!switches.get(e.getKey()).contains(e.getValue()))return false;for(var g:grants.values())if(g.slots().stream().anyMatch(s->s.index()==t&&s.deliveredW()>0)){var used=pairs(g.path());for(var e:p.entrySet())if(used.containsKey(e.getKey())&&!used.get(e.getKey()).equals(e.getValue()))return false;}return true;}
 public synchronized Optional<Grant> reserve(EnergyRequest r,int k){var old=grants.get(r.id());if(old!=null){if(!old.request().equals(r))throw new IllegalArgumentException("Conflicting request ID");return Optional.of(old);}for(var c:PathAnalysis.analyze(d,r,hours,k)){var path=new EnergyPath(d.graph(),c.links());var b=d.sources().get(path.source());var p=pairs(c.links());double remaining=r.energyWh(),budget=b.energyWh()-grants.values().stream().filter(g->g.source().equals(path.source())).mapToDouble(Grant::sourceWh).sum(),total=0;var slots=new ArrayList<Slot>();for(long tl=r.firstSlot();tl<=r.lastSlot()&&remaining>0;tl++){int t=(int)tl;if(!compatible(p,t))continue;double q=Math.min(r.maxPowerW(),Math.min(remaining/hours,Math.max(0,budget-total)*path.efficiency()/hours));double sourceUsed=0;var used=new HashMap<String,Double>();for(var g:grants.values())for(var s:g.slots())if(s.index()==t){s.inputW().forEach((id,w)->used.merge(id,w,Double::sum));if(g.source().equals(path.source()))sourceUsed+=s.inputW().get(g.path().getFirst());}q=Math.min(q,Math.max(0,b.powerW()-sourceUsed)*path.efficiency());for(int j=0;j<path.links().size();j++){var l=path.links().get(j);q=Math.min(q,Math.max(0,l.capacityW()-used.getOrDefault(l.id(),0.0))*path.suffixEfficiency(j));}if(q<=0)continue;var flow=new LinkedHashMap<String,Double>();for(int j=0;j<path.links().size();j++)flow.put(path.links().get(j).id(),path.inputW(j,q));slots.add(new Slot(t,q,flow));total+=path.inputW(0,q)*hours;remaining=Math.max(0,remaining-q*hours);}
 if(remaining<=1e-9*Math.max(1,r.energyWh())&&!slots.isEmpty()){var g=new Grant(r,path.source(),c.links(),slots,total);grants.put(r.id(),g);return Optional.of(g);}}
 return Optional.empty();}
}
