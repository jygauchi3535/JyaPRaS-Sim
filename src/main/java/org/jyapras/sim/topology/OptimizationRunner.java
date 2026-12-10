/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.topology;
import java.nio.file.*;import java.util.*;import java.io.*;import java.security.*;import java.time.*;
import org.jyapras.sim.model.EnergyRequest;
import static org.jyapras.sim.infrastructure.Infrastructure.*;
public final class OptimizationRunner {
 public static Path run(Path root,String mode)throws Exception{
  if(!Set.of("greedy","milp","compare","random","gp").contains(mode))throw new IllegalArgumentException("Unknown mode");
  root=root.toAbsolutePath().normalize();if(!Files.isRegularFile(root.resolve("scripts/OptimizationSuite.py")))throw new IOException("Invalid project root");
  Path dest=root.resolve("evidence/Optimization/SIM-M05-TOOLS/"+Instant.now().toString().replace(':','-')+"-"+UUID.randomUUID());Files.createDirectories(dest);
  try{var hashes=new ArrayList<String>(List.of("path,sha256"));for(String dir:List.of("src/main/java","studio/src/main/java","scripts")){try(var walk=Files.walk(root.resolve(dir))){for(Path f:walk.filter(Files::isRegularFile).filter(f->f.toString().endsWith(".java")||f.toString().endsWith(".py")||f.toString().endsWith(".ps1")).sorted().toList()){hashes.add(root.relativize(f).toString().replace('\\','/')+","+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(f))));}}}Files.write(dest.resolve("source-fingerprints.csv"),hashes);
   Files.writeString(dest.resolve("java-environment.txt"),System.getProperty("java.version")+"\n"+System.getProperty("os.name")+"\nmode="+mode);
   Path data=dest.resolve("experiments");Files.createDirectories(data);
   if(mode.equals("random")){for(int size:new int[]{4,8,12})for(int seed=0;seed<10;seed++){var f=fixture(size,seed);AdmissionExperiment.run(data.resolve(f.id()),f);}}else if(!mode.equals("gp")){AdmissionExperiment.main(new String[]{data.toString()});}
   String python=System.getenv().getOrDefault("JYAPRAS_PYTHON","python");var process=new ProcessBuilder(python,"-B",root.resolve("scripts/OptimizationSuite.py").toString(),data.toString(),mode).directory(root.toFile()).redirectErrorStream(true).redirectOutput(dest.resolve("solver.log").toFile()).start();
   if(!process.waitFor(20,java.util.concurrent.TimeUnit.MINUTES)){process.destroyForcibly();throw new IOException("Solver suite timed out");}if(process.exitValue()!=0)throw new IOException("Solver failed; see "+dest.resolve("solver.log"));
   Path summary=data.resolve("summary.csv");if(!Files.isRegularFile(summary))throw new IOException("Missing summary");Files.writeString(dest.resolve("SUCCESS.txt"),"PASS: "+mode+"; see solver.log and summary.csv\n");return summary;
  }catch(Exception e){Files.writeString(dest.resolve("FAILURE.txt"),e.toString());throw e;}
 }
 static AdmissionExperiment.Fixture fixture(int size,int seed){var rng=new Random(20261207L+seed+1000L*size);Design d=Design.empty();var requests=new ArrayList<EnergyRequest>();for(int s=0;s<2;s++){String id="S"+s;d=d.add(new Device(id,Kind.SOURCE,0,s)).budget(id,new Design.Budget(size*35,size*30));}for(int j=0;j<3;j++){String id="R"+j;d=d.add(new Device(id,Kind.ROUTER,1,j));for(int s=0;s<2;s++)d=d.connect("S"+s+id,"S"+s,id,.93+.06*rng.nextDouble(),size*(15+15*rng.nextDouble()));}
 for(int i=0;i<size;i++){String id="D"+i;d=d.add(new Device(id,Kind.LOAD,2,i));for(int j=0;j<3;j++)d=d.connect("R"+j+id,"R"+j,id,.93+.06*rng.nextDouble(),40+50*rng.nextDouble());int w=20+rng.nextInt(61);requests.add(new EnergyRequest("Q"+i,id,Set.of("S0","S1"),w,0,1,w));}return new AdmissionExperiment.Fixture("random-n"+size+"-seed"+seed,d,requests,Map.of());}
 public static void main(String[] args)throws Exception{System.out.println("Summary: "+run(Path.of(args[0]),args[1]));}
}
