package org.jyapras.sim;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.jyapras.sim.topology.TopologyCheck;
class TopologyFoundationTest { @Test void topology()throws Exception{assertEquals(20,new TopologyCheck().run());} }
