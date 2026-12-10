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
/** Trace checker: does not invoke the planner, replay or electrical measure. */
public final class IndependentVerifier {
 private IndependentVerifier(){}
 static void require(boolean b,String msg){if(!b)throw new IllegalStateException("Independent verification: "+msg);}
 static void eq(double a,double b,String m){require(Double.isFinite(a)&&Double.isFinite(b)&&Math.abs(a-b)<=1e-7*Math.max(1,Math.max(Math.abs(a),Math.abs(b))),m);}
 static void add(Map<String,Double> m,String k,double v){m.merge(k,v,Double::sum);}
 static double get(Map<String,Double> m,String k){return m.getOrDefault(k,0.0);}
 public static void verify(ElectricalExperiments.Input in,SharedDelivery.Plan p){
  var n=in.network();var requests=new HashMap<String,SharedDelivery.Request>();for(var r:in.requests())require(requests.put(r.id(),r)==null,"duplicate request");
  var seen=new HashSet<String>();var loads=new HashSet<String>();var used=new HashSet<String>();var attributed=new HashMap<String,Double>();var sourceW=new HashMap<String,Double>();double delivered=0;
  for(var d:p.decisions()){
   var r=d.request();require(r.equals(requests.get(r.id()))&&seen.add(r.id()),"decision identity");if(!d.granted())continue;
   var g=d.grant();require(g.request().equals(r)&&loads.add(r.load()),"grant identity or duplicate load");var s=n.device(g.source());var l=n.device(r.load());require(source(s.type())&&s.enabled()&&l.enabled()&&!source(l.type())&&!transit(l.type())&&(r.source().isEmpty()||r.source().equals(s.id())),"endpoints");
   String here=s.id();var visited=new HashSet<String>();visited.add(here);require(!g.path().isEmpty(),"empty path");
   for(String id:g.path()){var c=n.cables().get(id);require(c!=null&&c.from().equals(here)&&n.device(c.to()).enabled()&&visited.add(c.to()),"route continuity");var a=n.device(c.from());var b=n.device(c.to());var x=in.pairs().get(a.id());var y=in.pairs().get(b.id());require((a.type()!=Type.SWITCH||x!=null&&x.out()==c.out())&&(b.type()!=Type.SWITCH||y!=null&&y.in()==c.in()),"switch ports");here=c.to();used.add(id);}
   require(here.equals(l.id()),"destination");double need=r.watts();for(int j=g.path().size()-1;j>=0;j--){String id=g.path().get(j);var reading=p.readings().get(id);require(reading!=null&&reading.output()>0&&Double.isFinite(reading.input()),"missing/invalid reading");add(attributed,id,need);need*=reading.input()/reading.output();}add(sourceW,s.id(),need);delivered+=r.watts();
  }
  require(seen.equals(requests.keySet())&&used.equals(p.readings().keySet()),"missing or extra decisions/readings");require(sourceW.keySet().equals(p.sources().keySet()),"source attribution keys");sourceW.forEach((k,v)->eq(v,p.sources().get(k),"source attribution"));
  var inW=new HashMap<String,Double>();var outW=new HashMap<String,Double>();var inA=new HashMap<String,Double>();var outA=new HashMap<String,Double>();var degree=new HashMap<String,Integer>();var outgoing=new HashMap<String,List<String>>();double losses=0;
  for(String id:used){var c=n.cables().get(id);var r=p.readings().get(id);double v=n.device(c.from()).volts(),res=2*(c.material()==Material.COPPER?.01724:.0282)*c.length()/c.area();double i=r.current();require(i>0&&i<=c.amps()+1e-9&&v-res*i>=c.minReceive()-1e-9&&i<=v/(2*res)+1e-9,"current/voltage/branch");eq(r.input(),v*i,"input");eq(r.drop(),res*i,"drop");eq(r.receivedVolts(),v-res*i,"receiving voltage");eq(r.loss(),res*i*i,"loss");eq(r.output(),v*i-res*i*i,"output");eq(r.output(),get(attributed,id),"per-route attribution");losses+=r.loss();add(inW,c.to(),r.output());add(outW,c.from(),r.input());add(inA,c.to(),i);add(outA,c.from(),i);degree.putIfAbsent(c.from(),0);degree.merge(c.to(),1,Integer::sum);outgoing.computeIfAbsent(c.from(),k->new ArrayList<>()).add(c.to());}
  var q=new ArrayDeque<String>();degree.forEach((k,v)->{if(v==0)q.add(k);});int nodes=0;while(!q.isEmpty()){String a=q.remove();nodes++;for(String b:outgoing.getOrDefault(a,List.of()))if(degree.merge(b,-1,Integer::sum)==0)q.add(b);}require(nodes==degree.size(),"active union cycle");
  for(var d:n.devices().values()){String k=d.id();double a=get(inW,k),b=get(outW,k);require(Math.max(a,b)<=d.watts()+1e-8&&Math.max(get(inA,k),get(outA,k))<=d.amps()+1e-9,"device limit "+k);if(transit(d.type()))eq(a,b,"transit balance "+k);if(source(d.type()))eq(b,get(sourceW,k),"source output "+k);}
  eq(p.delivered(),delivered,"total delivery");eq(p.loss(),losses,"total loss");eq(p.supplied(),sourceW.values().stream().mapToDouble(Double::doubleValue).sum(),"total supply");eq(p.supplied(),p.delivered()+p.loss(),"global balance");
 }
}
