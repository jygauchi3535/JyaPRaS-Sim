/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.topology;
import java.util.*;import java.nio.file.*;import org.jyapras.sim.model.*;
import static org.jyapras.sim.infrastructure.Infrastructure.*;
/** Local ledger semantics and bounded scale checks, not a wire protocol test. */
public final class FinalLedgerCheck {
 static void require(boolean b){if(!b)throw new AssertionError("Ledger check failed");}
 public static void main(String[] args)throws Exception{
  Path out=Path.of(args[0]);Files.createDirectories(out);var f=AdmissionExperiment.contention();var l=new ReservationLedger(f.d(),.5,f.switches());var r=f.requests().getFirst();var g=l.reserve(r,2).orElseThrow();require(l.reserve(r,2).orElseThrow().equals(g));require(l.grants().size()==1);boolean reject=false;try{l.reserve(new EnergyRequest(r.id(),r.destination(),r.eligibleSources(),50,0,1,100),2);}catch(IllegalArgumentException e){reject=true;}require(reject);require(l.grants().size()==1);require(l.release(r.id()));require(!l.release(r.id()));require(l.grants().isEmpty());require(l.reserve(r,2).isPresent());Files.writeString(out.resolve("E05.txt"),"PASS: active duplicate idempotency, conflicting duplicate rejection, release and reuse. No tombstone or epoch semantics.\n");
  var rows=new ArrayList<String>(List.of("requests,grants,deliveredWh,seconds"));for(int count:new int[]{4,16,32,64}){Design d=Design.empty().add(new Device("S",Kind.SOURCE,0,0)).budget("S",new Design.Budget(count*10,count*10));var req=new ArrayList<EnergyRequest>();for(int i=0;i<count;i++){String id="D"+i;d=d.add(new Device(id,Kind.LOAD,1,i)).connect("e"+i,"S",id,1,10);req.add(new EnergyRequest("Q"+i,id,Set.of("S"),10,0,1,10));}var ledger=new ReservationLedger(d,.5,Map.of());long start=System.nanoTime();for(var q:req)require(ledger.reserve(q,1).isPresent());double elapsed=(System.nanoTime()-start)/1e9;double delivered=ledger.grants().values().stream().flatMap(x->x.slots().stream()).mapToDouble(s->s.deliveredW()*.5).sum();require(Math.abs(delivered-count*10)<1e-8);rows.add(count+","+ledger.grants().size()+","+delivered+","+elapsed);}
  Files.write(out.resolve("E06.csv"),rows);Files.writeString(out.resolve("E07.txt"),"See RC1 checks for in-process epoch/revision transaction lifecycle. This legacy ledger does not implement it.\n");System.out.println("FINAL_LEDGER_CHECKS_PASS");
 }
}
