/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import static org.jyapras.sim.electrical.Electrical.*;
public final class GraphBridgeCheck {
 static int count;static void check(boolean b){if(!b)throw new AssertionError("check "+(count+1));count++;}
 public static void main(String[] args)throws Exception{
  var n=home();var g=GraphBridge.project(n,2);check(g.graph().devices().size()==5);check(g.graph().links().size()==4);check(g.sources().get("Solar").energyWh()==400);
  for(var c:n.cables().values()){var e=GraphBridge.envelope(n.device(c.from()),n.device(c.to()),c);check(e.efficiency()>=.5&&e.efficiency()<=1);for(int i=0;i<=10;i++){double p=e.capacityW()*i/10;check(measure(c,n.device(c.from()).volts(),p).output()+1e-8>=p*e.efficiency());}}
  var c=GraphBridge.compare(n,"Solar","Computer",50,1);check(c.electricalFound()&&c.graphFound());
  for(int w=1;w<=100;w++){var r=GraphBridge.compare(n,"Solar","Computer",w,1);check(!r.graphFound()||r.electricalFound());}
  var o=n.device("Outlet");n.update(new Device(o.id(),o.type(),o.x(),o.y(),o.volts(),o.amps(),o.watts(),false));check(GraphBridge.project(n,1).graph().links().size()==2);var off=GraphBridge.compare(n,"Solar","Computer",50,1);check(!off.electricalFound()&&!off.graphFound());
  System.out.println("BRIDGE_CHECKS_PASS="+count);
 }
}
