/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim.electrical;
import org.jyapras.sim.topology.*;
import static org.jyapras.sim.electrical.Electrical.*;
public class WorkspaceSyncCheck {
 static int checks;static void ok(boolean b){if(!b)throw new AssertionError("check "+checks);checks++;}
 public static void main(String[] args){for(String key:new String[]{"home","campus","industrial","direct"}){var d=DeviceCatalog.scenario(key).design();var n=WorkspaceSync.complete(d,new Network());ok(n.devices().size()==d.graph().devices().size());ok(n.cables().size()==d.graph().links().size());ok(WorkspaceSync.sameTopology(d,WorkspaceSync.project(n,1)));var id=d.graph().devices().keySet().iterator().next();var moved=WorkspaceSync.complete(d.move(id,222,333),n);ok(moved.device(id).x()==222);ok(moved.cables().equals(n.cables()));}var n=Electrical.home();var d=WorkspaceSync.project(n,1);var moved=WorkspaceSync.complete(d.move("Outlet",555,444),n);ok(moved.device("Outlet").type()==Type.ERO);ok(moved.cables().equals(n.cables()));var o=n.device("Outlet");n.update(new Device(o.id(),o.type(),o.x(),o.y(),o.volts(),o.amps(),o.watts(),false));d=WorkspaceSync.project(n,1);ok(d.graph().links().size()==4);ok(d.graph().link("branch").capacityW()==0);ok(d.graph().link("appliance").capacityW()==0);System.out.println("SYNC_CHECKS_PASS="+checks);}
}
