package dev.riftgun.service;

import dev.riftgun.acid.AcidContent;
import dev.riftgun.acid.CorrosiveSea;
import dev.riftgun.acid.CorrosionController;
import java.util.HashSet;
import java.util.Random;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.DensityFunction;

public final class SeaScenario {
    // Horizontal interpolation within a vanilla 4x4 noise cell at a grid Y.
    private static double sample(DensityFunction density, int x, int y, int z) {
        int left = x & ~3, front = z & ~3;
        double fx = (x - left) / 4.0, fz = (z - front) / 4.0;
        return (1 - fx) * ((1 - fz) * density.compute(new DensityFunction.SinglePointContext(left, y, front))
            + fz * density.compute(new DensityFunction.SinglePointContext(left, y, front + 4)))
            + fx * ((1 - fz) * density.compute(new DensityFunction.SinglePointContext(left + 4, y, front))
            + fz * density.compute(new DensityFunction.SinglePointContext(left + 4, y, front + 4)));
    }

    public static void run(GameTestHelper helper, net.minecraft.world.level.block.Block surface, net.minecraft.world.level.block.Block substrate) {
        var server = helper.getLevel().getServer();
        var sea = java.util.Objects.requireNonNull(server.getLevel(CorrosiveSea.KEY));
        var id = dev.riftgun.adventure.DimensionIds.parse("riftgun:scorched_world");
        var entrance = new LandingSearch.Entrance(new dev.riftgun.adventure.AdventureDimensions.Definition(
            id, id, 1, 0, 0, 1, 1, true));
        var config = dev.riftgun.core.config.RiftConfigs.server().randomRift();
        for (int i = 0; i < 512; i++) {
            var candidate = entrance.sample(server.getLevel(dev.riftgun.scorched.ScorchedWorld.KEY),
                0, 0, i % config.maximumAttempts(), config);
            if (candidate != null && Math.hypot(candidate.x() + .5, candidate.z() + .5) > 1)
                throw new AssertionError("Sheltered entrance outside configured radius");
        }
        sea.getChunk(0,0);
        sea.updateSkyBrightness();
        var openSky = new BlockPos(0,225,0);
        if (sea.getBrightness(net.minecraft.world.level.LightLayer.SKY,openSky)!=15
                || sea.getMaxLocalRawBrightness(openSky)!=15)
            throw new AssertionError("Sea visual dimming changed gameplay skylight");
        var density = sea.getChunkSource().randomState().router().finalDensity();
        var random = new Random(234);
        int land = 0, high = 0;
        int[] zones = new int[4], heights = new int[4];
        var erosion = sea.getChunkSource().randomState().router().erosion();
        BlockPos[] columns = new BlockPos[5];
        for (int i = 0; i < 50000; i++) {
            int a = random.nextInt(64000) - 32000;
            int b = random.nextInt(64000) - 32000;
            boolean island = sample(density, a, 64, b) > 0;
            if (island != (sample(density, a, 60, b) > 0)) throw new IllegalStateException("Detached shoreline");
            // The +/-0.08 crag perturbation cannot overcome the gradient outside this band
            // unless Y=156 is also solid. Check every possible peak in the band.
            boolean sky = false;
            for (int y = 148; y <= 160 && !sky; y += 4) sky = sample(density, a, y, b) > 0;
            int kind = 0;
            if (island) {
                land++;
                double e = sample(erosion, a, 64, b);
                kind = e < 0 ? 1 : e < 0.225 ? 2 : 3;
                zones[e < 0 ? 0 : e < 0.225 ? 1 : e < 0.44 ? 2 : 3]++;
                int top = 64;
                while (top < 104 && sample(density, a, top + 4, b) > 0) top += 4;
                heights[top < 72 ? 0 : top < 76 ? 1 : top < 88 ? 2 : 3]++;
            }
            if (sky) high++;
            if (sky) kind = 4;
            // Pick interiors to avoid biome jitter at coastlines and transitions.
            if (sky ? sample(density, a, 160, b) > 0.04 :
                    (island ? sample(density, a, 64, b) > 0.06 : sample(density, a, 64, b) < -0.25)) {
                columns[kind] = new BlockPos(a, 0, b);
            }
        }
        System.out.println("Sea coverage " + land / 500.0 + "% high " + high / 500.0 + "%");
        System.out.println("Sea zones " + java.util.Arrays.toString(zones) + " heights " + java.util.Arrays.toString(heights));
        if (zones[0] < land * 0.4 || zones[0] > land * 0.6 || zones[3] < land * 0.02
                || heights[0] < land * 0.4 || heights[3] < land * 0.01) throw new IllegalStateException("Island relief");
        var biomes = new HashSet<>();
        for (int i = 0; i < columns.length; i++) {
            var pos = columns[i];
            sea.getChunkAt(pos);
            var target = RandomRiftManager.inspectCandidate(sea, pos.getX(), pos.getZ());
            if (target == null) throw new IllegalStateException("Missing target " + pos);
            var ground = target.below();
            while (i != 0 && ground.getY() > 63 && !sea.getBlockState(ground).is(surface)) {
                ground = ground.below();
            }
            var biome = sea.getBiome(ground).unwrapKey().orElseThrow();
            biomes.add(biome);
            System.out.println("Sea target " + i + " " + target + " " + biome);
            if (!sea.getBlockState(pos).is(Blocks.BEDROCK)
                    || !sea.getBlockState(pos.above(5)).is(substrate)
                    || !sea.getBlockState(pos.above(30)).is(AcidContent.BLOCK.get())
                    || (i == 0 && !sea.getBlockState(pos.above(105)).isAir())
                    || (i == 0 ? target.getY() != 67
                    || !sea.getFluidState(pos.above(63)).isSource()
                    || sea.getBlockState(pos.above(63)).getLightEmission(sea, pos.above(63)) != 12
                    || !sea.getBlockState(pos.above(63)).emissiveRendering(sea, pos.above(63))
                    : !sea.getBlockState(ground).is(surface)
                    || !sea.getBlockState(ground.below(2)).is(Blocks.DIRT)
                    || sea.getBlockState(ground.below(5)).is(Blocks.DIRT)
                    || ground.getY() < (i != 4 ? 64 : 145) || ground.getY() > (i != 4 ? 104 : 190))) {
                throw new IllegalStateException("Sea column " + i + " " + pos);
            }
        }
        if (biomes.size() != 5) throw new IllegalStateException("Missing biome " + biomes);
        swim(helper, sea, columns[0]);
        if (land < 3000 || land > 5000 || high < 250 || high > 750) throw new IllegalStateException("Island coverage");
    }

