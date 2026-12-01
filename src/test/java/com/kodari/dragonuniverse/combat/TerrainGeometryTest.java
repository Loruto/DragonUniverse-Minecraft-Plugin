package com.kodari.dragonuniverse.combat;

import org.junit.Test;
import java.util.HashSet;
import static org.junit.Assert.*;
import static com.kodari.dragonuniverse.combat.TerrainGeometry.*;

public class TerrainGeometryTest {
    @Test public void radiusAndBlockBudgetsScaleWithinHardLimits(){
        assertEquals(2,radius(2,18));
        assertEquals(4,radius(2,72));
        assertEquals(8,radius(8,1e30));
        assertEquals(0,radius(2,Double.NaN));
        assertEquals(0,limit(24,0));
        assertEquals(24,limit(24,10000));
        assertEquals(64,limit(500,10000));
    }
    @Test public void cratersAreDownwardBowlsAndStartAtTheCollision(){
        var offsets=offsets(Shape.CRATER,8);
        assertEquals(new Offset(0,0,0),offsets.get(0));
        assertTrue(offsets.stream().allMatch(o->o.y()<=0&&o.y()>=-4));
        assertTrue(offsets.contains(new Offset(8,0,0)));
        assertTrue(offsets.contains(new Offset(0,-4,0)));
        assertFalse(offsets.contains(new Offset(8,-4,0)));
    }
    @Test public void tunnelsUseTheDominantTravelAxis(){
        assertEquals(Shape.TUNNEL_X,shape(true,-1,.1,.2));
        assertEquals(Shape.TUNNEL_Y,shape(true,0,-1,.1));
        assertEquals(Shape.TUNNEL_Z,shape(true,.1,.2,1));
        assertEquals(Shape.CRATER,shape(false,0,-1,0));
        assertEquals(Shape.SPHERE,shape(false,1,0,0));
        assertTrue(offsets(Shape.TUNNEL_X,5).stream().allMatch(o->o.x()==0));
        assertTrue(offsets(Shape.TUNNEL_Y,5).stream().allMatch(o->o.y()==0));
        assertTrue(offsets(Shape.TUNNEL_Z,5).stream().allMatch(o->o.z()==0));
    }
    @Test public void footprintsAreUniqueBoundedAndNearestFirst(){
        for(Shape shape:Shape.values())for(int radius=0;radius<=MAX_RADIUS;radius++){
            var list=offsets(shape,radius);
            assertEquals(new Offset(0,0,0),list.get(0));
            assertEquals(list.size(),new HashSet<>(list).size());
            int last=-1;
            for(var offset:list){assertTrue(offset.distanceSquared()>=last);last=offset.distanceSquared();assertTrue(last<=radius*radius);}
            assertSame(list,offsets(shape,radius));
        }
    }
}
