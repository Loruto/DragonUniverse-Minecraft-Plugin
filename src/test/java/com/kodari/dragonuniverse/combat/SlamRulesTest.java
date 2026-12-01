package com.kodari.dragonuniverse.combat;

import org.junit.Test;
import static org.junit.Assert.*;

public class SlamRulesTest {
    @Test public void needsActualGroundContactAndDownwardMovement(){
        assertFalse(SlamRules.landed(false,20,10));
        assertFalse(SlamRules.landed(true,20,19.9));
        assertTrue(SlamRules.landed(true,20,15));
        assertFalse(SlamRules.landed(true,20,-10));
        assertFalse(SlamRules.landed(true,Double.NaN,10));
    }
    @Test public void boundedMovementAndPower(){
        assertTrue(SlamRules.withinFall(576));
        assertFalse(SlamRules.withinFall(577));
        assertFalse(SlamRules.withinFall(Double.NaN));
        assertEquals(180,SlamRules.power(1000,1000),0);
        assertEquals(1,SlamRules.power(Double.NaN,1),0);
        assertEquals(-1.7,SlamRules.downwardVelocity(1e20),0);
        assertEquals(-.9,SlamRules.downwardVelocity(-10),0);
    }
    @Test public void armAndCooldownUseBoundedWindows(){
        assertEquals(100,SlamRules.ARM_TICKS);
        assertEquals(120,SlamRules.COOLDOWN_TICKS);
        assertEquals(30,SlamRules.MAX_FALL_TICKS);
        assertEquals(20,SlamRules.STAMINA);
    }
}
