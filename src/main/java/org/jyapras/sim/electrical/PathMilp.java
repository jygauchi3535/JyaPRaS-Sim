/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static org.jyapras.sim.electrical.Electrical.*;

/** Candidate-path MILP for acyclic, regulated DC infrastructure. Conservative
 * linear envelopes bound aggregate cable and device loads. Exact replay is mandatory.
 * The loss objective is an upper-bound surrogate, not nonlinear loss optimality. */
public final class PathMilp {
 private PathMilp(){}
 public static final int MAX_REQUESTS=200, MAX_PATHS_PER_REQUEST=16, MAX_SEARCH=20000;
 record Candidate(SharedDelivery.Grant grant,Map<String,Double> resources,double lossBound,double solar){}
 record State(String source,String here,List<String> path){}
 private static void add(Map<String,Double> m,String key,double value){m.merge(key,value,Double::sum);}
 static void requireDag(Network n){
  var degree=new HashMap<String,Integer>();var adjacency=new HashMap<String,List<String>>();
  for(var d:n.devices().values())if(d.enabled())degree.put(d.id(),0);
  for(var c:n.cables().values())if(degree.containsKey(c.from())&&degree.containsKey(c.to())){degree.merge(c.to(),1,Integer::sum);adjacency.computeIfAbsent(c.from(),k->new ArrayList<>()).add(c.to());}
  var queue=new ArrayDeque<String>();degree.forEach((k,v)->{if(v==0)queue.add(k);});int visited=0;
  while(!queue.isEmpty()){var v=queue.remove();visited++;for(var next:adjacency.getOrDefault(v,List.of()))if(degree.merge(next,-1,Integer::sum)==0)queue.add(next);}
  if(visited!=degree.size())throw new IllegalArgumentException("Path MILP currently requires an acyclic enabled switch-filtered topology; use bounded configuration MILP for small cyclic networks");
 }
 static double cap(Network n,Cable c){double v=n.device(c.from()).volts();return Math.max(0,Math.min(c.amps(),Math.min(v/(2*c.resistance()),(v-c.minReceive())/c.resistance())));}
 static Map<String,Double> capacities(Network n,List<SharedDelivery.Request> req){var m=new TreeMap<String,Double>();for(var d:n.devices().values()){for(String side:List.of("in","out")){m.put(side+"W:"+d.id(),d.watts());m.put(side+"A:"+d.id(),d.amps());}m.put("load:"+d.id(),1.0);}for(var c:n.cables().values())m.put("cable:"+c.id(),cap(n,c));for(var r:req)if(m.put("request:"+r.id(),1.0)!=null)throw new IllegalArgumentException("Duplicate request ID");return m;}
 static Candidate candidate(Network n,SharedDelivery.Grant g,Map<String,Double> limits){
  var m=new TreeMap<String,Double>();double need=g.request().watts();add(m,"request:"+g.request().id(),1);add(m,"load:"+g.request().load(),1);
  for(int j=g.path().size()-1;j>=0;j--){var c=n.cables().get(g.path().get(j));double v=n.device(c.from()).volts(),limit=cap(n,c);if(limit<=0)return null;double eta=1-limit*c.resistance()/v;double input=need/eta,amps=input/v;
   add(m,"cable:"+c.id(),amps);add(m,"outW:"+c.from(),input);add(m,"inW:"+c.to(),input);add(m,"outA:"+c.from(),amps);add(m,"inA:"+c.to(),amps);need=input;
  }
  for(var e:m.entrySet())if(!Double.isFinite(e.getValue())||e.getValue()>limits.get(e.getKey())+1e-10)return null;
  return new Candidate(g,Map.copyOf(m),need-g.request().watts(),n.device(g.source()).type()==Type.SOLAR?g.request().watts():0);
 }
 static List<Candidate> paths(Network n,SharedDelivery.Request r,Map<String,Double> limits,StringBuilder audit){
  var out=new ArrayList<Candidate>();var dst=n.devices().get(r.load());if(dst==null||!dst.enabled()||source(dst.type())||transit(dst.type())){audit.append(r.id()+",0,0,false\n");return out;}
  var adjacency=new TreeMap<String,List<Cable>>();for(var c:n.cables().values())if(n.device(c.from()).enabled()&&n.device(c.to()).enabled()&&cap(n,c)>0)adjacency.computeIfAbsent(c.from(),k->new ArrayList<>()).add(c);adjacency.values().forEach(v->v.sort(Comparator.comparing(Cable::id)));
  var queue=new ArrayDeque<State>();n.devices().values().stream().filter(d->source(d.type())&&d.enabled()&&(r.source().isEmpty()||r.source().equals(d.id()))).sorted(Comparator.comparing(Device::id)).forEach(d->queue.add(new State(d.id(),d.id(),List.of())));
  int explored=0,generated=queue.size();boolean limited=false;
  while(!queue.isEmpty()&&out.size()<MAX_PATHS_PER_REQUEST&&explored<MAX_SEARCH){var s=queue.remove();explored++;if(s.here().equals(r.load())&&!s.path().isEmpty()){var c=candidate(n,new SharedDelivery.Grant(r,s.source(),s.path()),limits);if(c!=null)out.add(c);continue;}if(s.path().size()>=64){limited=true;continue;}for(var c:adjacency.getOrDefault(s.here(),List.of())){if(generated>=MAX_SEARCH){limited=true;break;}var p=new ArrayList<>(s.path());p.add(c.id());queue.add(new State(s.source(),c.to(),List.copyOf(p)));generated++;}}
  audit.append(r.id()+","+out.size()+","+explored+","+(limited||!queue.isEmpty())+"\n");return out;
 }
 public static SharedDelivery.Plan solve(Path root,Path dir,ElectricalExperiments.Input in,String objective)throws Exception{
  return solve(root,dir,in,objective,Map.of(),0);
 }
 public static SharedDelivery.Plan solve(Path root,Path dir,ElectricalExperiments.Input in,String objective,Map<String,Double> weights,double solarFloor)throws Exception{
  if(!Double.isFinite(solarFloor)||solarFloor<0||!Set.of("admission","energy","renewable","loss","priority").contains(objective))throw new IllegalArgumentException("Invalid objective or solar floor");
  var ids=new HashSet<String>();for(var r:in.requests())ids.add(r.id());for(var e:weights.entrySet())if(!ids.contains(e.getKey())||!Double.isFinite(e.getValue())||e.getValue()<=0||e.getValue()>1000)throw new IllegalArgumentException("Invalid priority weight: "+e.getKey());
  Files.createDirectories(dir);var priorities=new ArrayList<String>(List.of("request,weight"));for(var r:in.requests())priorities.add(r.id()+","+weights.getOrDefault(r.id(),1.0));Files.write(dir.resolve("priorities.csv"),priorities);
  if(in.requests().size()>MAX_REQUESTS)throw new IllegalArgumentException("At most 200 requests in path MILP");
  var n=in.network();var allowed=SwitchControl.filtered(n,in.pairs());requireDag(allowed);var limits=capacities(allowed,in.requests());var candidates=new ArrayList<Candidate>();var audit=new StringBuilder("request,candidates,states,truncated\n");for(var r:in.requests())candidates.addAll(paths(allowed,r,limits,audit));Files.writeString(dir.resolve("path-search.csv"),audit);
  var rr=new ArrayList<String>(List.of("resource,capacity"));limits.forEach((k,v)->rr.add(k+","+v));Files.write(dir.resolve("path-resources.csv"),rr);
  var cr=new ArrayList<String>(List.of("id,request,source,path,delivered_W,loss_bound_W,solar_W"));var ar=new ArrayList<String>(List.of("id,resource,coefficient"));for(int i=0;i<candidates.size();i++){var c=candidates.get(i);var g=c.grant();cr.add(String.join(",",""+i,g.request().id(),g.source(),String.join(";",g.path()),""+g.request().watts(),""+c.lossBound(),""+c.solar()));for(var e:new TreeMap<>(c.resources()).entrySet())ar.add(i+","+e.getKey()+","+e.getValue());}Files.write(dir.resolve("path-candidates.csv"),cr);Files.write(dir.resolve("path-coefficients.csv"),ar);
  var process=new ProcessBuilder("python",root.resolve("scripts/PathMILP.py").toString(),dir.toString(),objective,Double.toString(solarFloor)).redirectErrorStream(true).redirectOutput(dir.resolve("path-solver.log").toFile()).start();if(!process.waitFor(330,TimeUnit.SECONDS)){process.destroyForcibly();throw new IllegalStateException("Path MILP timeout");}if(process.exitValue()!=0)throw new IllegalStateException("Path MILP failed: "+Files.readString(dir.resolve("path-solver.log")));
  var grants=new ArrayList<SharedDelivery.Grant>();var used=new HashSet<Integer>();var totals=new TreeMap<String,Double>();double lossBound=0;for(String line:Files.readAllLines(dir.resolve("path-selected.txt"))){if(line.isBlank())continue;int i=Integer.parseInt(line);if(i<0||i>=candidates.size()||!used.add(i))throw new IllegalStateException("Invalid selected candidate");var c=candidates.get(i);grants.add(c.grant());c.resources().forEach((k,v)->add(totals,k,v));lossBound+=c.lossBound();}
  for(var e:totals.entrySet())if(e.getValue()>limits.get(e.getKey())+1e-7*Math.max(1,limits.get(e.getKey())))throw new IllegalStateException("Linear resource violation: "+e.getKey());
  var plan=SharedDelivery.replay(n,in.requests(),grants,in.pairs());double solar=grants.stream().filter(g->n.device(g.source()).type()==Type.SOLAR).mapToDouble(g->g.request().watts()).sum();if(solar+1e-7<solarFloor)throw new IllegalStateException("Solar floor violated");if(plan.loss()>lossBound+1e-7*Math.max(1,lossBound))throw new IllegalStateException("Nonlinear replay exceeded loss bound");Files.writeString(dir.resolve("path-replay.txt"),"PASS: linear resources and nonlinear electrical replay\nactual_loss_W="+plan.loss()+"\nloss_upper_bound_W="+lossBound+"\ncandidates="+candidates.size()+"\n");return plan;
 }
}
