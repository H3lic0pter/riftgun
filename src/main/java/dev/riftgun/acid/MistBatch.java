package dev.riftgun.acid;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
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

/** Server-thread samples. Each cell keeps its original expiry even if work spills into another tick. */
final class MistBatch {
    private static final Map<ServerLevel, Map<BlockPos, MistBatch>> PENDING = new IdentityHashMap<>();
    private static final Map<ServerLevel, ArrayDeque<MistBatch>> WORK = new IdentityHashMap<>();
    private static final int SLICE = 128;
    private static final long BUDGET_NS = 1_500_000;
    private List<Entity> hits;
    private int firstHit;
    private int hitIndex;
    private int sampleIndex;
    private long expires;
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
        batch.expires = Math.max(batch.expires, until);
        batch.samples.add(new Sample(cone, length, box, until, owner));
        batch.bounds = batch.bounds == null ? box : batch.bounds.minmax(box);
    }

    static void flush(ServerLevel level) { flush(level,System.nanoTime()+BUDGET_NS); }

    static void scheduled(ServerLevel level) {
        if (PENDING.containsKey(level) || WORK.containsKey(level))
            dev.riftgun.lifecycle.BackgroundBudget.run(BUDGET_NS,2_000_000,until->flush(level,until));
    }

    private static void flush(ServerLevel level,long stop) {
        var groups = PENDING.remove(level);
        var queue = WORK.get(level);
        if (groups != null) {
            if (queue == null) queue = WORK.computeIfAbsent(level, ignored -> new ArrayDeque<>());
            queue.addAll(groups.values());
        }
        if (queue == null) return;

        long now = level.getGameTime();

        // Vanilla's entity query is indivisible. Check time between cells and narrow-phase slices.
        do {
            var batch = queue.removeFirst();
            if (batch.expires > now && !batch.scan(level, now)) queue.addLast(batch);
        } while (!queue.isEmpty() && System.nanoTime() < stop);
        if (queue.isEmpty()) WORK.remove(level);
    }

    public static void unload(ServerLevel level) {
        PENDING.remove(level);
        WORK.remove(level);
    }

    static void clear() {
        PENDING.clear();
        WORK.clear();
    }

    private boolean scan(ServerLevel level, long now) {
        if (hits == null) {
            if (samples.size() > 1) samples.sort(LONGEST_FIRST);
            hits = level.getEntities((Entity) null, bounds,
                e -> AcidContent.mistTarget(e) instanceof LivingEntity);
            // Rotate the first target when a continuously overloaded cell is resampled.
            if (hits.size() > SLICE) firstHit = Math.floorMod(now * 97, hits.size());
        }
        int remaining = SLICE;
        while (hitIndex < hits.size() && remaining > 0) {
            Entity hit = hits.get((firstHit + hitIndex) % hits.size());
            Entity parent = AcidContent.mistTarget(hit);
            if (parent instanceof LivingEntity target && target.isAlive() && target.level() == level && !hit.isRemoved()) {
                AABB box = hit.getBoundingBox();
                long covered = Math.max(now, CorrosionController.coveredUntil(target));
                while (sampleIndex < samples.size()) {
                    if (remaining-- <= 0) return false;
                    var sample = samples.get(sampleIndex++);
                    if (covered >= sample.until()) break;
                    if (sample.bounds().intersects(box) && sample.cone().hits(box, sample.length())) {
                        CorrosionController.mist(target, sample.until(), sample.owner());
                        break;
                    }
                }
            } else remaining--;
            hitIndex++;
            sampleIndex = 0;
        }
        return hitIndex == hits.size();
    }
}
