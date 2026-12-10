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
import static org.jyapras.sim.infrastructure.Infrastructure.*;
/** Single-request, empty-ledger modeled schedule. No reservation or hardware actuation. */
public final class DeliveryPreview {
    private DeliveryPreview() {}
    public record Flow(String link,double inputW,double outputW) {}
    public record Slot(int index,double destinationW,double sourceWh,double deliveredWh,List<Flow> flows) { public Slot {flows=List.copyOf(flows);} }
    public record Result(List<PathAnalysis.Candidate> candidates,Optional<PathAnalysis.Candidate> chosen,List<Slot> slots,double sourceWh,double deliveredWh) {
        public Result {candidates=List.copyOf(candidates);slots=List.copyOf(slots);}
        public double lossWh(){return sourceWh-deliveredWh;}
    }
    public static Result evaluate(Design d,EnergyRequest r,double hours,int k){
        var candidates=PathAnalysis.analyze(d,r,hours,k);
        var chosen=candidates.stream().filter(c->c.boundWh()>=r.energyWh()).findFirst();
        if(chosen.isEmpty())return new Result(candidates,chosen,List.of(),0,0);
        var path=new EnergyPath(d.graph(),chosen.get().links());var budget=d.sources().get(path.source());
        double max=Math.min(r.maxPowerW(),path.efficiency()*budget.powerW());
        for(int j=0;j<path.links().size();j++)max=Math.min(max,path.suffixEfficiency(j)*path.links().get(j).capacityW());
        double remaining=r.energyWh(), source=0,delivered=0;var slots=new ArrayList<Slot>();
        for(long t=r.firstSlot();t<=r.lastSlot();t++){
            double q=Math.min(max,Math.min(remaining/hours,Math.max(0,budget.energyWh()-source)*path.efficiency()/hours));
            var flows=new ArrayList<Flow>();for(int j=0;j<path.links().size();j++){var l=path.links().get(j);double in=path.inputW(j,q);flows.add(new Flow(l.id(),in,in*l.efficiency()));}
            double e=q*hours,s=path.inputW(0,q)*hours;source+=s;delivered+=e;remaining=Math.max(0,remaining-e);slots.add(new Slot((int)t,q,s,e,flows));
        }
        if(remaining>1e-8*Math.max(1,r.energyWh()))throw new IllegalStateException("Schedule does not fulfill request");
        return new Result(candidates,chosen,slots,source,delivered);
    }
    public static Design home(){return Design.empty().add(new Device("Solar_PV",Kind.SOURCE,100,130)).add(new Device("Grid_DC",Kind.SOURCE,100,360)).add(new Device("Energy_Router",Kind.ROUTER,390,245)).add(new Device("Lighting",Kind.LOAD,680,100)).add(new Device("Computer",Kind.LOAD,680,245)).add(new Device("EV_Load",Kind.LOAD,680,390)).budget("Solar_PV",new Design.Budget(200,400)).budget("Grid_DC",new Design.Budget(500,1000)).connect("solar","Solar_PV","Energy_Router",.98,200).connect("grid","Grid_DC","Energy_Router",.98,500).connect("light","Energy_Router","Lighting",.98,100).connect("computer","Energy_Router","Computer",.98,100).connect("ev","Energy_Router","EV_Load",.98,200);}
    public static Design rename(Design d,String old,String id){identifier(id);if(old.equals(id))return d;d.graph().device(old);var devices=d.graph().devices().values().stream().map(v->v.id().equals(old)?new Device(id,v.kind(),v.x(),v.y()):v).toList();var ports=d.graph().ports().values().stream().map(p->p.deviceId().equals(old)?new Port(p.id(),id,p.direction()):p).toList();var b=new HashMap<>(d.sources());if(b.containsKey(old))b.put(id,b.remove(old));return new Design(new org.jyapras.sim.infrastructure.Infrastructure(devices,ports,d.graph().links().values()),b);}
}
