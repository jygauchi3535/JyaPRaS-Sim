/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.topology;

import org.jyapras.sim.infrastructure.Infrastructure;
import static org.jyapras.sim.infrastructure.Infrastructure.*;
import org.jyapras.sim.model.*;
import java.util.*;
import java.nio.file.*;
import java.io.*;

/** Immutable editor document; all topology edits pass through SIM-M01 validation. */
public record Design(Infrastructure graph, Map<String,Budget> sources) {
    public record Budget(double powerW,double energyWh) {
        public Budget { nonnegative(powerW); nonnegative(energyWh); }
    }
    public Design {
        Objects.requireNonNull(graph); sources=Map.copyOf(sources);
        var expected=new HashSet<String>();
        for(var d:graph.devices().values()) if(d.kind()==Kind.SOURCE) expected.add(d.id());
        if(!expected.equals(sources.keySet())) throw new IllegalArgumentException("Source budgets must match sources");
    }
    public static Design empty(){return new Design(new Infrastructure(List.of(),List.of(),List.of()),Map.of());}
    public Design add(Device d){var ds=new ArrayList<>(graph.devices().values());ds.add(d);var b=new HashMap<>(sources);if(d.kind()==Kind.SOURCE)b.put(d.id(),new Budget(12,12));return new Design(new Infrastructure(ds,graph.ports().values(),graph.links().values()),b);}
    public Design move(String id,double x,double y){var old=graph.device(id);var ds=new ArrayList<>(graph.devices().values());ds.remove(old);ds.add(new Device(id,old.kind(),x,y));return new Design(new Infrastructure(ds,graph.ports().values(),graph.links().values()),sources);}
    public Design budget(String id,Budget budget){if(!sources.containsKey(id))throw new IllegalArgumentException("Not a source");var b=new HashMap<>(sources);b.put(id,budget);return new Design(graph,b);}
    public Design connect(String id,String from,String to,double eta,double watts){
        graph.device(from);graph.device(to);var ps=new ArrayList<>(graph.ports().values());var ls=new ArrayList<>(graph.links().values());
        ps.add(new Port(id+".out",from,Direction.OUTPUT));ps.add(new Port(id+".in",to,Direction.INPUT));ls.add(new Link(id,id+".out",id+".in",eta,watts));
        return new Design(new Infrastructure(graph.devices().values(),ps,ls),sources);
    }
    public Design linkSettings(String id,double eta,double watts){var old=graph.link(id);var ls=new ArrayList<>(graph.links().values());ls.remove(old);ls.add(new Link(id,old.fromPort(),old.toPort(),eta,watts));return new Design(new Infrastructure(graph.devices().values(),graph.ports().values(),ls),sources);}
    public Design deleteLink(String id){var old=graph.link(id);var ls=new ArrayList<>(graph.links().values());ls.remove(old);var ps=new ArrayList<>(graph.ports().values());ps.removeIf(p->p.id().equals(old.fromPort())||p.id().equals(old.toPort()));return new Design(new Infrastructure(graph.devices().values(),ps,ls),sources);}
    public Design deleteDevice(String id){graph.device(id);Design d=this;for(var l:graph.links().values())if(from(l).equals(id)||to(l).equals(id))d=d.deleteLink(l.id());var ds=new ArrayList<>(d.graph.devices().values());ds.removeIf(v->v.id().equals(id));var ps=new ArrayList<>(d.graph.ports().values());ps.removeIf(p->p.deviceId().equals(id));var b=new HashMap<>(d.sources);b.remove(id);return new Design(new Infrastructure(ds,ps,d.graph.links().values()),b);}
    public String from(Link l){return graph.port(l.fromPort()).deviceId();}
    public String to(Link l){return graph.port(l.toPort()).deviceId();}
    public static Design figure5(){return empty().add(new Device("S",Kind.SOURCE,90,240)).add(new Device("A",Kind.ROUTER,340,110)).add(new Device("B",Kind.ROUTER,340,370)).add(new Device("D",Kind.LOAD,600,240)).connect("a1","S","A",.98,8).connect("a2","A","D",.95,12).connect("b1","S","B",.96,12).connect("b2","B","D",.96,12);}
    /** Versioned tab-separated format; no Java serialization or executable content. */
    public void save(Path target) throws IOException {
        var rows=new ArrayList<String>();rows.add("JYAPRAS-DESIGN\t1");
        for(var d:graph.devices().values())rows.add(String.join("\t","DEVICE",d.id(),d.kind().name(),Double.toString(d.x()),Double.toString(d.y())));
        for(var e:new TreeMap<>(sources).entrySet())rows.add(String.join("\t","BUDGET",e.getKey(),Double.toString(e.getValue().powerW()),Double.toString(e.getValue().energyWh())));
        for(var p:graph.ports().values())rows.add(String.join("\t","PORT",p.id(),p.deviceId(),p.direction().name()));
        for(var l:graph.links().values())rows.add(String.join("\t","LINK",l.id(),l.fromPort(),l.toPort(),Double.toString(l.efficiency()),Double.toString(l.capacityW())));
        Path absolute=target.toAbsolutePath();Path temp=Files.createTempFile(absolute.getParent(),".jyapras-",".tmp");
        try{Files.write(temp,rows);try{Files.move(temp,absolute,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,absolute,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(temp);}
    }
    public static Design open(Path p)throws IOException{
        if(Files.size(p)>2_000_000)throw new IOException("Design exceeds 2 MB limit");var rows=Files.readAllLines(p);if(rows.isEmpty()||!rows.getFirst().equals("JYAPRAS-DESIGN\t1"))throw new IOException("Unsupported design format");
        var ds=new ArrayList<Device>();var ps=new ArrayList<Port>();var ls=new ArrayList<Link>();var b=new HashMap<String,Budget>();
        try{for(int i=1;i<rows.size();i++){var a=rows.get(i).split("\t",-1);switch(a[0]){
            case "DEVICE"->{length(a,5);ds.add(new Device(a[1],Kind.valueOf(a[2]),Double.parseDouble(a[3]),Double.parseDouble(a[4])));}
            case "BUDGET"->{length(a,4);if(b.putIfAbsent(a[1],new Budget(Double.parseDouble(a[2]),Double.parseDouble(a[3])))!=null)throw new IllegalArgumentException("Duplicate budget");}
            case "PORT"->{length(a,4);ps.add(new Port(a[1],a[2],Direction.valueOf(a[3])));}
            case "LINK"->{length(a,6);ls.add(new Link(a[1],a[2],a[3],Double.parseDouble(a[4]),Double.parseDouble(a[5])));}
            default->throw new IllegalArgumentException("Unknown record");}}
            return new Design(new Infrastructure(ds,ps,ls),b);
        }catch(RuntimeException e){throw new IOException("Invalid design: "+e.getMessage(),e);}
    }
    private static void length(String[] a,int n){if(a.length!=n)throw new IllegalArgumentException("Invalid field count");}
}
