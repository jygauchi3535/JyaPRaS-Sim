/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import java.nio.file.*;
import java.util.*;
import static org.jyapras.sim.electrical.Electrical.*;
public final class ResearchCampaignCheck {
 private static int count;private static void ok(boolean b){if(!b)throw new AssertionError("Research check "+count);count++;}
 private static void rejects(Runnable r){boolean bad=false;try{r.run();}catch(IllegalStateException e){bad=true;}ok(bad);}
 public static void main(String[] args)throws Exception{
  Path root=Path.of(args[0]);var cfg=ResearchCampaign.parse("family=residential\nsizes=4,16\nseeds=11,12\nintensities=1\nmethods=greedy,small-first,path-milp\n");ok(ResearchCampaign.parse(cfg.text()).equals(cfg));
  var in=ResearchCampaign.generate("residential",4,11,1);var same=ResearchCampaign.generate("residential",4,11,1);ok(in.requests().equals(same.requests()));ok(in.network().devices().equals(same.network().devices()));ok(in.network().cables().equals(same.network().cables()));ok(!in.requests().equals(ResearchCampaign.generate("residential",4,12,1).requests()));
  var big=ResearchCampaign.generate("campus",200,12,1);ok(big.requests().size()==200);big.network().validate();ok(big.network().devices().size()>200);
  var p=SharedDelivery.plan(in.network(),in.requests(),in.pairs());IndependentVerifier.verify(in,p);ok(p.delivered()>0);
  rejects(()->IndependentVerifier.verify(in,new SharedDelivery.Plan(p.decisions(),p.readings(),p.sources(),p.supplied()+1,p.delivered(),p.loss())));
  rejects(()->IndependentVerifier.verify(in,new SharedDelivery.Plan(p.decisions().subList(1,p.decisions().size()),p.readings(),p.sources(),p.supplied(),p.delivered(),p.loss())));
  var altered=new HashMap<>(p.readings());String id=altered.keySet().iterator().next();var r=altered.get(id);altered.put(id,new Reading(r.input(),r.current(),r.drop(),r.receivedVolts(),r.output(),r.loss()+1));rejects(()->IndependentVerifier.verify(in,new SharedDelivery.Plan(p.decisions(),altered,p.sources(),p.supplied(),p.delivered(),p.loss())));
  var wrong=new HashMap<>(p.sources());wrong.replaceAll((k,v)->v+1);rejects(()->IndependentVerifier.verify(in,new SharedDelivery.Plan(p.decisions(),p.readings(),wrong,p.supplied(),p.delivered(),p.loss())));
  Path result=ResearchCampaign.run(root,cfg,System.out::println,true);var rows=Files.readAllLines(result);ok(rows.size()==13);ok(rows.subList(1,rows.size()).stream().allMatch(x->x.endsWith(",PASS")));ok(Files.exists(result.getParent().resolve("SUCCESS.txt")));ok(Files.readAllLines(result.getParent().resolve("statistics.csv")).size()==25);ok(Files.readAllLines(result.getParent().resolve("paired-differences.csv")).size()==17);
  System.out.println("RESEARCH_CAMPAIGN_CHECKS_PASS="+count);System.out.println("Evidence: "+result.getParent());
 }
}
