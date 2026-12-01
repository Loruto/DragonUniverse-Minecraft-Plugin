package com.kodari.dragonuniverse.combat;

import org.junit.Test;
import static org.junit.Assert.*;

public class BeamGeometryTest {
    @Test public void existingModelEndpointsMatchTheSegment() {
        for(double length:new double[]{.05,.5,1,7,30,64}){
            var s=BeamGeometry.shape(length,"kamehameha",18);
            assertEquals(0,s.anchorDistance()-1.25*s.lengthScale(),1e-8);
            assertEquals(length,s.anchorDistance()+.5*s.lengthScale(),1e-8);
        }
    }
    @Test public void attackSilhouettesAreDistinctAndBounded() {
        assertTrue(BeamGeometry.shape(10,"deathbeam",18).width()<BeamGeometry.shape(10,"kamehameha",18).width());
        assertTrue(BeamGeometry.shape(10,"finalflash",18).width()>BeamGeometry.shape(10,"kamehameha",18).width());
        assertTrue(BeamGeometry.shape(10,"godbreaker",1e20).width()<=2.6);
    }
    @Test public void invalidGeometryCannotCreateInfiniteScales() {
        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-10,0}){
            var s=BeamGeometry.shape(bad,"kamehameha",bad);
            assertTrue(Double.isFinite(s.anchorDistance()));
            assertTrue(s.lengthScale()>0);
            assertTrue(s.width()>0);
        }
    }
}
