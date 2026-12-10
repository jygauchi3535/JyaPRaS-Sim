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
import static org.jyapras.sim.infrastructure.Infrastructure.identifier;

/** Independent regulated DC service model. Each output has a regulated voltage;
 * no shared-bus circuit solving, thermal certification or concurrent reservations. */
public final class Electrical {
 public enum Type { SOLAR, GRID, GENERATOR, CORE_ROUTER, EDGE_ROUTER, SWITCH, ERO, LIGHT, COMPUTER, FRIDGE, HVAC, EV, CAMPUS, SERVER, MOTOR }
 public enum Material { COPPER(0.01724), ALUMINUM(0.0282); final double rho; Material(double r){rho=r;} }
 public static final Map<String,Double> GAUGES=Map.of("22 AWG",.326,"18 AWG",.823,"14 AWG",2.08,"10 AWG",5.26,"6 AWG",13.3,"2.0 mm2",2.0,"5.5 mm2",5.5);
 public static boolean source(Type t){return t==Type.SOLAR||t==Type.GRID||t==Type.GENERATOR;}
 public static boolean transit(Type t){return t==Type.CORE_ROUTER||t==Type.EDGE_ROUTER||t==Type.SWITCH||t==Type.ERO;}
 static void pos(double x){if(!Double.isFinite(x)||x<=0)throw new IllegalArgumentException("Expected positive finite value");}
 public record Device(String id,Type type,double x,double y,double volts,double amps,double watts,boolean enabled){
  public Device{identifier(id);Objects.requireNonNull(type);if(!Double.isFinite(x)||!Double.isFinite(y))throw new IllegalArgumentException("Invalid coordinates");pos(volts);pos(amps);pos(watts);pos(volts*amps);}
  public int inputs(){return source(type)?0:transit(type)&&type!=Type.ERO?4:1;}
  public int outputs(){return source(type)?4:transit(type)?(type==Type.ERO?1:4):0;}
 }
 public record Cable(String id,String from,int out,String to,int in,String gauge,double area,Material material,double length,double amps,double minReceive){
  public Cable{identifier(id);identifier(from);identifier(to);Objects.requireNonNull(material);Objects.requireNonNull(gauge);if(!gauge.equals("Custom")&&!Objects.equals(GAUGES.get(gauge),area))throw new IllegalArgumentException("Gauge/area mismatch");pos(area);pos(length);pos(amps);pos(minReceive);pos(2*material.rho*length/area);}
  public double resistance(){return 2*material.rho*length/area;}
 }
 public record Reading(double input,double current,double drop,double receivedVolts,double output,double loss){}
 public static Reading measure(Cable c,double volts,double input){pos(volts);if(!Double.isFinite(input)||input<0)throw new IllegalArgumentException("Invalid power");double i=input/volts,drop=i*c.resistance(),loss=i*drop;if(i>c.amps+1e-9||drop>=volts||volts-drop<c.minReceive-1e-9)throw new IllegalArgumentException("Cable current or receiver voltage limit");return new Reading(input,i,drop,volts-drop,input-loss,loss);}
 public static final class Network {
  private final Map<String,Device> devices=new LinkedHashMap<>();private final Map<String,Cable> cables=new LinkedHashMap<>();
  public Map<String,Device> devices(){return Collections.unmodifiableMap(devices);}public Map<String,Cable> cables(){return Collections.unmodifiableMap(cables);}
  public Device device(String id){return Objects.requireNonNull(devices.get(id),"Unknown device: "+id);}
  public void add(Device d){if(devices.putIfAbsent(d.id,d)!=null)throw new IllegalArgumentException("Duplicate device");}
  public void update(Device d){var old=device(d.id);devices.put(d.id,d);try{validate();}catch(RuntimeException e){devices.put(old.id,old);throw e;}}
  public void connect(Cable c){if(cables.containsKey(c.id))throw new IllegalArgumentException("Duplicate cable");cables.put(c.id,c);try{validate();}catch(RuntimeException e){cables.remove(c.id);throw e;}}
  public void updateCable(Cable c){var old=Objects.requireNonNull(cables.get(c.id));cables.remove(c.id);try{connect(c);}catch(RuntimeException e){cables.put(old.id,old);throw e;}}
  public void removeCable(String id){cables.remove(id);}public void removeDevice(String id){cables.values().removeIf(c->c.from.equals(id)||c.to.equals(id));devices.remove(id);}
  public void validate(){var used=new HashSet<String>();for(var c:cables.values()){var a=device(c.from);var b=device(c.to);if(a.id.equals(b.id)||c.out<1||c.out>a.outputs()||c.in<1||c.in>b.inputs())throw new IllegalArgumentException("Invalid port direction/index");if(!used.add(a.id+":O"+c.out)||!used.add(b.id+":I"+c.in))throw new IllegalArgumentException("Port already connected");if(Math.abs(a.volts-b.volts)>1e-9||c.minReceive>a.volts||c.minReceive<b.volts*.9-1e-9)throw new IllegalArgumentException("Nominal voltage mismatch or receiver floor below 90% nominal");}}
  public void save(Path p)throws IOException{var rows=new ArrayList<String>();rows.add("JYAPRAS-ELECTRICAL\t1");for(var d:devices.values())rows.add(String.join("\t","D",d.id,d.type.name(),""+d.x,""+d.y,""+d.volts,""+d.amps,""+d.watts,""+d.enabled));for(var c:cables.values())rows.add(String.join("\t","C",c.id,c.from,""+c.out,c.to,""+c.in,c.gauge,""+c.area,c.material.name(),""+c.length,""+c.amps,""+c.minReceive));Path a=p.toAbsolutePath(),tmp=Files.createTempFile(a.getParent(),".jye-",".tmp");try{Files.write(tmp,rows);try{Files.move(tmp,a,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,a,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}}
  public static Network open(Path p)throws IOException{if(Files.size(p)>2_000_000)throw new IOException("File too large");var rows=Files.readAllLines(p);if(rows.isEmpty()||!rows.getFirst().equals("JYAPRAS-ELECTRICAL\t1"))throw new IOException("Unsupported format");var n=new Network();try{for(var line:rows.subList(1,rows.size())){var a=line.split("\t",-1);if(a[0].equals("D")&&a.length==9&&(a[8].equals("true")||a[8].equals("false")))n.add(new Device(a[1],Type.valueOf(a[2]),Double.parseDouble(a[3]),Double.parseDouble(a[4]),Double.parseDouble(a[5]),Double.parseDouble(a[6]),Double.parseDouble(a[7]),Boolean.parseBoolean(a[8])));else if(a[0].equals("C")&&a.length==12)n.connect(new Cable(a[1],a[2],Integer.parseInt(a[3]),a[4],Integer.parseInt(a[5]),a[6],Double.parseDouble(a[7]),Material.valueOf(a[8]),Double.parseDouble(a[9]),Double.parseDouble(a[10]),Double.parseDouble(a[11])));else throw new IllegalArgumentException("Invalid record");}return n;}catch(RuntimeException e){throw new IOException("Invalid electrical project",e);}}
 }
 public record Delivery(List<String> path,Map<String,Reading> readings,double supplied,double delivered,double loss){public Delivery{path=List.copyOf(path);readings=Map.copyOf(readings);}}
 /** Single unsplit path; backwards solve on the increasing branch of Pout(Pin).
  * Transit devices ideal regulated converters; their configured W/A limits apply on both sides. */
 public static Delivery route(Network n,String source,String target,double demand){pos(demand);if(!source(n.device(source).type)||source(n.device(target).type)||transit(n.device(target).type))throw new IllegalArgumentException("Choose source and appliance");var result=search(n,source,target,demand,new HashSet<>(),new ArrayList<>(),new int[]{0});if(result==null)throw new IllegalArgumentException("No feasible path within 10000 search states");return result;}
 private static Delivery search(Network n,String here,String target,double demand,Set<String> visited,List<Cable> path,int[] count){if(++count[0]>10000||path.size()>64||!n.device(here).enabled||!visited.add(here))return null;try{if(here.equals(target)){try{return evaluate(n,path,demand);}catch(IllegalArgumentException e){return null;}}for(var c:n.cables.values())if(c.from.equals(here)){path.add(c);var r=search(n,c.to,target,demand,visited,path,count);path.removeLast();if(r!=null)return r;}return null;}finally{visited.remove(here);}}
 private static Delivery evaluate(Network n,List<Cable> path,double demand){var readings=new LinkedHashMap<String,Reading>();double need=demand;for(int j=path.size()-1;j>=0;j--){var c=path.get(j);var a=n.device(c.from);var b=n.device(c.to);if(need>b.watts+1e-8)throw new IllegalArgumentException("Receiver power limit");double v=a.volts,r=c.resistance(),disc=v*v-4*r*need;if(disc<0)throw new IllegalArgumentException("No resistive solution");double i=2*need/(v+Math.sqrt(disc));double input=i*v;var m=measure(c,v,input);if(i>a.amps+1e-9||i>b.amps+1e-9||input>a.watts+1e-8)throw new IllegalArgumentException("Device limit");readings.put(c.id,m);need=input;}return new Delivery(path.stream().map(Cable::id).toList(),readings,need,demand,need-demand);}
 public static Network home(){var n=new Network();n.add(new Device("Solar",Type.SOLAR,100,110,48,10,200,true));n.add(new Device("Grid",Type.GRID,100,350,48,15,500,true));n.add(new Device("Core",Type.CORE_ROUTER,330,230,48,15,500,true));n.add(new Device("Outlet",Type.ERO,560,230,48,5,200,true));n.add(new Device("Computer",Type.COMPUTER,790,230,48,5,80,true));n.connect(new Cable("solar","Solar",1,"Core",1,"14 AWG",2.08,Material.COPPER,10,5,43.2));n.connect(new Cable("grid","Grid",1,"Core",2,"10 AWG",5.26,Material.COPPER,10,10,43.2));n.connect(new Cable("branch","Core",1,"Outlet",1,"18 AWG",.823,Material.COPPER,5,5,43.2));n.connect(new Cable("appliance","Outlet",1,"Computer",1,"22 AWG",.326,Material.COPPER,2,3,43.2));return n;}
}
