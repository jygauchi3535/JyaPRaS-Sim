/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.topology;
import java.util.*;
import static org.jyapras.sim.infrastructure.Infrastructure.*;
/** Synthetic static device presets; not appliance physics or measured ratings. */
public final class DeviceCatalog {
 private DeviceCatalog(){}
 public record Template(String category,String label,String prefix,Kind kind,double watts,double wh,String symbol,String description){}
 private static Template t(String c,String l,String p,Kind k,double w,String s){return new Template(c,l,p,k,w,w* (k==Kind.SOURCE?2:1),s,"Synthetic nominal rating; editable request or source budget.");}
 private static final List<Template> ITEMS=List.of(
 t("Sources","Solar PV","Solar_PV",Kind.SOURCE,200,"☀"),t("Sources","Grid DC","Grid_DC",Kind.SOURCE,1000,"⚡"),t("Sources","DC generator","Generator",Kind.SOURCE,500,"G"),
 t("Networking","Energy router","Router",Kind.ROUTER,0,"⇄"),t("Networking","Power switch (placeholder)","Switch",Kind.ROUTER,0,"SW"),
 t("Home appliances","Lighting","Lighting",Kind.LOAD,30,"L"),t("Home appliances","Refrigerator","Refrigerator",Kind.LOAD,60,"FR"),t("Home appliances","Computer","Computer",Kind.LOAD,80,"PC"),t("Home appliances","Air conditioner","HVAC",Kind.LOAD,250,"AC"),t("Home appliances","Washing machine","Washer",Kind.LOAD,300,"WM"),t("Home appliances","EV charging load","EV",Kind.LOAD,400,"EV"),
 t("Campus appliances","Lecture building","Lecture",Kind.LOAD,600,"LB"),t("Campus appliances","Laboratory","Laboratory",Kind.LOAD,800,"LAB"),t("Campus appliances","Server rack","Server",Kind.LOAD,500,"SR"),t("Campus appliances","Office","Office",Kind.LOAD,300,"OF"),
 t("Industrial appliances","Motor","Motor",Kind.LOAD,1000,"M"),t("Industrial appliances","Ventilation","Fan",Kind.LOAD,200,"F"),t("Industrial appliances","Machine","Machine",Kind.LOAD,700,"MC"));
 public static List<Template> templates(){return ITEMS;}
 public static List<String> categories(){return ITEMS.stream().map(Template::category).distinct().toList();}
 public static String symbol(String id,Kind kind){return ITEMS.stream().filter(t->t.kind()==kind&&(id.equals(t.prefix())||id.startsWith(t.prefix()+"_"))).findFirst().map(Template::symbol).orElse(switch(kind){case SOURCE->"⚡";case ROUTER->"⇄";case LOAD->"⌂";});}
 public record Scenario(Design design,String source,String load,double wh,double watts){}
 public static Scenario scenario(String key){return switch(key){
 case "alternative"->new Scenario(Design.figure5(),"S","D",10,10);
 case "home"->new Scenario(DeliveryPreview.home(),"Solar_PV","Computer",80,80);
 case "direct"->new Scenario(Design.empty().add(new Device("Grid_DC",Kind.SOURCE,100,200)).add(new Device("Lighting",Kind.LOAD,550,200)).budget("Grid_DC",new Design.Budget(100,100)).connect("e1","Grid_DC","Lighting",.98,100),"Grid_DC","Lighting",30,30);
 case "campus"->complex("Campus",List.of("Lecture","Laboratory","Server","Office"),600);
 case "industrial"->complex("Industrial",List.of("Motor","Fan","Machine"),1000);
 default->throw new IllegalArgumentException("Unknown scenario");};}
 private static Scenario complex(String name,List<String> loads,double demand){var d=Design.empty().add(new Device("Grid_DC",Kind.SOURCE,90,130)).add(new Device("Solar_PV",Kind.SOURCE,90,360)).add(new Device(name+"_Router",Kind.ROUTER,380,240)).budget("Grid_DC",new Design.Budget(3000,6000)).budget("Solar_PV",new Design.Budget(1500,3000)).connect("grid","Grid_DC",name+"_Router",.98,3000).connect("solar","Solar_PV",name+"_Router",.98,1500);int i=0;for(var id:loads){d=d.add(new Device(id,Kind.LOAD,680,80+120*i)).connect("out"+(++i),name+"_Router",id,.98,1500);}return new Scenario(d,"Grid_DC",loads.getFirst(),demand,demand);}
}
