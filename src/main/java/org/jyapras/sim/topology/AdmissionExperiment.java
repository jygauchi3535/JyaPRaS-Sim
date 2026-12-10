/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.topology;
import java.util.*;import java.nio.file.*;import java.io.*;
import org.jyapras.sim.model.*;
import static org.jyapras.sim.infrastructure.Infrastructure.*;
/** Deterministic fixtures and exchange data for offline MILP. */
public final class AdmissionExperiment {
 record Fixture(String id,Design d,List<EnergyRequest> requests,Map<String,Set<ReservationLedger.Pair>> switches){}
 static Fixture pfp(String id,boolean direct,double bottleneck,boolean alternate){
  int[][] a={{50,20,45},{50,15,45},{50,15,90}};Design d=Design.empty();var rs=new ArrayList<EnergyRequest>();
  for(int i=0;i<3;i++){String s="S"+(i+1),l="D"+(i+1);d=d.add(new Device(s,Kind.SOURCE,0,i)).add(new Device(l,Kind.LOAD,2,i));double b=direct?Arrays.stream(a[i]).sum():new int[]{200,200,250}[i];d=d.budget(s,new Design.Budget(b,b));}
  if(!direct){for(String n:List.of("RA","RB","H"))d=d.add(new Device(n,Kind.ROUTER,1,1));for(int i=1;i<=3;i++){for(String n:List.of("RA","RB"))d=d.connect("S"+i+n,"S"+i,n,.98,alternate&&i==3&&n.equals("RA")?60:250);d=d.connect("HD"+i,"H","D"+i,.98,i==3?bottleneck:250);}for(String n:List.of("RA","RB"))d=d.connect(n+"H",n,"H",.98,250);}
  for(int i=0;i<3;i++)for(int j=0;j<3;j++){String s="S"+(i+1),l="D"+(j+1);if(direct)d=d.connect(s+l,s,l,1,a[i][j]);rs.add(new EnergyRequest(s+l,l,Set.of(s),a[i][j],0,1,a[i][j]));}return new Fixture(id,d,rs,Map.of());}
 static Fixture contention(){Design d=Design.empty();for(String n:List.of("S","R","D1","D2","D3"))d=d.add(new Device(n,n.equals("S")?Kind.SOURCE:n.equals("R")?Kind.ROUTER:Kind.LOAD,0,0));d=d.budget("S",new Design.Budget(100,100)).connect("SR","S","R",1,100);for(int i=1;i<=3;i++)d=d.connect("RD"+i,"R","D"+i,1,100);return new Fixture("contention",d,List.of(new EnergyRequest("large","D1",Set.of("S"),100,0,1,100),new EnergyRequest("small1","D2",Set.of("S"),50,0,1,50),new EnergyRequest("small2","D3",Set.of("S"),50,0,1,50)),Map.of());}
 static Fixture switchFixture(){var f=contention();return new Fixture("switch-conflict",f.d(),List.of(new EnergyRequest("small1","D2",Set.of("S"),50,0,0,100),new EnergyRequest("small2","D3",Set.of("S"),50,0,0,100)),Map.of("R",Set.of(new ReservationLedger.Pair("SR","RD2"),new ReservationLedger.Pair("SR","RD3"))));}
 static void write(Path p,List<String> rows)throws IOException{Files.write(p,rows);}
 static void run(Path dir,Fixture f)throws Exception{Files.createDirectory(dir);var d=f.d();var links=new ArrayList<String>(List.of("edge,from,to,eta,capacity"));for(var e:new TreeMap<>(d.graph().links()).values())links.add(String.join(",",e.id(),d.from(e),d.to(e),""+e.efficiency(),""+e.capacityW()));write(dir.resolve("links.csv"),links);
 var src=new ArrayList<String>(List.of("source,power,budget"));for(var e:new TreeMap<>(d.sources()).entrySet())src.add(e.getKey()+","+e.getValue().powerW()+","+e.getValue().energyWh());write(dir.resolve("sources.csv"),src);
 var req=new ArrayList<String>(List.of("request,destination,eligible,energy,first,last,maxW,weight"));var paths=new ArrayList<String>(List.of("request,path,source,edges"));for(var r:f.requests()){req.add(r.id()+","+r.destination()+","+String.join(";",new TreeSet<>(r.eligibleSources()))+","+r.energyWh()+","+r.firstSlot()+","+r.lastSlot()+","+r.maxPowerW()+",1");int p=0;for(var c:PathAnalysis.analyze(d,r,.5,10000))paths.add(r.id()+","+(p++)+","+c.source()+","+String.join(";",c.links()));}write(dir.resolve("requests.csv"),req);write(dir.resolve("paths.csv"),paths);
 var sw=new ArrayList<String>(List.of("node,incoming,outgoing"));for(var e:f.switches().entrySet()){if(e.getValue().isEmpty())sw.add(e.getKey()+",,");for(var p:e.getValue())sw.add(e.getKey()+","+p.incoming()+","+p.outgoing());}write(dir.resolve("switches.csv"),sw);
 for(int k:new int[]{1,2,10000}){var ledger=new ReservationLedger(d,.5,f.switches());var out=new ArrayList<String>(List.of("request,source,edges,slot,deliveredW"));for(var r:f.requests())ledger.reserve(r,k).ifPresent(g->{for(var s:g.slots())out.add(r.id()+","+g.source()+","+String.join(";",g.path())+","+s.index()+","+s.deliveredW());});write(dir.resolve("greedy-"+k+".csv"),out);}}
 public static void main(String[] args)throws Exception{Path root=Path.of(args[0]);Files.createDirectories(root);var f=new Fixture("figure5",Design.figure5(),List.of(new EnergyRequest("Q","D",Set.of("S"),10,0,1,10)),Map.of());run(root.resolve(f.id()),f);for(var x:List.of(contention(),switchFixture()))run(root.resolve(x.id()),x);for(var x:List.of(pfp("pfp-direct",true,250,false),pfp("routed-100",false,100,false),pfp("routed-200",false,200,false),pfp("routed-250",false,250,false),pfp("routed-alternate",false,250,true)))run(root.resolve(x.id()),x);}
}
