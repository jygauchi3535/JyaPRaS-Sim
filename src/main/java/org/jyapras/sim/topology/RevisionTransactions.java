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
/** In-memory serialized transaction controller; no wire protocol or persistence. */
public final class RevisionTransactions {
 public record Version(UUID epoch,long revision){}
 public enum Status { GRANTED, DENIED, RELEASED, NOT_FOUND, STALE_EPOCH, STALE_REVISION, CONFLICT, REPLAY_LIMIT }
 public record Result(Status status,Version version,Optional<ReservationLedger.Grant> grant){}
 private record Command(Version expected,String operation,String requestId,EnergyRequest request,int k){}
 private record Entry(Command command,Result result){}
 private final ReservationLedger ledger;
 private final Map<String,Entry> history=new HashMap<>();
 private Version version=new Version(UUID.randomUUID(),0);
 public RevisionTransactions(Design design,double hours,Map<String,Set<ReservationLedger.Pair>> switches){ledger=new ReservationLedger(design,hours,switches);}
 public synchronized Version version(){return version;}
 public synchronized Map<String,ReservationLedger.Grant> grants(){return ledger.grants();}
 public synchronized Result reserve(String tx,Version expected,EnergyRequest r,int k){Objects.requireNonNull(r);return execute(tx,new Command(expected,"reserve",r.id(),r,k));}
 public synchronized Result release(String tx,Version expected,String id){return execute(tx,new Command(expected,"release",Objects.requireNonNull(id),null,0));}
 private Result result(Status status){return new Result(status,version,Optional.empty());}
 private Result execute(String tx,Command c){
  Objects.requireNonNull(tx);Objects.requireNonNull(c.expected());if(tx.isBlank())throw new IllegalArgumentException("Empty transaction ID");
  if(!version.epoch().equals(c.expected().epoch()))return result(Status.STALE_EPOCH);
  var old=history.get(tx);if(old!=null)return old.command().equals(c)?old.result():result(Status.CONFLICT);
  if(!version.equals(c.expected()))return result(Status.STALE_REVISION);
  if(history.size()>=100000)return result(Status.REPLAY_LIMIT);
  if(version.revision()==Long.MAX_VALUE)throw new IllegalStateException("Revision exhausted");
  Result out;
  if(c.operation().equals("reserve")){
   var existing=ledger.grants().get(c.requestId());
   if(existing!=null&&!existing.request().equals(c.request()))out=result(Status.CONFLICT);
   else {var g=ledger.reserve(c.request(),c.k());if(g.isPresent()&&existing==null)advance();out=new Result(g.isPresent()?Status.GRANTED:Status.DENIED,version,g);}
  } else {boolean removed=ledger.release(c.requestId());if(removed)advance();out=result(removed?Status.RELEASED:Status.NOT_FOUND);}
  history.put(tx,new Entry(c,out));return out;
 }
 private void advance(){version=new Version(version.epoch(),Math.incrementExact(version.revision()));}
 /** Rotate only an empty ledger with a current token. Old epoch commands are fenced. */
 public synchronized boolean rotate(Version expected){if(!version.equals(expected)||!ledger.grants().isEmpty())return false;version=new Version(UUID.randomUUID(),0);history.clear();return true;}
}