    private static void swim(GameTestHelper helper, ServerLevel sea, BlockPos pos) {
        // Fake players do not hold chunk tickets or tick automatically.
        sea.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
        var swimmer = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(sea);
        // The pad retries register delayed callbacks while GameTestInfo iterates them.
        // A sequence keeps two swim steps from being dispatched in the same game tick.
        var sequence = helper.startSequence();
        long start = sea.getGameTime();
        for (int tick = 1; tick <= 85; tick++) {
            int step = tick;
            sequence.thenExecuteAfter(1, () -> {
                if (sea.getGameTime() != start + step) {
                    sea.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, false);
                    helper.fail("Swim step " + step + " ran after " + (sea.getGameTime() - start) + " ticks");
                }
                boolean dry = step > 30 && step <= 50;
                swimmer.setPos(pos.getX() + 0.5 + Math.sin(step * 0.25), dry ? 68 : 58, pos.getZ() + 0.5);
                swimmer.setSprinting(!dry);
                swimmer.setSwimming(!dry);
                swimmer.setPose(dry ? Pose.STANDING : Pose.SWIMMING);
                swimmer.baseTick();
                var buff = swimmer.getEffect(AcidContent.CORROSION);
                if (step == 85) sea.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, false);
                if (CorrosionController.inAcid(swimmer) == dry || buff == null
                        || buff.getAmplifier() != (step >= 80 ? 1 : 0)) {
                    sea.setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, false);
                    helper.fail("Swim step " + step + " " + buff);
                }
            });
        }
    }
}
