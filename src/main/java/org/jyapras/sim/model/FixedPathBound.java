/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.model;
import org.jyapras.sim.infrastructure.Infrastructure;
import java.util.function.*;
/** Pure fixed-path bound (14)-(15), no reservation or physical execution. */
public final class FixedPathBound {
    private FixedPathBound(){}
    @FunctionalInterface public interface LinkResidual { double watts(String linkId,int slot); }
    public static double deliverableWh(EnergyPath path, EnergyRequest r,double slotHours,double sourceResidualWh,IntToDoubleFunction sourceResidualW,LinkResidual linkResidual,IntPredicate compatible){
        Infrastructure.positive(slotHours);Infrastructure.nonnegative(sourceResidualWh);
        if(!r.destination().equals(path.destination())||!r.eligibleSources().contains(path.source()))throw new IllegalArgumentException("Ineligible path");
        double total=0;
        for(long t=r.firstSlot();t<=r.lastSlot();t++){
            int slot=(int)t;double s=sourceResidualW.applyAsDouble(slot);Infrastructure.nonnegative(s);
            double m=Math.min(r.maxPowerW(),path.efficiency()*s);
            for(int j=0;j<path.links().size();j++){
                var l=path.links().get(j);double w=linkResidual.watts(l.id(),slot);Infrastructure.nonnegative(w);if(w>l.capacityW())throw new IllegalArgumentException("Residual exceeds link capacity");m=Math.min(m,path.suffixEfficiency(j)*w);
            }
            if(compatible.test(slot)) total+=slotHours*m;
            Infrastructure.finite(total);
        }
        return Math.min(total,path.efficiency()*sourceResidualWh);
    }
}
