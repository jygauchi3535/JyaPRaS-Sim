package org.jyapras.sim;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
class MainTest {
    @Test void bootstrapStatus() { assertEquals("JyaPRaS-Sim SIM-M00 bootstrap; simulation not implemented", Main.status()); }
}
