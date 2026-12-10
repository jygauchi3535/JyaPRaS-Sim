/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.util.*;
import static org.jyapras.sim.electrical.IndependentVerifier.*;
/** Converts only immutable traces to the independent electrical checker. No solver calls. */
public final class ExclusiveVerifier {
 private ExclusiveVerifier(){}
 public static void verify(ElectricalExperiments.Input input,ConcurrentDelivery.Batch batch){
  var byId=new HashMap<String,SharedDelivery.Request>();for(var r:input.requests())require(byId.put(r.id(),r)==null,"duplicate input request");
  var seen=new HashSet<String>();var cables=new HashSet<String>();var decisions=new ArrayList<SharedDelivery.Decision>();var sources=new HashMap<String,Double>();
  for(var d:batch.decisions()){
   var r=d.request();var expected=byId.get(r.id());require(expected!=null&&seen.add(r.id())&&expected.source().equals(r.source())&&expected.load().equals(r.load())&&expected.watts()==r.watts(),"exclusive request identity");
   if(!d.granted()){decisions.add(new SharedDelivery.Decision(expected,null,d.reason()));continue;}
   var g=d.delivery();require(!g.path().isEmpty()&&new HashSet<>(g.path()).equals(g.readings().keySet()),"exclusive path/readings");
   double loss=0;for(String id:g.path()){require(cables.add(id),"exclusive cable reused");require(g.readings().get(id).equals(batch.readings().get(id)),"exclusive batch reading mismatch");loss+=g.readings().get(id).loss();}
   eq(g.supplied(),g.readings().get(g.path().getFirst()).input(),"exclusive supply");eq(g.delivered(),r.watts(),"exclusive delivery");eq(g.loss(),loss,"exclusive losses");eq(g.supplied(),g.delivered()+g.loss(),"exclusive route balance");
   add(sources,r.source(),g.supplied());decisions.add(new SharedDelivery.Decision(expected,new SharedDelivery.Grant(expected,r.source(),g.path()),d.reason()));
  }
  require(seen.equals(byId.keySet())&&cables.equals(batch.readings().keySet()),"exclusive completeness");
  IndependentVerifier.verify(input,new SharedDelivery.Plan(decisions,batch.readings(),sources,batch.supplied(),batch.delivered(),batch.loss()));
 }
}
