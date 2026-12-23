package com.example.pawinder_11.ui.favorites;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class AvatarSelectionDiagnosticsTest {
    @Test
    public void missingBothUsesDefault() {
        Integer effective = AvatarSelection.effectiveId(-1, null);
        assertNull(effective);
        String diagnostic = AvatarSelection.diagnostic(-1, null, effective, true);
        System.out.println("R4 missing: " + diagnostic);
        assertEquals(
                "stage=bind_profile localPresent=false profilePresent=false effectivePresent=false"
                        + " defaultImage=true",
                diagnostic);
    }

    @Test
    public void remoteIdIsPreserved() {
        Integer effective = AvatarSelection.effectiveId(-1, 3);
        assertEquals(Integer.valueOf(3), effective);
        String diagnostic = AvatarSelection.diagnostic(-1, 3, effective, false);
        System.out.println("R4 remote: " + diagnostic);
        assertEquals(
                "stage=bind_profile localPresent=false profilePresent=true effectivePresent=true"
                        + " defaultImage=false",
                diagnostic);
    }

    @Test
    public void localIdTakesPriority() {
        Integer effective = AvatarSelection.effectiveId(2, 3);
        assertEquals(Integer.valueOf(2), effective);
        String diagnostic = AvatarSelection.diagnostic(2, 3, effective, false);
        System.out.println("R4 local: " + diagnostic);
        assertEquals(
                "stage=bind_profile localPresent=true profilePresent=true effectivePresent=true"
                        + " defaultImage=false",
                diagnostic);
    }
}
