package dev.riftgun.client;

import dev.riftgun.acid.CorrosionEffect;
import java.lang.ref.WeakReference;
import net.minecraft.world.entity.Entity;

/** Render only. Never use a cached result for health or server gameplay. */
final class CoreVision {
    private static WeakReference<Entity> viewer = new WeakReference<>(null);
    private static int tick;
    private static boolean active;

    static boolean active(Entity entity) {
        if (entity == null) return false;
        if (viewer.get() != entity || tick != entity.tickCount) {
            if (viewer.get() != entity) viewer = new WeakReference<>(entity);
            tick = entity.tickCount;
            active = CorrosionEffect.hasCore(entity);
        }
        return active;
    }

    private CoreVision() {}
}
