package dev.riftgun.acid;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CorrosionRulesTest {
    @Test void healthIsFlooredOnceAndNeverBelowOne() {
        int[] ordinary = {20,19,18,16,14,12,10,7,5,2,1};
        for (int level = 0; level <= 10; level++) {
            assertEquals(ordinary[level], CorrosionRules.limit(20, level));
            assertEquals(1, CorrosionRules.limit(1, level));
        }
        assertEquals(42, CorrosionRules.limit(300, 9));
        assertEquals(1, CorrosionRules.limit(10000, 10));
        assertEquals(13, CorrosionRules.limit(15.5, 2));
    }

    @Test void progressionIncludesFastInternalStage() {
        var exposure = new CorrosionRules.Exposure(20);
        int level = 1;
        int[] transitions = {0,0,60,120,180,240,270,300,330,360,390};
        for (int tick = 1; tick <= 500; tick++) {
            int next = exposure.advance(tick, level, 1, 10);
            if (next != level) assertEquals(transitions[next], tick);
            level = next;
        }
        assertEquals(10, level);
        assertEquals(180, CorrosionRules.surfaceTicks(20 * Math.pow(180 / 19.5, 2)) * 6.5 / 20, 1e-8);
        assertEquals(339.25, CorrosionRules.surfaceTicks(10000) * 6.5 / 20, 0.1);
    }

    @Test void leavingPausesIncompleteStageAndContactIsDeduplicated() {
        var exposure = new CorrosionRules.Exposure(20);
        int level = 1;
        for (int tick = 0; tick < 119; tick++) {
            level = exposure.advance(tick, level, 1, 10);
            level = exposure.advance(tick, level, 1, 10);
        }
        assertEquals(2, level);
        assertEquals(3, exposure.advance(600, level, 1, 10));
        assertEquals(5, exposure.advance(601, 3, 10000, 5));
    }

    @Test void repeatedSurfacingCountsOnlyWetTicks() {
        var exposure = new CorrosionRules.Exposure(20);
        for (int i = 0; i < 59; i++) assertEquals(1, exposure.advance(10L * i, 1, 1, 10));
        assertEquals(2, exposure.advance(590, 1, 1, 10));
    }

    @Test void restorationFollowsRemainingRatio() {
        assertEquals(150, CorrosionRules.restore(1, 2, 300));
        assertEquals(300, CorrosionRules.restore(1, 1, 300));
        assertEquals(0, CorrosionRules.restore(0, 1, 300));
    }

    @Test void fiveThousandContactsKeepIndependentProgressWithDeferredUpdates() {
        int count = 5000;
        var exposures = new CorrosionRules.Exposure[count];
        var pending = new java.util.LinkedHashSet<Integer>();
        int[] levels = new int[count];
        int[] published = new int[count];
        for (int i = 0; i < count; i++) {
            exposures[i] = new CorrosionRules.Exposure(20);
            levels[i] = 1;
        }
        for (int tick = 1; tick <= 410; tick++) {
            for (int i = 0; i < count; i++) {
                levels[i] = exposures[i].advance(tick + tick / 10, levels[i], 1, 10);
                if (published[i] != levels[i]) pending.add(i);
            }
            for (int budget = 256; budget > 0 && !pending.isEmpty(); budget--) {
                int i = pending.removeFirst();
                published[i] = levels[i];
            }
        }
        assertTrue(pending.isEmpty());
        for (int level : published) assertEquals(10, level);
    }

    @Test void invalidResistanceIsRejected() {
        assertTrue(CorrosionPolicy.validRule("#c:bosses,0.5,8"));
        assertFalse(CorrosionPolicy.validRule("minecraft:wither,NaN,10"));
        assertFalse(CorrosionPolicy.validRule("minecraft:wither,1,0"));
        assertFalse(CorrosionPolicy.validRule("minecraft:wither,0,10"));
    }
}
