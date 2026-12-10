/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.util.*;
import java.io.*;
import java.nio.file.*;
import org.jyapras.sim.topology.*;
import static org.jyapras.sim.electrical.Electrical.*;
/** Single selected pair per switch; unconfigured switches fail closed. */
public final class SwitchControl {
 private SwitchControl(){}
 public record Profile(double watts,boolean enabled){public Profile{Electrical.pos(watts);}}
 public record Project(Network network, Map<String,ConcurrentDelivery.Pair> pairs,Map<String,Profile> profiles){
  public Project(Network network,Map<String,ConcurrentDelivery.Pair> pairs){this(network,pairs,Map.of());}
  public Project{network.validate();validate(network,pairs);pairs=Map.copyOf(pairs);profiles=Map.copyOf(profiles);for(var e:profiles.entrySet()){var d=network.devices().get(e.getKey());if(d==null||source(d.type())||transit(d.type()))throw new IllegalArgumentException("Invalid appliance profile: "+e.getKey());}}
 }
 public static void validate(Network n,Map<String,ConcurrentDelivery.Pair> pairs){for(var e:pairs.entrySet()){var d=n.devices().get(e.getKey());var p=e.getValue();if(d==null||d.type()!=Type.SWITCH||p.in()<1||p.in()>d.inputs()||p.out()<1||p.out()>d.outputs())throw new IllegalArgumentException("Invalid switch configuration: "+e.getKey());}}
 public static boolean permitted(Network n,Cable c,Map<String,ConcurrentDelivery.Pair> pairs){var a=n.device(c.from());var b=n.device(c.to());var x=pairs.get(a.id());var y=pairs.get(b.id());return (a.type()!=Type.SWITCH||x!=null&&x.out()==c.out())&&(b.type()!=Type.SWITCH||y!=null&&y.in()==c.in());}
 public static Network filtered(Network n,Map<String,ConcurrentDelivery.Pair> pairs){validate(n,pairs);var f=new Network();n.devices().values().forEach(f::add);for(var c:n.cables().values())if(permitted(n,c,pairs))f.connect(c);return f;}
 public static Design project(Network n,Map<String,ConcurrentDelivery.Pair> pairs,double hours){var d=GraphBridge.project(filtered(n,pairs),hours);for(var c:n.cables().values())if(!d.graph().links().containsKey(c.id()))d=d.connect(c.id(),c.from(),c.to(),1,0);return d;}
 public static GraphBridge.Comparison compare(Network n,Map<String,ConcurrentDelivery.Pair> pairs,String s,String t,double watts,double hours){return GraphBridge.compare(filtered(n,pairs),s,t,watts,hours);}
 public static Map<String,Set<ReservationLedger.Pair>> graphPairs(Network n,Map<String,ConcurrentDelivery.Pair> pairs){validate(n,pairs);var m=new HashMap<String,Set<ReservationLedger.Pair>>();for(var d:n.devices().values())if(d.type()==Type.SWITCH){var p=pairs.get(d.id());var set=new HashSet<ReservationLedger.Pair>();if(p!=null)for(var a:n.cables().values())if(a.to().equals(d.id())&&a.in()==p.in())for(var b:n.cables().values())if(b.from().equals(d.id())&&b.out()==p.out())set.add(new ReservationLedger.Pair(a.id(),b.id()));m.put(d.id(),Set.copyOf(set));}return Map.copyOf(m);}
 public static ReservationLedger ledger(Network n,Map<String,ConcurrentDelivery.Pair> pairs,double slotHours,int slots){if(slots<1||slots>10000)throw new IllegalArgumentException("Slots must be 1..10000");return new ReservationLedger(project(n,pairs,slotHours*slots),slotHours,graphPairs(n,pairs));}
 public static void save(Path p,Network n,Map<String,ConcurrentDelivery.Pair> pairs)throws IOException{save(p,n,pairs,Map.of());}
 public static void save(Path p,Network n,Map<String,ConcurrentDelivery.Pair> pairs,Map<String,Profile> profiles)throws IOException{new Project(n,pairs,profiles);Path a=p.toAbsolutePath(),tmp=Files.createTempFile(a.getParent(),".switch-",".tmp");try{n.save(tmp);var rows=new ArrayList<>(Files.readAllLines(tmp));rows.set(0,profiles.isEmpty()?"JYAPRAS-ELECTRICAL\t2":"JYAPRAS-ELECTRICAL\t3");for(var e:new TreeMap<>(pairs).entrySet())rows.add("S\t"+e.getKey()+"\t"+e.getValue().in()+"\t"+e.getValue().out());for(var e:new TreeMap<>(profiles).entrySet())rows.add("P\t"+e.getKey()+"\t"+e.getValue().watts()+"\t"+e.getValue().enabled());Files.write(tmp,rows);try{Files.move(tmp,a,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException ex){Files.move(tmp,a,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}}
 public static Project open(Path p)throws IOException{if(Files.size(p)>2_000_000)throw new IOException("File too large");var rows=Files.readAllLines(p);if(rows.isEmpty())throw new IOException("Empty project");if(rows.getFirst().equals("JYAPRAS-ELECTRICAL\t1"))return new Project(Network.open(p),Map.of());boolean v3=rows.getFirst().equals("JYAPRAS-ELECTRICAL\t3");if(!v3&&!rows.getFirst().equals("JYAPRAS-ELECTRICAL\t2"))throw new IOException("Unsupported format");var legacy=new ArrayList<String>();legacy.add("JYAPRAS-ELECTRICAL\t1");var pairs=new HashMap<String,ConcurrentDelivery.Pair>();var profiles=new HashMap<String,Profile>();Path tmp=Files.createTempFile("jyapras-read-",".tmp");try{for(var line:rows.subList(1,rows.size())){if(line.startsWith("S\t")){var a=line.split("\t",-1);if(a.length!=4||pairs.putIfAbsent(a[1],new ConcurrentDelivery.Pair(Integer.parseInt(a[2]),Integer.parseInt(a[3])))!=null)throw new IllegalArgumentException("Invalid or duplicate switch record");}else if(v3&&line.startsWith("P\t")){var a=line.split("\t",-1);if(a.length!=4||!Set.of("true","false").contains(a[3])||profiles.putIfAbsent(a[1],new Profile(Double.parseDouble(a[2]),Boolean.parseBoolean(a[3])))!=null)throw new IllegalArgumentException("Invalid or duplicate appliance profile");}else legacy.add(line);}Files.write(tmp,legacy);return new Project(Network.open(tmp),pairs,profiles);}catch(RuntimeException ex){throw new IOException("Invalid switch project",ex);}finally{Files.deleteIfExists(tmp);}}
}
