/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.topology;
import java.util.*;
import org.jyapras.sim.model.*;
public final class PreviewCheck {
 static int count;static void check(boolean b){if(!b)throw new AssertionError("Check "+(count+1));count++;}static void near(double a,double b){check(Math.abs(a-b)<1e-8);}
 public static void main(String[] args){var d=Design.figure5();var r=new EnergyRequest("Q","D",Set.of("S"),10,0,1,10);var x=DeliveryPreview.evaluate(d,r,.5,2);check(x.chosen().orElseThrow().links().equals(List.of("b1","b2")));near(x.deliveredWh(),10);near(x.sourceWh(),10/.9216);near(x.lossWh(),10/.9216-10);check(x.slots().size()==2);near(x.slots().getFirst().flows().getFirst().inputW(),10/.9216);near(x.slots().getFirst().flows().getLast().outputW(),10);check(DeliveryPreview.evaluate(d,r,.5,1).chosen().isEmpty());var h=DeliveryPreview.home();var y=DeliveryPreview.evaluate(h,new EnergyRequest("Q","Computer",Set.of("Solar_PV"),80,0,1,80),.5,2);near(y.deliveredWh(),80);near(y.sourceWh(),80/.9604);var z=DeliveryPreview.rename(h,"Solar_PV","PV1");check(z.sources().containsKey("PV1"));check(z.from(z.graph().link("solar")).equals("PV1"));var partial=DeliveryPreview.evaluate(d,new EnergyRequest("Q","D",Set.of("S"),6,0,1,10),.5,2);near(partial.deliveredWh(),6);near(partial.slots().getLast().destinationW(),4.552);System.out.println("PREVIEW_CHECKS_PASS="+count);}
}
