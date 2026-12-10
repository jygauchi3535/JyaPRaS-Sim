/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.sim;
import org.junit.jupiter.api.Test;
import org.jyapras.sim.model.ModelCheck;
import static org.junit.jupiter.api.Assertions.assertEquals;
class ModelFoundationTest { @Test void analyticalAndInvalidInputs(){assertEquals(15,new ModelCheck().run());} }
