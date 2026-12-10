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
public final class CatalogCheck {
 public static void main(String[] args)throws Exception {int n=0;for(String key:List.of("direct","home","campus","industrial","alternative")){var s=DeviceCatalog.scenario(key);var r=new EnergyRequest("Q",s.load(),Set.of(s.source()),s.wh(),0,1,s.watts());var p=DeliveryPreview.evaluate(s.design(),r,.5,2);if(p.chosen().isEmpty()||Math.abs(p.deliveredWh()-s.wh())>1e-8)throw new AssertionError(key);n++;if(p.sourceWh()<p.deliveredWh())throw new AssertionError(key+" conservation");n++;var file=java.nio.file.Files.createTempFile("catalog-",".jyp");try{s.design().save(file);var d=Design.open(file);if(!d.graph().devices().equals(s.design().graph().devices()) || !d.graph().ports().equals(s.design().graph().ports()) || !d.graph().links().equals(s.design().graph().links()) || !d.sources().equals(s.design().sources()))throw new AssertionError(key+" round trip");n++;}finally{java.nio.file.Files.deleteIfExists(file);}}System.out.println("CATALOG_CHECKS_PASS="+n);}
}
