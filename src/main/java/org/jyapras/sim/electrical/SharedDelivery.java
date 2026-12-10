/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.util.*;
import static org.jyapras.sim.electrical.Electrical.*;
/** Greedy, atomic, unsplit request admission on an acyclic union of regulated DC service paths.
 * Shared cable losses are evaluated once at aggregate current. Source attribution is accounting,
 * not physical electron tracing. No unregulated bus, thermal or transient model. */
public final class SharedDelivery {
 private SharedDelivery(){}
 public record Request(String id,String source,String load,double watts){public Request{org.jyapras.sim.infrastructure.Infrastructure.identifier(id);Objects.requireNonNull(source);Objects.requireNonNull(load);pos(watts);}}
 public record Grant(Request request,String source,List<String> path){public Grant{path=List.copyOf(path);}}
 public record Decision(Request request,Grant grant,String reason){public boolean granted(){return grant!=null;}}
 public record Plan(List<Decision> decisions,Map<String,Reading> readings,Map<String,Double> sources,double supplied,double delivered,double loss){public Plan{decisions=List.copyOf(decisions);readings=Map.copyOf(readings);sources=Map.copyOf(sources);}}
 private record Evaluation(Map<String,Reading> readings,Map<String,Double> sources,double supplied,double delivered,double loss){}
 private static final int LIMIT=10000;
 public static Plan plan(Network n,List<Request> requests,Map<String,ConcurrentDelivery.Pair> pairs){
  n.validate();SwitchControl.validate(n,pairs);var allowed=SwitchControl.filtered(n,pairs);var accepted=new ArrayList<Grant>();var decisions=new ArrayList<Decision>();var ids=new HashSet<String>();var loads=new HashSet<String>();Evaluation current=evaluate(n,accepted);
  for(var r:requests){if(!ids.add(r.id()))throw new IllegalArgumentException("Duplicate request ID");var d=n.devices().get(r.load());if(d==null||source(d.type())||transit(d.type())||!d.enabled()||loads.contains(r.load())){decisions.add(new Decision(r,null,"Invalid, disabled or already allocated appliance"));continue;}
   var sources=allowed.devices().values().stream().filter(s->source(s.type())&&s.enabled()&&(r.source().isEmpty()||s.id().equals(r.source()))).sorted(Comparator.comparingInt((Device s)->s.type()==Type.SOLAR?0:s.type()==Type.GENERATOR?1:2).thenComparing(Device::id)).toList();
   Grant chosen=null;Evaluation next=null;int[] steps={0};String[] reason={"No compatible path or insufficient aggregate resources"};
   for(var s:sources){var candidate=new ArrayList<Grant>();search(allowed,n,s.id(),s.id(),r,new HashSet<>(),new ArrayList<>(),accepted,candidate,steps,reason);if(!candidate.isEmpty()){chosen=candidate.getFirst();var trial=new ArrayList<>(accepted);trial.add(chosen);next=evaluate(n,trial);break;}if(steps[0]>=LIMIT)break;}
   if(chosen==null){decisions.add(new Decision(r,null,steps[0]>=LIMIT?"Search limit reached; "+reason[0]:reason[0]));continue;}
   accepted.add(chosen);loads.add(r.load());current=next;decisions.add(new Decision(r,chosen,"Granted"));
  }
  return new Plan(decisions,current.readings(),current.sources(),current.supplied(),current.delivered(),current.loss());
 }
 /** Replay explicit unsplit routes with topology, switches and aggregate electrical checks. */
 public static Plan replay(Network n,List<Request> requests,List<Grant> grants,Map<String,ConcurrentDelivery.Pair> pairs){
  n.validate();SwitchControl.validate(n,pairs);var byId=new HashMap<String,Request>();for(var r:requests)if(byId.put(r.id(),r)!=null)throw new IllegalArgumentException("Duplicate request");var chosen=new HashMap<String,Grant>();var loads=new HashSet<String>();
  for(var g:grants){var r=g.request();if(!r.equals(byId.get(r.id()))||chosen.put(r.id(),g)!=null||!loads.add(r.load()))throw new IllegalArgumentException("Invalid request assignment");var src=n.device(g.source());var dst=n.device(r.load());if(!source(src.type())||!src.enabled()||!dst.enabled()||source(dst.type())||transit(dst.type())||(!r.source().isEmpty()&&!r.source().equals(g.source())))throw new IllegalArgumentException("Invalid endpoints");String here=src.id();var visited=new HashSet<String>();visited.add(here);for(String id:g.path()){var c=n.cables().get(id);if(c==null||!c.from().equals(here)||!SwitchControl.permitted(n,c,pairs)||!n.device(c.to()).enabled()||!visited.add(c.to()))throw new IllegalArgumentException("Invalid path");here=c.to();}if(g.path().isEmpty()||!here.equals(r.load()))throw new IllegalArgumentException("Wrong destination");}
  var e=evaluate(n,grants);var decisions=requests.stream().map(r->new Decision(r,chosen.get(r.id()),chosen.containsKey(r.id())?"Granted":"Not selected")).toList();return new Plan(decisions,e.readings(),e.sources(),e.supplied(),e.delivered(),e.loss());
 }
 private static boolean search(Network allowed,Network original,String src,String here,Request r,Set<String> visited,List<String> path,List<Grant> accepted,List<Grant> found,int[] steps,String[] reason){
  if(++steps[0]>LIMIT||path.size()>64||!allowed.device(here).enabled()||!visited.add(here))return false;
  try{if(here.equals(r.load())){var g=new Grant(r,src,path);var trial=new ArrayList<>(accepted);trial.add(g);try{evaluate(original,trial);found.add(g);return true;}catch(IllegalArgumentException e){reason[0]=e.getMessage();return false;}}
   for(var c:allowed.cables().values())if(c.from().equals(here)){path.add(c.id());boolean ok=search(allowed,original,src,c.to(),r,visited,path,accepted,found,steps,reason);path.removeLast();if(ok)return true;if(steps[0]>=LIMIT)return false;}return false;
  }finally{visited.remove(here);}
 }
 private static Evaluation evaluate(Network n,List<Grant> grants){
  var used=new LinkedHashSet<String>();var paths=new HashMap<String,List<Grant>>();var indegree=new HashMap<String,Integer>();var outgoing=new HashMap<String,List<Cable>>();
  for(var g:grants)for(var id:g.path()){paths.computeIfAbsent(id,k->new ArrayList<>()).add(g);if(used.add(id)){var c=n.cables().get(id);indegree.putIfAbsent(c.from(),0);indegree.merge(c.to(),1,Integer::sum);outgoing.computeIfAbsent(c.from(),k->new ArrayList<>()).add(c);}}
  var queue=new PriorityQueue<String>();indegree.forEach((k,v)->{if(v==0)queue.add(k);});var order=new ArrayList<String>();while(!queue.isEmpty()){var v=queue.remove();order.add(v);for(var c:outgoing.getOrDefault(v,List.of()))if(indegree.merge(c.to(),-1,Integer::sum)==0)queue.add(c.to());}if(order.size()!=indegree.size())throw new IllegalArgumentException("Active route union contains a cycle");
  var need=new HashMap<String,Double>();for(var g:grants)need.put(g.request().id(),g.request().watts());var readings=new LinkedHashMap<String,Reading>();var inW=new HashMap<String,Double>();var outW=new HashMap<String,Double>();var inA=new HashMap<String,Double>();var outA=new HashMap<String,Double>();
  Collections.reverse(order);for(var v:order)for(var c:outgoing.getOrDefault(v,List.of())){var members=paths.get(c.id());double required=members.stream().mapToDouble(g->need.get(g.request().id())).sum();double volts=n.device(c.from()).volts(),disc=volts*volts-4*c.resistance()*required;if(!Double.isFinite(disc)||disc<0)throw new IllegalArgumentException("Shared cable resistive limit: "+c.id());double i=2*required/(volts+Math.sqrt(disc));var m=measure(c,volts,i*volts);readings.put(c.id(),m);for(var g:members)need.compute(g.request().id(),(k,w)->w*m.input()/required);inW.merge(c.to(),m.output(),Double::sum);outW.merge(c.from(),m.input(),Double::sum);inA.merge(c.to(),m.current(),Double::sum);outA.merge(c.from(),m.current(),Double::sum);}
  for(var d:n.devices().values()){double iw=inW.getOrDefault(d.id(),0.0),ow=outW.getOrDefault(d.id(),0.0);if(Math.max(iw,ow)>d.watts()+1e-8||Math.max(inA.getOrDefault(d.id(),0.0),outA.getOrDefault(d.id(),0.0))>d.amps()+1e-9)throw new IllegalArgumentException("Aggregate device limit: "+d.id());if(transit(d.type())&&Math.abs(iw-ow)>1e-7*Math.max(1,iw))throw new IllegalArgumentException("Transit power imbalance: "+d.id());}
  var sources=new TreeMap<String,Double>();for(var g:grants)sources.merge(g.source(),need.get(g.request().id()),Double::sum);double supplied=sources.values().stream().mapToDouble(Double::doubleValue).sum(),delivered=grants.stream().mapToDouble(g->g.request().watts()).sum(),loss=readings.values().stream().mapToDouble(Reading::loss).sum();if(!Double.isFinite(supplied)||Math.abs(supplied-delivered-loss)>1e-7*Math.max(1,supplied))throw new IllegalArgumentException("Power conservation failed");return new Evaluation(readings,sources,supplied,delivered,loss);
 }
}
