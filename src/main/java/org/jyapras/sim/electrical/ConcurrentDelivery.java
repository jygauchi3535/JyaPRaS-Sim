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
/** Conservative concurrent fixed-interval planner: exclusive cable use, aggregate device limits.
 * No nonlinear shared-cable superposition, no physical switching actuation. */
public final class ConcurrentDelivery {
 private ConcurrentDelivery(){}
 public record Pair(int in,int out){}
 public record Request(String id,String source,String load,double watts){public Request{org.jyapras.sim.infrastructure.Infrastructure.identifier(id);pos(watts);}}
 public record Decision(Request request,Delivery delivery,String reason){public boolean granted(){return delivery!=null;}}
 public record Batch(List<Decision> decisions,Map<String,Reading> readings,double supplied,double delivered,double loss){public Batch{decisions=List.copyOf(decisions);readings=Map.copyOf(readings);}}
 public static Batch plan(Network n,List<Request> requests,Map<String,Pair> switches){n.validate();for(var e:switches.entrySet()){var d=n.device(e.getKey());var p=e.getValue();if(d.type()!=Type.SWITCH||p.in()<1||p.in()>d.inputs()||p.out()<1||p.out()>d.outputs())throw new IllegalArgumentException("Invalid switch pair");}var seen=new HashSet<String>();var loads=new HashSet<String>();var reserved=new LinkedHashMap<String,Reading>();var decisions=new ArrayList<Decision>();var inW=new HashMap<String,Double>();var outW=new HashMap<String,Double>();var inA=new HashMap<String,Double>();var outA=new HashMap<String,Double>();double supply=0,delivered=0;
 for(var req:requests){if(!seen.add(req.id()))throw new IllegalArgumentException("Duplicate request ID");if(loads.contains(req.load())){decisions.add(new Decision(req,null,"Load already granted"));continue;}try{
 var copy=new Network();for(var d:n.devices().values())copy.add(d);for(var c:n.cables().values()){if(reserved.containsKey(c.id()))continue;var a=n.device(c.from());var b=n.device(c.to());if(a.type()==Type.SWITCH&&(!switches.containsKey(a.id())||switches.get(a.id()).out()!=c.out()))continue;if(b.type()==Type.SWITCH&&(!switches.containsKey(b.id())||switches.get(b.id()).in()!=c.in()))continue;copy.connect(c);}
 // Derate devices by remaining input/output budgets; conservative common limit.
 for(var d:n.devices().values()){double w=Math.min(d.watts()-inW.getOrDefault(d.id(),0.0),d.watts()-outW.getOrDefault(d.id(),0.0));double a=Math.min(d.amps()-inA.getOrDefault(d.id(),0.0),d.amps()-outA.getOrDefault(d.id(),0.0));copy.update(new Device(d.id(),d.type(),d.x(),d.y(),d.volts(),Math.max(1e-12,a),Math.max(1e-12,w),d.enabled()&&w>1e-9&&a>1e-9));}
 var r=Electrical.route(copy,req.source(),req.load(),req.watts());for(var id:r.path()){var c=n.cables().get(id);var m=r.readings().get(id);reserved.put(id,m);inW.merge(c.to(),m.output(),Double::sum);outW.merge(c.from(),m.input(),Double::sum);inA.merge(c.to(),m.current(),Double::sum);outA.merge(c.from(),m.current(),Double::sum);}loads.add(req.load());supply+=r.supplied();delivered+=r.delivered();decisions.add(new Decision(req,r,"Granted"));
 }catch(IllegalArgumentException e){decisions.add(new Decision(req,null,e.getMessage()));}}
 return new Batch(decisions,reserved,supply,delivered,supply-delivered);}
}
