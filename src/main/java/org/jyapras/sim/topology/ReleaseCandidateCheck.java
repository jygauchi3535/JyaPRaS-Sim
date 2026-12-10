/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.topology;
import java.util.*;import java.nio.file.*;
import org.jyapras.sim.model.EnergyRequest;
import static org.jyapras.sim.topology.RevisionTransactions.Status.*;
public final class ReleaseCandidateCheck {
 static int checks; static void check(boolean b,String s){if(!b)throw new AssertionError(s);checks++;}
 public static void main(String[] args)throws Exception{
  Path out=Path.of(args[0]);Files.createDirectories(out);
  var f=AdmissionExperiment.contention();var t=new RevisionTransactions(f.d(),.5,f.switches());var v=t.version();var q=f.requests().getFirst();var a=t.reserve("a",v,q,2);
  check(a.status()==GRANTED,"grant");check(t.version().revision()==1,"revision");check(t.reserve("a",v,q,2).equals(a),"exact retry");check(t.grants().size()==1,"no double reservation");check(t.reserve("a",v,f.requests().get(1),2).status()==CONFLICT,"changed payload");check(t.reserve("b",v,f.requests().get(1),2).status()==STALE_REVISION,"stale revision");check(!t.rotate(t.version()),"active epoch rotation");
  var current=t.version();check(t.reserve("c",current,f.requests().get(1),2).status()==DENIED,"contention");check(t.version().equals(current),"denial no mutation");check(t.release("d",current,q.id()).status()==RELEASED,"release");check(t.grants().isEmpty(),"released");check(t.release("d",current,q.id()).status()==RELEASED,"release retry");check(t.version().revision()==2,"release only once");check(!t.rotate(current),"stale rotation");check(t.rotate(t.version()),"epoch rotation");check(t.version().revision()==0,"new revision");check(t.reserve("a",v,q,2).status()==STALE_EPOCH,"old epoch replay");check(t.reserve("a",t.version(),q,2).status()==GRANTED,"new epoch transaction");
  Files.writeString(out.resolve("E07.txt"),"PASS: 18 in-process transaction checks. No wire protocol, persistence or distributed recovery.\n");
  var rows=new ArrayList<String>(List.of("fixture,request,oracleFeasible,oracleMaxWh,paths,ledgerGranted"));
  var fixtures=new ArrayList<AdmissionExperiment.Fixture>();fixtures.add(new AdmissionExperiment.Fixture("figure5",Design.figure5(),List.of(new EnergyRequest("Q","D",Set.of("S"),10,0,1,10)),Map.of()));fixtures.add(f);fixtures.add(AdmissionExperiment.switchFixture());fixtures.add(AdmissionExperiment.pfp("direct",true,250,false));for(int b:new int[]{100,200,250})fixtures.add(AdmissionExperiment.pfp("routed-"+b,false,b,false));fixtures.add(AdmissionExperiment.pfp("alternate",false,250,true));
  for(var fixture:fixtures){var ledger=new ReservationLedger(fixture.d(),.5,fixture.switches());for(var r:fixture.requests()){
   var o=AdmissionOracle.evaluate(fixture.d(),.5,fixture.switches(),ledger.grants().values(),r);boolean grant=ledger.reserve(r,10000).isPresent();check(o.feasible()==grant,"oracle disagreement "+fixture.id()+" "+r.id());rows.add(fixture.id()+","+r.id()+","+o.feasible()+","+o.maximumWh()+","+o.paths()+","+grant);
   if(fixture.id().equals("figure5"))check(Math.abs(o.maximumWh()-10)<1e-8,"figure 5 bound");
  }}
  Files.write(out.resolve("E01-oracle.csv"),rows);Files.writeString(out.resolve("SUCCESS.txt"),"PASS: "+checks+" checks; bounded fixture oracle and local transaction semantics.\n");System.out.println("RC1_CHECKS_PASS="+checks);
 }
}
