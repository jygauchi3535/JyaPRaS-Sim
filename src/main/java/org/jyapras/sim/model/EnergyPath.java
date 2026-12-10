/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.model;
import org.jyapras.sim.infrastructure.Infrastructure;
import java.util.*;
/** A simple source-to-load directed path; Eq. (6). */
public final class EnergyPath {
    private final List<Infrastructure.Link> links;
    private final double[] suffix;
    private final String source, destination;
    public EnergyPath(Infrastructure graph, List<String> ids) {
        if(ids.isEmpty())throw new IllegalArgumentException("Empty path");
        links=ids.stream().map(graph::link).toList(); suffix=new double[links.size()];
        source=graph.port(links.getFirst().fromPort()).deviceId();
        String node=source; Set<String> seen=new HashSet<>();seen.add(node);
        if(graph.device(node).kind()!=Infrastructure.Kind.SOURCE)throw new IllegalArgumentException("Path must start at source");
        for(int i=0;i<links.size();i++) {
            var l=links.get(i); if(!graph.port(l.fromPort()).deviceId().equals(node))throw new IllegalArgumentException("Disconnected path");
            node=graph.port(l.toPort()).deviceId(); if(!seen.add(node))throw new IllegalArgumentException("Cycle");
            if(i<links.size()-1 && graph.device(node).kind()!=Infrastructure.Kind.ROUTER)throw new IllegalArgumentException("Nonrouter transit");
        }
        destination=node; if(graph.device(node).kind()!=Infrastructure.Kind.LOAD)throw new IllegalArgumentException("Path must end at load");
        double g=1; for(int i=links.size()-1;i>=0;i--){g*=links.get(i).efficiency();Infrastructure.positive(g);suffix[i]=g;}
    }
    public List<Infrastructure.Link> links(){return links;} public String source(){return source;} public String destination(){return destination;}
    public double suffixEfficiency(int j){return suffix[j];} public double efficiency(){return suffix[0];}
    public double inputW(int j,double destinationW){Infrastructure.nonnegative(destinationW); double v=destinationW/suffix[j];Infrastructure.finite(v);return v;}
    public double lossW(double destinationW){return inputW(0,destinationW)-destinationW;}
}
