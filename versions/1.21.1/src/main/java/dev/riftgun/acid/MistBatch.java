package dev.riftgun.acid;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.PartEntity;

/** Server-thread samples, drained once after all entities in the level have moved. */
final class MistBatch {
    private static final Map<ServerLevel, Map<BlockPos, MistBatch>> PENDING = new IdentityHashMap<>();
    private record Sample(MistCone cone, double length, AABB bounds, long until, UUID owner) {}
    private static final Comparator<Sample> LONGEST_FIRST = Comparator.comparingLong(Sample::until).reversed();

    private final ArrayList<Sample> samples = new ArrayList<>();
    private AABB bounds;

    static void submit(ServerLevel level, MistCone cone, double length, long until, UUID owner) {
        AABB box = cone.bounds(length);
        // Four-block cells keep even a crowded group's combined query local.
        BlockPos cell = BlockPos.containing(box.getCenter().scale(0.25));
        MistBatch batch = PENDING.computeIfAbsent(level, ignored -> new LinkedHashMap<>())
            .computeIfAbsent(cell, ignored -> new MistBatch());
        batch.samples.add(new Sample(cone, length, box, until, owner));
        batch.bounds = batch.bounds == null ? box : batch.bounds.minmax(box);
    }

    static void flush(ServerLevel level) {
        var groups = PENDING.remove(level);
        if (groups != null) for (MistBatch batch : groups.values()) batch.scan(level);
    }

    static void clear() { PENDING.clear(); }

    private void scan(ServerLevel level) {
        if (samples.size() > 1) samples.sort(LONGEST_FIRST);
        for (Entity hit : level.getEntities((Entity) null, bounds,
                e -> e instanceof LivingEntity || e instanceof PartEntity<?>)) {
            Entity parent = hit instanceof PartEntity<?> part ? part.getParent() : hit;
            if (!(parent instanceof LivingEntity target) || !target.isAlive()) continue;
            AABB box = hit.getBoundingBox();
            long covered = CorrosionController.coveredUntil(target);
            for (Sample sample : samples) {
                // The first hit with longest coverage wins. A miss on one part does not skip other parts.
                if (covered >= sample.until()) break;
                if (sample.bounds().intersects(box) && sample.cone().hits(box, sample.length())) {
                    CorrosionController.mist(target, sample.until(), sample.owner());
                    break;
                }
            }
        }
    }
}
