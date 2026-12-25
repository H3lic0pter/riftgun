package dev.riftgun.client.particle;

import dev.riftgun.acid.AcidMistEntity;
import dev.riftgun.acid.MistCone;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Camera-local combat cues, independent of the decoration setting and portal budget. */
final class AcidMistParticles {
    static final int BUDGET = 192;
    //? if >=1.21.11 {
    /*private static final DustParticleOptions DUST = new DustParticleOptions(0xB1F230, 0.85F);
    *///?} else {
    private static final DustParticleOptions DUST = new DustParticleOptions(new org.joml.Vector3f(0.69F, 0.95F, 0.19F), 0.85F);
    //?}

    static int allowance(int left, int cloudsLeft, boolean near) {
        return Math.min(near ? 12 : 4, Math.ceilDiv(left, cloudsLeft));
    }

    static void emit(List<AcidMistEntity> clouds, Entity camera, RandomSource random, long tick) {
        int left = BUDGET;
        // Rotate the first cloud so even overload does not permanently hide the last emitters.
        for (int i = 0; i < clouds.size() && left > 0; i++) {
            var mist = clouds.get((int) ((tick + i) % clouds.size()));
            int count = allowance(left, clouds.size() - i, mist.distanceToSqr(camera) < 16 * 16);
            left -= count;
            int age = AcidMistEntity.LIFE - mist.remainingTicks();
            var cone = mist.cone();
            double length = MistCone.LENGTH * Math.clamp((age + 1) / 4.0, 0, 1);
            for (int j = 0; j < count; j++) {
                Vec3 p = sample(cone, length, j, random);
                if (p != null) mist.level().addAlwaysVisibleParticle(DUST, true, p.x, p.y, p.z, 0, 0.008, 0);
            }
        }
    }

    static Vec3 sample(MistCone cone, double length, int index, RandomSource random) {
        double radius = index < 3 ? 1 : Math.sqrt(random.nextDouble());
        double angle = Math.TAU * random.nextDouble();
        double reach = cone.reach(length, radius, angle);
        return reach <= 0 ? null : cone.point(reach * Math.cbrt(random.nextDouble()), radius, angle);
    }

    private AcidMistParticles() {}
}
