/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.util.*;import java.nio.file.*;
public final class ExclusiveVerifierCheck {
 static void reject(Runnable r){try{r.run();}catch(IllegalStateException e){return;}throw new AssertionError("Corrupt trace accepted");}
 public static void main(String[] args)throws Exception{
  var p=SwitchControl.open(Path.of(args[0]).resolve("scripts/fixtures/FinalResidential.jye"));var req=new ArrayList<SharedDelivery.Request>();for(var e:new TreeMap<>(p.profiles()).entrySet())if(e.getValue().enabled())req.add(new SharedDelivery.Request("Q"+req.size(),"Solar_PV",e.getKey(),e.getValue().watts()));
  var input=new ElectricalExperiments.Input(p.network(),p.pairs(),req);var batch=ConcurrentDelivery.plan(input.network(),req.stream().map(r->new ConcurrentDelivery.Request(r.id(),r.source(),r.load(),r.watts())).toList(),input.pairs());ExclusiveVerifier.verify(input,batch);
  reject(()->ExclusiveVerifier.verify(input,new ConcurrentDelivery.Batch(batch.decisions(),batch.readings(),batch.supplied()+1,batch.delivered(),batch.loss())));
  reject(()->ExclusiveVerifier.verify(input,new ConcurrentDelivery.Batch(batch.decisions().subList(0,1),batch.readings(),batch.supplied(),batch.delivered(),batch.loss())));
  var corrupt=new HashMap<>(batch.readings());corrupt.remove(corrupt.keySet().iterator().next());reject(()->ExclusiveVerifier.verify(input,new ConcurrentDelivery.Batch(batch.decisions(),corrupt,batch.supplied(),batch.delivered(),batch.loss())));
  System.out.println("EXCLUSIVE_VERIFIER_CHECKS_PASS=4");
 }
}
