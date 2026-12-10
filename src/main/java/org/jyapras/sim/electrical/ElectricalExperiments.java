/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.util.*;
import java.nio.file.*;
import java.io.*;
import java.time.Instant;
import java.security.MessageDigest;
import static org.jyapras.sim.electrical.Electrical.*;
/** Snapshot-based regulated-DC experiments. No changes to the live network. */
public final class ElectricalExperiments {
 private ElectricalExperiments(){}
 public record Input(Network network,Map<String,ConcurrentDelivery.Pair> pairs,List<SharedDelivery.Request> requests){
  public Input{network=copy(network);pairs=Map.copyOf(pairs);requests=List.copyOf(requests);network.validate();SwitchControl.validate(network,pairs);if(requests.isEmpty())throw new IllegalArgumentException("Enable at least one appliance first");}}
 public record Trial(String name,Network network,List<SharedDelivery.Request> requests,boolean exclusive){}
 public record Row(String name,int grants,int requests,double requested,double supply,double delivered,double loss,double efficiency,double renewable,double current,double drop,double cableLoss,double receiving,double utilization){}
 public static Network copy(Network n){var c=new Network();n.devices().values().forEach(c::add);n.cables().values().forEach(c::connect);return c;}
 public static List<Trial> sweep(Input in,String parameter,String target,List<String> values){
  if(values.isEmpty()||values.size()>100)throw new IllegalArgumentException("Enter 1–100 sweep values");var trials=new ArrayList<Trial>();trials.add(new Trial("Baseline",copy(in.network),in.requests,false));
  for(String v:values){var n=new Network();var original=in.network;for(var d:original.devices().values()){if((parameter.equals("Source capacity")||parameter.equals("Router capacity"))&&d.id().equals(target)){if(parameter.equals("Source capacity")?!source(d.type()):!transit(d.type()))throw new IllegalArgumentException("Wrong target type");n.add(new Device(d.id(),d.type(),d.x(),d.y(),d.volts(),d.amps(),Double.parseDouble(v),d.enabled()));}else n.add(d);}
   boolean device=parameter.equals("Source capacity")||parameter.equals("Router capacity");if(device&&!n.devices().containsKey(target))throw new IllegalArgumentException("Unknown device");if(!device&&!original.cables().containsKey(target))throw new IllegalArgumentException("Unknown cable");
   for(var c:original.cables().values()){if(!device&&c.id().equals(target)){String g=c.gauge();double a=c.area(),l=c.length(),amps=c.amps(),floor=c.minReceive();switch(parameter){case "Cable gauge"->{g=v.endsWith(" AWG")?v:v+" AWG";a=Objects.requireNonNull(GAUGES.get(g),"Unsupported gauge: "+g);}case "Cable length"->l=Double.parseDouble(v);case "Cable current limit"->amps=Double.parseDouble(v);case "Receiving voltage floor"->floor=Double.parseDouble(v);default->throw new IllegalArgumentException("Unknown parameter");}n.connect(new Cable(c.id(),c.from(),c.out(),c.to(),c.in(),g,a,c.material(),l,amps,floor));}else n.connect(c);}
   trials.add(new Trial(v,n,in.requests,false));}return List.copyOf(trials);
 }
 /** Shared vs exclusive holds request order and explicitly assigned sources fixed. */
 public static List<Trial> ablation(Input in,List<SharedDelivery.Request> fixed){if(fixed.size()!=in.requests.size())throw new IllegalArgumentException("Request count changed");for(int i=0;i<fixed.size();i++){var a=fixed.get(i);var b=in.requests.get(i);if(a.source().isBlank()||!in.network.devices().containsKey(a.source())||!source(in.network.device(a.source()).type())||!a.id().equals(b.id())||!a.load().equals(b.load())||a.watts()!=b.watts())throw new IllegalArgumentException("Specify a valid fixed source for every unchanged request");}return List.of(new Trial("Shared",copy(in.network),List.copyOf(fixed),false),new Trial("Exclusive",copy(in.network),List.copyOf(fixed),true));}
 /** Compare two explicit source policies under identical shared-cable solver. */
 public static List<Trial> sourceComparison(Input in,List<SharedDelivery.Request> fixed){ablation(in,fixed);return List.of(new Trial("Renewable-first",copy(in.network),in.requests,false),new Trial("Fixed assignments",copy(in.network),List.copyOf(fixed),false));}
 static String csv(Object o){return "\""+o.toString().replace("\"","\"\"")+"\"";}
 static String num(double x){return Double.isNaN(x)?"":Double.toString(x);}
 public static Path run(Path root,Input input,List<Trial> trials,String mode,String target)throws Exception{
  Path dir=root.resolve("evidence/Optimization/SIM-M05-ANALYSIS/"+Instant.now().toString().replace(':','-')+"-"+UUID.randomUUID());Files.createDirectories(dir);
  try{SwitchControl.save(dir.resolve("baseline.jye"),input.network,input.pairs);Files.writeString(dir.resolve("method.txt"),"mode="+mode+"\ntarget="+target+"\nmodel=regulated DC static; greedy unsplit; no physical safety validation\njava="+System.getProperty("java.version")+"\n");
   var hashes=new ArrayList<String>(List.of("path,sha256"));for(String folder:List.of("src/main/java","studio/src/main/java","scripts")){Path base=root.resolve(folder);if(Files.isDirectory(base))try(var walk=Files.walk(base)){for(Path f:walk.filter(Files::isRegularFile).filter(f->f.toString().matches(".*\\.(java|py|ps1)$")).sorted().toList())hashes.add(csv(root.relativize(f).toString().replace('\\','/'))+","+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(f))));}}Files.write(dir.resolve("source-fingerprints.csv"),hashes);
   var summary=new ArrayList<String>(List.of("trial,grants,requests,requested_W,supply_W,delivered_W,loss_W,efficiency_pct,solar_delivered_pct,target_current_A,target_drop_V,target_loss_W,target_receiving_V,target_utilization_pct"));
   var reqs=new ArrayList<String>(List.of("trial,request,source_constraint,load,watts"));var decisions=new ArrayList<String>(List.of("trial,request,granted,source,path,reason"));var cables=new ArrayList<String>(List.of("trial,cable,input_W,output_W,current_A,drop_V,received_V,loss_W"));int index=0;
   for(var trial:trials){String name=trial.name;var n=trial.network;SwitchControl.save(dir.resolve(String.format(Locale.ROOT,"trial-%03d.jye",index++)),n,input.pairs);for(var r:trial.requests)reqs.add(String.join(",",csv(name),csv(r.id()),csv(r.source()),csv(r.load()),num(r.watts())));
    double supply,delivered,loss,solar=0;int grants=0;Map<String,Reading> readings;
    if(trial.exclusive){var p=ConcurrentDelivery.plan(n,trial.requests.stream().map(r->new ConcurrentDelivery.Request(r.id(),r.source(),r.load(),r.watts())).toList(),input.pairs);ExclusiveVerifier.verify(new Input(n,input.pairs,trial.requests),p);supply=p.supplied();delivered=p.delivered();loss=p.loss();readings=p.readings();for(var d:p.decisions()){if(d.granted()){grants++;if(n.device(d.request().source()).type()==Type.SOLAR)solar+=d.request().watts();}decisions.add(String.join(",",csv(name),csv(d.request().id()),""+d.granted(),csv(d.granted()?d.request().source():""),csv(d.granted()?String.join(";",d.delivery().path()):""),csv(d.reason())));}}
    else{var p=SharedDelivery.plan(n,trial.requests,input.pairs);IndependentVerifier.verify(new Input(n,input.pairs,trial.requests),p);supply=p.supplied();delivered=p.delivered();loss=p.loss();readings=p.readings();for(var d:p.decisions()){if(d.granted()){grants++;if(n.device(d.grant().source()).type()==Type.SOLAR)solar+=d.request().watts();}decisions.add(String.join(",",csv(name),csv(d.request().id()),""+d.granted(),csv(d.granted()?d.grant().source():""),csv(d.granted()?String.join(";",d.grant().path()):""),csv(d.reason())));}}
    double sumLoss=0;for(var e:new TreeMap<>(readings).entrySet()){var c=n.cables().get(e.getKey());var r=e.getValue();double v=n.device(c.from()).volts();check(r.input(),v*r.current());check(r.drop(),r.current()*c.resistance());check(r.loss(),r.current()*r.drop());check(r.output(),r.input()-r.loss());check(r.receivedVolts(),v-r.drop());if(r.current()>c.amps()+1e-8||r.receivedVolts()<c.minReceive()-1e-8)throw new IllegalStateException("Cable constraint violated: "+c.id());sumLoss+=r.loss();cables.add(String.join(",",csv(name),csv(c.id()),num(r.input()),num(r.output()),num(r.current()),num(r.drop()),num(r.receivedVolts()),num(r.loss())));}
    check(supply-delivered,loss);check(sumLoss,loss);var r=readings.get(target);double nan=Double.NaN;summary.add(String.join(",",csv(name),""+grants,""+trial.requests.size(),num(trial.requests.stream().mapToDouble(SharedDelivery.Request::watts).sum()),num(supply),num(delivered),num(loss),num(supply>0?100*delivered/supply:nan),num(delivered>0?100*solar/delivered:nan),num(r==null?nan:r.current()),num(r==null?nan:r.drop()),num(r==null?nan:r.loss()),num(r==null?nan:r.receivedVolts()),num(r==null?nan:100*r.current()/n.cables().get(target).amps())));}
   Files.write(dir.resolve("requests.csv"),reqs);Files.write(dir.resolve("decisions.csv"),decisions);Files.write(dir.resolve("cables.csv"),cables);Files.write(dir.resolve("summary.csv"),summary);Files.writeString(dir.resolve("SUCCESS.txt"),"PASS: "+trials.size()+" trials; independent granted-trace verification; not a rejected-request optimality oracle\n");return dir.resolve("summary.csv");
  }catch(Exception e){Files.writeString(dir.resolve("FAILURE.txt"),e.toString());throw e;}
 }
 static void check(double a,double b){if(!Double.isFinite(a)||!Double.isFinite(b)||Math.abs(a-b)>1e-7*Math.max(1,Math.max(Math.abs(a),Math.abs(b))))throw new IllegalStateException("Equation mismatch: "+a+" / "+b);}
}
