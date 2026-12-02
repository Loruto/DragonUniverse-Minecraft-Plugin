package com.kodari.dragonuniverse.ui;

import org.junit.Test;
import static org.junit.Assert.*;

public class HotbarSlotsTest {
    @Test public void successiveAbilitiesDoNotReplaceEachOther(){
        boolean[] occupied=new boolean[36];
        occupied[0]=true; // ordinary sword
        occupied[3]=true; // food
        int one=HotbarSlots.firstEmpty(i->!occupied[i]);occupied[one]=true;
        int two=HotbarSlots.firstEmpty(i->!occupied[i]);occupied[two]=true;
        int three=HotbarSlots.firstEmpty(i->!occupied[i]);occupied[three]=true;
        assertEquals(1,one);assertEquals(2,two);assertEquals(4,three);
        assertTrue(occupied[0]);assertTrue(occupied[3]);
    }
    @Test public void fullHotbarRefusesToOverwriteOrChooseStorage(){
        assertEquals(-1,HotbarSlots.firstEmpty(i->i>=9));
    }
}
