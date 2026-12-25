package dev.riftgun.acid;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MistConeTest {
    @Test void coneHasFiniteLengthAndThreeDimensionalSpread() {
        var cone = new MistCone(Vec3.ZERO, new Vec3(0, 0, 1), end -> 1);
        assertTrue(cone.contains(new Vec3(0, 2, 6), 6));
        assertFalse(cone.contains(new Vec3(2, 2, 6), 6));
        assertFalse(cone.contains(new Vec3(0, 0, -1), 6));
        assertFalse(cone.contains(new Vec3(0, 0, 4), 3));
        assertTrue(cone.hits(new AABB(-10, -10, 2, 10, 10, 20), 6));
        assertFalse(cone.hits(new AABB(-1, -1, -2, 1, 1, -0.2), 6));
    }

    @Test void visualRaysStopAtTheSameWallAsExposure() {
        var cone = new MistCone(Vec3.ZERO, new Vec3(0, 0, 1), end -> end.x > 0 ? 0.15 : 0.8);
        var copy = MistCone.decode(Vec3.ZERO, new Vec3(0, 0, 1), cone.encode());
        for (double r : new double[]{0.1, 0.45, 0.95}) {
            for (int i = 0; i < 64; i++) {
                double angle = Math.TAU * (i + 0.23) / 64;
                double end = copy.reach(6, r, angle);
                assertTrue(cone.contains(copy.point(end * 0.99, r, angle), 6));
                assertFalse(cone.contains(copy.point(end + 0.01, r, angle), 6));
                assertEquals(0.4, copy.reach(0.4, r, angle));
            }
        }
    }

    @Test void clientsUseTheSameMaskIncludingVerticalShots() {
        var down = new Vec3(0, -1, 0);
        var cone = new MistCone(Vec3.ZERO, down, end -> 0.5);
        var copy = MistCone.decode(Vec3.ZERO, down, cone.encode());
        assertEquals(cone.encode(), copy.encode());
        assertTrue(copy.contains(new Vec3(0, -3, 0), 6));
        assertFalse(copy.contains(new Vec3(0, -3.1, 0), 6));
        assertTrue(copy.hits(new AABB(-0.3, -2, -0.3, 0.3, 0.5, 0.3), 6));
    }

    @Test void coreTimingPreservesProgressWhenSwapped() {
        assertEquals(34, CorrosionRules.boosted(20, 10));
        assertEquals(370, CorrosionRules.boosted(300, 10));
        var exposure = new CorrosionRules.Exposure(20);
        int level = 1;
        for (int tick = 1; tick < 840; tick++) level = exposure.advance(tick, level, 1, 10, true);
        assertEquals(9, level);
        assertEquals(10, exposure.advance(840, level, 1, 10, true));
        var half = new CorrosionRules.Exposure(20);
        assertEquals(5, half.advance(1, 5, 15, 10, false));
        assertEquals(5, half.advance(2, 5, 59, 10, true));
        assertEquals(6, half.advance(3, 5, 1, 10, true));
    }
}
