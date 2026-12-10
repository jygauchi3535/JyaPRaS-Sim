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
/** Visual ordering only: never changes the electrical port identity. */
public final class PortLayout {
 private PortLayout(){}
 public static List<Integer> order(Network n,Device d,boolean out){
  var peers=new HashMap<Integer,Device>();
  for(var c:n.cables().values()) if(out?c.from().equals(d.id()):c.to().equals(d.id())) peers.put(out?c.out():c.in(),n.device(out?c.to():c.from()));
  var ports=new ArrayList<Integer>(); for(int i=1;i<=(out?d.outputs():d.inputs());i++)ports.add(i);
  ports.sort(Comparator.<Integer,Boolean>comparing(i->!peers.containsKey(i)).thenComparingDouble(i->peers.containsKey(i)?peers.get(i).y():0).thenComparingDouble(i->peers.containsKey(i)?peers.get(i).x():0).thenComparingInt(i->i));
  return List.copyOf(ports);
 }
}
