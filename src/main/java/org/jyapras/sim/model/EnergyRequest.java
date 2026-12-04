package org.jyapras.sim.model;
import java.util.*;
import org.jyapras.sim.infrastructure.Infrastructure;
/** ETL request descriptor, inclusive zero-based slot window. */
public record EnergyRequest(String id,String destination,Set<String> eligibleSources,double energyWh,int firstSlot,int lastSlot,double maxPowerW) {
    public EnergyRequest { Infrastructure.identifier(id); Infrastructure.identifier(destination); eligibleSources=Set.copyOf(eligibleSources); if(eligibleSources.isEmpty())throw new IllegalArgumentException("No eligible sources");eligibleSources.forEach(Infrastructure::identifier); Infrastructure.positive(energyWh); Infrastructure.positive(maxPowerW); if(firstSlot<0||lastSlot<firstSlot)throw new IllegalArgumentException("Invalid slot window"); }
}
