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
import org.jyapras.sim.infrastructure.Infrastructure.*;

/** Small graph exhaustive simple-path enumeration, fail explicitly at search limits. */
public final class PathAnalysis {
    private PathAnalysis(){}
    public record Candidate(List<String> links,String source,double efficiency,double boundWh,boolean feasible) {public Candidate{links=List.copyOf(links);}}
    public static List<Candidate> analyze(Design design,EnergyRequest request,double hours,int k){
        if(k<1||k>10000)throw new IllegalArgumentException("K must be 1..10000");positive(hours);
        if((long)request.lastSlot()-request.firstSlot()+1>10000)throw new IllegalArgumentException("Maximum 10000 slots");
        if(design.graph().devices().size()>200)throw new IllegalArgumentException("Maximum 200 devices for exhaustive analysis");
        if(design.graph().device(request.destination()).kind()!=Kind.LOAD)throw new IllegalArgumentException("Destination must be a load");
        var outgoing=new HashMap<String,List<Link>>();for(var l:design.graph().links().values())outgoing.computeIfAbsent(design.from(l),x->new ArrayList<>()).add(l);
        var paths=new ArrayList<EnergyPath>();int[] visits={0};
        for(String s:new TreeSet<>(request.eligibleSources())){if(!design.sources().containsKey(s))throw new IllegalArgumentException("Not a source: "+s);walk(design,s,request.destination(),outgoing,new HashSet<>(Set.of(s)),new ArrayList<>(),paths,visits);}
        paths.sort(Comparator.comparingDouble(EnergyPath::efficiency).reversed().thenComparing(p->p.links().stream().map(Link::id).toList().toString()));
        var result=new ArrayList<Candidate>();for(var p:paths.subList(0,Math.min(k,paths.size()))){var b=design.sources().get(p.source());double bound=FixedPathBound.deliverableWh(p,request,hours,b.energyWh(),t->b.powerW(),(id,t)->design.graph().link(id).capacityW(),t->true);result.add(new Candidate(p.links().stream().map(Link::id).toList(),p.source(),p.efficiency(),bound,bound>=request.energyWh()-1e-8));}return List.copyOf(result);
    }
    private static void walk(Design d,String at,String target,Map<String,List<Link>> outgoing,Set<String> seen,List<String> links,List<EnergyPath> result,int[] visits){
        if(++visits[0]>100000||result.size()>=10000)throw new IllegalArgumentException("Exhaustive search limit exceeded; reduce topology");
        if(at.equals(target)){result.add(new EnergyPath(d.graph(),links));return;}
        for(var e:outgoing.getOrDefault(at,List.of())){String next=d.to(e);if(seen.add(next)){links.add(e.id());walk(d,next,target,outgoing,seen,links,result,visits);links.removeLast();seen.remove(next);}}
    }
    private static void positive(double x){org.jyapras.sim.infrastructure.Infrastructure.positive(x);}
}
