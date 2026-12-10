/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import org.jyapras.sim.topology.*;
import org.jyapras.sim.model.EnergyRequest;
import org.jyapras.sim.infrastructure.Infrastructure.*;
import java.util.*;
import static org.jyapras.sim.electrical.Electrical.*;
/** Conservative snapshot for one unsplit request in the regulated DC model.
 * No claim about shared buses, concurrent flows or real electrical safety. */
public final class GraphBridge {
 private GraphBridge(){}
 public record Envelope(double capacityW,double efficiency){}
 public static Envelope envelope(Electrical.Device a,Electrical.Device b,Cable c){
  double v=a.volts(),r=c.resistance();
  double i=Math.min(Math.min(a.amps(),b.amps()),c.amps());
  i=Math.min(i,Math.min(a.watts(),b.watts())/v);
  i=Math.min(i,Math.min(v/(2*r),(v-c.minReceive())/r));
  i=Math.max(0,i); return new Envelope(v*i,1-i*r/v);
 }
 public static Design project(Network n,double hours){
  Electrical.pos(hours);n.validate();Design d=Design.empty();
  for(var x:n.devices().values()){
   Kind k=source(x.type())?Kind.SOURCE:transit(x.type())?Kind.ROUTER:Kind.LOAD;
   d=d.add(new org.jyapras.sim.infrastructure.Infrastructure.Device(x.id(),k,x.x(),x.y()));
   if(k==Kind.SOURCE){double cap=x.enabled()?Math.min(x.watts(),x.volts()*x.amps()):0;d=d.budget(x.id(),new Design.Budget(cap,cap*hours));}
  }
  for(var c:n.cables().values()){
   var a=n.device(c.from());var b=n.device(c.to());var e=envelope(a,b,c);
   if(a.enabled()&&b.enabled()&&e.capacityW()>0)d=d.connect(c.id(),c.from(),c.to(),e.efficiency(),e.capacityW());
  }
  return d;
 }
 public record Comparison(boolean electricalFound,boolean graphFound,double graphBoundWh,double requestWh){}
 public static Comparison compare(Network n,String s,String t,double watts,double hours){
  Electrical.pos(watts);Electrical.pos(hours);Objects.requireNonNull(s,"Choose source");Objects.requireNonNull(t,"Choose appliance");
  if(!source(n.device(s).type())||source(n.device(t).type())||transit(n.device(t).type()))throw new IllegalArgumentException("Choose source and appliance");
  boolean found;try{Electrical.route(n,s,t,watts);found=true;}catch(IllegalArgumentException ex){found=false;}
  var req=new EnergyRequest("compare",t,Set.of(s),watts*hours,0,0,watts);
  var candidates=PathAnalysis.analyze(project(n,hours),req,hours,10000);
  return new Comparison(found,candidates.stream().anyMatch(PathAnalysis.Candidate::feasible),candidates.stream().mapToDouble(PathAnalysis.Candidate::boundWh).max().orElse(0),watts*hours);
 }
}
