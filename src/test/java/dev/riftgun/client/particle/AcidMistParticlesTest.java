package dev.riftgun.client.particle;

import dev.riftgun.acid.MistCone;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AcidMistParticlesTest {
    @Test void cloudsShareTheBudgetWithoutDroppingDistantWarnings() {
        assertEquals(12, AcidMistParticles.allowance(192, 1, true));
        assertEquals(4, AcidMistParticles.allowance(192, 1, false));
        for (int count : new int[]{2, 16, 20, 192, 300}) {
            int left = AcidMistParticles.BUDGET;
            for (int i = 0; i < count; i++) {
                int used = AcidMistParticles.allowance(left, count - i, i % 2 == 0);
                if (i < 192) assertTrue(used > 0);
                left -= used;
                assertTrue(left >= 0);
            }
        }
    }

    @Test void dustSamplesEdgeAndInteriorWithinTheBlocker() {
        var random = RandomSource.create(42);
        var axis = new Vec3(0, 0, 1);
        var cone = new MistCone(Vec3.ZERO, axis, ignored -> 0.5);
        for (int i = 0; i < 120; i++) {
            Vec3 p = AcidMistParticles.sample(cone, MistCone.LENGTH, i % 12, random);
            assertTrue(cone.contains(p, MistCone.LENGTH));
            assertTrue(p.z <= MistCone.LENGTH / 2);
            double width = Math.abs(cone.point(p.z, 1, 0).x);
            assertEquals(i % 12 < 3, Math.abs(p.x * p.x + p.y * p.y - width * width) < 1e-9);
        }
        var blocked = new MistCone(Vec3.ZERO, axis, ignored -> 0);
        assertNull(AcidMistParticles.sample(blocked, MistCone.LENGTH, 0, random));
    }
}
