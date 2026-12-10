/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.nio.file.*;
import static org.jyapras.sim.electrical.Electrical.*;
public final class ElectricalCheck {
 private static int count;
 private static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);count++;}
 private static void near(double a,double b,String msg){check(Math.abs(a-b)<1e-7,msg);}
 private static void reject(Runnable r,String msg){try{r.run();}catch(IllegalArgumentException e){count++;return;}throw new AssertionError(msg);}
 public static void main(String[] args)throws Exception{
  var n=Electrical.home();var c=n.cables().get("solar");near(c.resistance(),2*.01724*10/2.08,"resistance");var r=measure(c,48,200);near(r.current(),200./48,"current");near(r.drop(),r.current()*c.resistance(),"drop");near(r.loss(),r.current()*r.current()*c.resistance(),"loss");near(r.input(),r.output()+r.loss(),"conservation");
  var thin=new Cable("thin","Solar",1,"Core",1,"22 AWG",.326,Material.COPPER,10,5,43.2);check(thin.resistance()>c.resistance(),"gauge");reject(()->measure(thin,48,240),"voltage drop");reject(()->measure(c,48,300),"current limit");reject(()->measure(c,48,Double.NaN),"NaN");reject(()->new Cable("bad","Solar",1,"Core",1,"14 AWG",1,Material.COPPER,10,5,43.2),"area mismatch");
  var result=route(n,"Solar","Computer",80);near(result.delivered(),80,"delivery");check(result.path().size()==3,"ERO path");check(result.supplied()>80,"source accounting");near(result.supplied()-result.delivered(),result.readings().values().stream().mapToDouble(Reading::loss).sum(),"end to end conservation");var outlet=n.device("Outlet");check(outlet.inputs()==1&&outlet.outputs()==1,"ERO ports");n.update(new Device(outlet.id(),outlet.type(),outlet.x(),outlet.y(),outlet.volts(),outlet.amps(),outlet.watts(),false));reject(()->route(n,"Solar","Computer",80),"ERO off");n.update(outlet);near(route(n,"Grid","Computer",80).delivered(),80,"alternative source");
  reject(()->n.connect(new Cable("occupied","Solar",1,"Core",3,"14 AWG",2.08,Material.COPPER,10,5,43.2)),"occupied port");check(!n.cables().containsKey("occupied"),"atomic failure");reject(()->n.connect(new Cable("reverse","Computer",1,"Core",3,"14 AWG",2.08,Material.COPPER,10,5,43.2)),"wrong direction");var pc=n.device("Computer");reject(()->n.update(new Device(pc.id(),pc.type(),pc.x(),pc.y(),24,5,80,true)),"voltage mismatch");near(n.device("Computer").volts(),48,"rollback");reject(()->route(n,"Solar","Computer",81),"load limit");
  var p=Files.createTempFile("jyapras-electrical-",".jye");try{n.save(p);var m=Network.open(p);check(m.devices().equals(n.devices()),"device persistence");check(m.cables().equals(n.cables()),"cable persistence");near(route(m,"Solar","Computer",80).supplied(),result.supplied(),"roundtrip output");m.removeDevice("Outlet");check(m.cables().size()==2,"cascade delete");reject(()->route(m,"Solar","Computer",80),"disconnected");}finally{Files.deleteIfExists(p);}
  System.out.printf(java.util.Locale.ROOT,"SMART_HOME supplied=%.6f W delivered=%.6f W loss=%.6f W%n",result.supplied(),result.delivered(),result.loss());System.out.println("ELECTRICAL_CHECKS_PASS="+count);
 }
}
