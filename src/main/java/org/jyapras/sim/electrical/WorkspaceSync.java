/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import org.jyapras.sim.topology.*;
import org.jyapras.sim.infrastructure.Infrastructure.Kind;
import java.util.*;
import static org.jyapras.sim.electrical.Electrical.*;
/** Explicit synthetic completion, never an inference of actual installed wiring. */
public final class WorkspaceSync {
 private WorkspaceSync(){}
 public static Type type(String id,Kind k){String s=id.toLowerCase(Locale.ROOT);if(k==Kind.SOURCE)return s.contains("solar")?Type.SOLAR:s.contains("grid")?Type.GRID:Type.GENERATOR;if(k==Kind.ROUTER)return s.contains("ero")||s.contains("outlet")?Type.ERO:s.contains("switch")?Type.SWITCH:s.contains("edge")?Type.EDGE_ROUTER:Type.CORE_ROUTER;return s.contains("light")?Type.LIGHT:s.contains("computer")?Type.COMPUTER:s.contains("fridge")||s.contains("refrigerator")?Type.FRIDGE:s.contains("ev")?Type.EV:s.contains("hvac")?Type.HVAC:s.contains("server")?Type.SERVER:s.contains("motor")?Type.MOTOR:Type.CAMPUS;}
 public static Kind kind(Type t){return source(t)?Kind.SOURCE:transit(t)?Kind.ROUTER:Kind.LOAD;}
 public static Network complete(Design d,Network previous){var n=new Network();for(var x:d.graph().devices().values()){var old=previous.devices().get(x.id());double w=x.kind()==Kind.SOURCE?d.sources().get(x.id()).powerW():Math.max(1,d.graph().links().values().stream().filter(l->d.from(l).equals(x.id())||d.to(l).equals(x.id())).mapToDouble(l->l.capacityW()).max().orElse(100));if(old!=null&&kind(old.type())==x.kind()){n.add(new Device(x.id(),old.type(),x.x(),x.y(),old.volts(),old.amps(),x.kind()==Kind.SOURCE?Math.max(1e-9,w):old.watts(),old.enabled()&&(x.kind()!=Kind.SOURCE||w>0)));}else{n.add(new Device(x.id(),type(x.id(),x.kind()),x.x(),x.y(),48,Math.max(1,w/48),Math.max(1e-9,w),x.kind()!=Kind.SOURCE||w>0));}}
 // Preserve surviving explicit cables and their port assignments first.
 for(var l:d.graph().links().values()){var c=previous.cables().get(l.id());if(c!=null&&c.from().equals(d.from(l))&&c.to().equals(d.to(l)))n.connect(c);}
 for(var l:d.graph().links().values()){if(n.cables().containsKey(l.id()))continue;var a=n.device(d.from(l));var b=n.device(d.to(l));int out=free(n,a,true),in=free(n,b,false);n.connect(new Cable(l.id(),a.id(),out,b.id(),in,"14 AWG",2.08,Material.COPPER,5,Math.max(1e-9,l.capacityW()/a.volts()),b.volts()*.9));}return n;}
 private static int free(Network n,Device d,boolean out){for(int i=1;i<=(out?d.outputs():d.inputs());i++){final int p=i;if(n.cables().values().stream().noneMatch(c->out?c.from().equals(d.id())&&c.out()==p:c.to().equals(d.id())&&c.in()==p))return i;}throw new IllegalArgumentException("No free electrical port on "+d.id()+"; edit topology or use abstract mode");}
 /** Preserve disabled links visually with zero capacity; do not resurrect their service. */
 public static Design project(Network n,double hours){var d=GraphBridge.project(n,hours);for(var c:n.cables().values())if(!d.graph().links().containsKey(c.id()))d=d.connect(c.id(),c.from(),c.to(),1,0);return d;}
 public static boolean sameTopology(Design a,Design b){if(!a.graph().devices().keySet().equals(b.graph().devices().keySet())||!a.graph().links().keySet().equals(b.graph().links().keySet()))return false;for(var l:a.graph().links().values()){var r=b.graph().link(l.id());if(!a.from(l).equals(b.from(r))||!a.to(l).equals(b.to(r)))return false;}return true;}
}
