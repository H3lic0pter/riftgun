package dev.riftgun.acid;

import dev.riftgun.adventure.structure.Industry;
import java.util.ArrayList;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Isolated GameTest world only. Assert coverage and expiry, never a hardware-specific duration. */
final class StressChecks {
    static void run(GameTestHelper helper, Function<EntityType<?>, LivingEntity> spawn) {
        var world = helper.getLevel();
        var unsafe = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            dev.riftgun.adventure.DimensionIds.parse("riftgun:unsafe_adventure_landing"));
        if (!dev.riftgun.flora.Flora.CAP.get().defaultBlockState().is(unsafe)
                || !dev.riftgun.flora.Flora.STEM.get().defaultBlockState().is(unsafe))
            throw new AssertionError("missing unsafe landing tag");
        var origin = Vec3.atCenterOf(helper.absolutePos(new BlockPos(0, 10, 0)));
        var cone = new MistCone(origin, new Vec3(0, 0, 1), ignored -> 1);
        var entities = new ArrayList<LivingEntity>();
        try {
            for (int i = 0; i < 512; i++) {
                var mob = spawn.apply(EntityType.COW);
                mob.setPos(origin.x, origin.y, origin.z + 3);
                if (!world.addFreshEntity(mob)) throw new AssertionError("missing stress entity");
                entities.add(mob);
            }
            long until = world.getGameTime() + 6;
            for (int i = 0; i < 24; i++) MistBatch.submit(world, cone, 6, until, null);
            long start = System.nanoTime();
            int batches = 0;
            do {
                MistBatch.flush(world);
                batches++;
            } while (batches < 12 && entities.stream().anyMatch(e -> CorrosionController.coveredUntil(e) != until));
            System.out.println("Stress mist 512 x 24: " + (System.nanoTime()-start)/1000 + " us in " + batches + " flushes");
            if (entities.stream().anyMatch(e -> CorrosionController.coveredUntil(e) != until))
                throw new AssertionError("lost or extended mist coverage");
        } finally {
            entities.forEach(LivingEntity::discard);
        }

        var sea = world.getServer().getLevel(CorrosiveSea.KEY);
        try {
            var fish = new ArrayList<LivingEntity>();
            for (int i = 0; i < 12; i++) {
                var mob = spawn.apply(Industry.FISH.get());
                mob.setPos(origin.x, origin.y, origin.z);
                fish.add(mob);
            }
            var search = fish.getFirst().getClass().getDeclaredMethod("search", BlockPos.class);
            search.setAccessible(true);
            var base = BlockPos.containing(origin);
            var previous = new java.util.HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
            try {
                for (var pos : BlockPos.betweenClosed(base.offset(-4,-3,-4), base.offset(4,3,4))) {
                    if (!world.getBlockState(pos).isAir()) continue;
                    previous.put(pos.immutable(), world.getBlockState(pos));
                    world.setBlock(pos, AcidContent.BLOCK.get().defaultBlockState(), 2);
                }
                var end = base.offset(6,0,0);
                for (var mob : fish) search.invoke(mob, end);
                long start = System.nanoTime();
                for (var mob : fish) search.invoke(mob, end);
                System.out.println("Stress 12 blocked fish: " + (System.nanoTime()-start)/1000 + " us");
            } finally {
                previous.forEach((pos, state) -> world.setBlock(pos, state, 2));
            }
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
        dev.riftgun.adventure.structure.MapChecks.run(sea);
    }
}
