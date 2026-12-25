package dev.riftgun.client;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class AcidSoundLimiterTest {
    @Test void denseSurfaceSamplesShareTwoIndependentCooldowns() {
        var limiter = new AcidSoundLimiter();
        assertTrue(limiter.pop(0, 20));
        assertTrue(limiter.rumble(0, 80));
        for (int i = 0; i < 1000; i++) {
            assertFalse(limiter.pop(29, 0));
            assertFalse(limiter.rumble(159, 0));
        }
        assertTrue(limiter.pop(30, 0));
        assertFalse(limiter.pop(39, 0));
        assertTrue(limiter.pop(40, 0));
        assertTrue(limiter.rumble(160, 0));
        assertFalse(limiter.rumble(239, 0));
        assertTrue(limiter.rumble(240, 0));
        limiter.reset();
        assertTrue(limiter.pop(0, 0));
        assertTrue(limiter.rumble(0, 0));
    }
}
