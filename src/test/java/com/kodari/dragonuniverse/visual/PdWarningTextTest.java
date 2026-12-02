package com.kodari.dragonuniverse.visual;

import org.junit.Test;
import static org.junit.Assert.*;

public class PdWarningTextTest {
    @Test public void hardcoreWarningRetainsExplicitConsequences(){
        assertTrue(PdWarning.WARNING.contains("ONE LIFE"));
        assertTrue(PdWarning.WARNING.contains("DEATH OR LOGOUT = WIPE"));
        assertEquals("PD OFF...",PdWarning.OFF_TITLE);
        assertEquals("You can rest, for now...",PdWarning.OFF_SUBTITLE);
    }
}
