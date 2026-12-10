/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.infrastructure;

import java.util.*;

/** Immutable, GUI-independent infrastructure snapshot. Coordinates are presentation data. */
public final class Infrastructure {
    public enum Kind { SOURCE, ROUTER, LOAD }
    public enum Direction { INPUT, OUTPUT }
    public record Device(String id, Kind kind, double x, double y) {
        public Device { identifier(id); Objects.requireNonNull(kind); finite(x); finite(y); }
    }
    public record Port(String id, String deviceId, Direction direction) {
        public Port { identifier(id); identifier(deviceId); Objects.requireNonNull(direction); }
    }
    public record Link(String id, String fromPort, String toPort, double efficiency, double capacityW) {
        public Link { identifier(id); identifier(fromPort); identifier(toPort); positive(efficiency); if (efficiency > 1) throw new IllegalArgumentException("Efficiency > 1"); nonnegative(capacityW); }
    }
    private final Map<String,Device> devices;
    private final Map<String,Port> ports;
    private final Map<String,Link> links;
    public Infrastructure(Collection<Device> devices, Collection<Port> ports, Collection<Link> links) {
        this.devices = index(devices, Device::id); this.ports = index(ports, Port::id); this.links = index(links, Link::id);
        for (Port p : this.ports.values()) {
            Device d = device(p.deviceId());
            if ((d.kind()==Kind.SOURCE && p.direction()!=Direction.OUTPUT) || (d.kind()==Kind.LOAD && p.direction()!=Direction.INPUT)) throw new IllegalArgumentException("Invalid port role: "+p.id());
        }
        Set<String> used = new HashSet<>();
        for (Link l : this.links.values()) {
            Port a=port(l.fromPort()), b=port(l.toPort());
            if(a.direction()!=Direction.OUTPUT || b.direction()!=Direction.INPUT || a.deviceId().equals(b.deviceId())) throw new IllegalArgumentException("Invalid directed link: "+l.id());
            if(!used.add(a.id()) || !used.add(b.id())) throw new IllegalArgumentException("Port already connected; use distinct regulated ports");
        }
    }
    private static <T> Map<String,T> index(Collection<T> values, java.util.function.Function<T,String> key) {
        Map<String,T> m=new TreeMap<>(); for(T v:values) if(m.putIfAbsent(key.apply(v),v)!=null) throw new IllegalArgumentException("Duplicate ID: "+key.apply(v)); return Collections.unmodifiableMap(m);
    }
    private static <T> T required(Map<String,T> m,String id) { T v=m.get(id); if(v==null) throw new IllegalArgumentException("Unknown ID: "+id); return v; }
    public Map<String,Device> devices(){return devices;} public Map<String,Port> ports(){return ports;} public Map<String,Link> links(){return links;}
    public Device device(String id){return required(devices,id);} public Port port(String id){return required(ports,id);} public Link link(String id){return required(links,id);}
    public static void identifier(String s){if(s==null||!s.matches("[A-Za-z0-9][A-Za-z0-9_.-]{0,127}")) throw new IllegalArgumentException("Invalid identifier");}
    public static void finite(double v){if(!Double.isFinite(v)) throw new IllegalArgumentException("Nonfinite number");}
    public static void nonnegative(double v){finite(v);if(v<0)throw new IllegalArgumentException("Negative value");}
    public static void positive(double v){finite(v);if(v<=0)throw new IllegalArgumentException("Nonpositive value");}
}
