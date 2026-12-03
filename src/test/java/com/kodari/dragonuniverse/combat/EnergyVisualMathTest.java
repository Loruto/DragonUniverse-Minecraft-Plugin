package com.kodari.dragonuniverse.combat;

import org.junit.Test;
import static org.junit.Assert.*;

public class EnergyVisualMathTest {
    @Test public void chargeProgressAndScaleAreBounded(){
        assertEquals(0,EnergyVisualMath.progress(-5,20),0);
        assertEquals(.5,EnergyVisualMath.progress(10,20),0);
        assertEquals(1,EnergyVisualMath.progress(500,20),0);
        assertEquals(.25,EnergyVisualMath.chargeScale("spiritbomb",Double.NaN),0);
        assertTrue(EnergyVisualMath.chargeScale("spiritbomb",1)>EnergyVisualMath.chargeScale("kamehameha",1));
    }
    @Test public void distinctProjectileShapesStayFinite(){
        var disc=EnergyVisualMath.projectile("destructodisc",18);
        assertTrue(disc.y()<disc.x());
        assertTrue(EnergyVisualMath.projectile("spiritbomb",18).x()>EnergyVisualMath.projectile("kiblast",18).x());
        assertTrue(EnergyVisualMath.projectile("spiritbomb",1e100).x()<=9.0+1e-8);
        assertTrue(Double.isFinite(EnergyVisualMath.projectile("spiritbomb",Double.NaN).x()));
    }
    @Test public void impactRadiusDoesNotGrowUnbounded(){
        assertEquals(.65,EnergyVisualMath.impactRadius(-10),0);
        assertEquals(3,EnergyVisualMath.impactRadius(1e100),0);
        assertEquals(.65,EnergyVisualMath.impactRadius(Double.NaN),0);
    }
}
