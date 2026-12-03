package com.kodari.dragonuniverse.combat;
import org.junit.Test;
import static org.junit.Assert.*;
public class SpiritBombMathTest {
    @Test public void radiusAndBudgetAreBounded(){
        assertEquals(0,SpiritBombMath.radius(Double.NaN),0);
        assertEquals(8,SpiritBombMath.radius(1e30),0);
        assertTrue(SpiritBombMath.radius(100)>SpiritBombMath.radius(10));
        assertEquals(240,SpiritBombMath.blockLimit(100,240));
        assertEquals(384,SpiritBombMath.blockLimit(1e30,999));
        assertEquals(0,SpiritBombMath.blockLimit(100,0));
    }
    @Test public void splashFallsOffAndRejectsInvalidInput(){
        assertEquals(.85,SpiritBombMath.falloff(0,8),1e-9);
        assertEquals(.425,SpiritBombMath.falloff(4,8),1e-9);
        assertEquals(0,SpiritBombMath.falloff(8,8),0);
        assertEquals(0,SpiritBombMath.falloff(Double.NaN,8),0);
    }
}
