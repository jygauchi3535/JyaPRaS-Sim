package org.jyapras.sim;
import org.junit.jupiter.api.Test;
import org.jyapras.sim.model.ModelCheck;
import static org.junit.jupiter.api.Assertions.assertEquals;
class ModelFoundationTest { @Test void analyticalAndInvalidInputs(){assertEquals(15,new ModelCheck().run());} }
