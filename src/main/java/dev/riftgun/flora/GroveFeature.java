package dev.riftgun.flora;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class GroveFeature extends Feature<NoneFeatureConfiguration> {
    GroveFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var world = context.level();
        var origin = context.origin();
        var r = context.random();
        int x = origin.getX()+8, z = origin.getZ()+8;
        double zone = GroveDensity.zone(world.getSeed(), x, z);
        // Keep small-plant rolls independent of the giant mushroom plans.
        var plants = RandomSource.create(world.getSeed() ^ net.minecraft.util.Mth.getSeed(origin));
        for (int layer = 0; layer < 2; layer++) {
            boolean sky = layer == 1;
            int attempts = (int) (GroveDensity.rate(zone) * (sky ? 0.28 : 1) + r.nextDouble());
            for (int i = 0; i < attempts; i++) {
                var p = surface(world, origin, sky, r, -1);
                if (p == null) continue;
                int kind = GroveDensity.type(zone, sky, r.nextInt(100));
                if (MushroomPlan.grow(world, p, r, kind, false))
                    companions(world, p, plants, kind);
            }
            var cover = GroveDensity.cover(world.getSeed(), x, z, zone, sky);
            plantLayer(world, origin, sky, plants, cover);
        }
        return true;
    }

    static void plantLayer(WorldGenLevel w, BlockPos origin, boolean sky, RandomSource r, GroveDensity.Cover cover) {
        int flowers = (int) (cover.flowers() + r.nextDouble());
        for (int i = 0; i < flowers; i++) {
            var p = surface(w, origin, sky, r, -1);
            if (p != null) scatter(w, p, r, Flora.FLOWER.get(), sky ? 24 : 64, sky ? 5 : 6, 2);
        }
        int mushrooms = (int) (cover.mushrooms() + r.nextDouble());
        boolean clustered = cover.accent() <= -0.5;
        int first = r.nextInt(4);
        for (int i = 0; i < mushrooms; i++) {
            // One center per quadrant keeps dense groups separated by bare mycelium.
            var p = surface(w, origin, sky, r, clustered ? (first+i)%4 : -1);
            if (p == null) continue;
            if (clustered) scatter(w, p, r, Flora.MUSHROOM.get(), 36, 2+r.nextInt(3), 1, 4+r.nextInt(6));
            else scatter(w, p, r, Flora.MUSHROOM.get(), 24, sky ? 4 : 5, 2);
        }
        int grass = (int) (cover.grass() + r.nextDouble());
        for (int i = 0; i < grass; i++) {
            var p = surface(w, origin, sky, r, -1);
            if (p == null) continue;
            // Shorter throws lose fewer patches over the edges of small floating islands.
            if (sky) scatter(w, p, r, Flora.SPROUT.get(), 36, 5, 2);
            else scatter(w, p, r, Flora.SPROUT.get(), 32, 7, 3);
        }
    }

    static void companions(WorldGenLevel w, BlockPos root, RandomSource r, int kind) {
        if (!GroveDensity.companions(kind, r.nextInt(100))) return;
        var side = net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(r);
        var center = root.relative(side, kind == 3 ? 4 : 1);
        scatter(w, center, r, Flora.MUSHROOM.get(), 24, 3, 1, 2+r.nextInt(4));
    }

    private static BlockPos surface(WorldGenLevel w, BlockPos origin, boolean sky, RandomSource r, int quadrant) {
        int x = origin.getX() + (quadrant < 0 ? r.nextInt(16) : (quadrant%2)*8+2+r.nextInt(4));
        int z = origin.getZ() + (quadrant < 0 ? r.nextInt(16) : (quadrant/2)*8+2+r.nextInt(4));
        int top = w.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z)-1;
        int low = sky ? 145 : 64;
        if (top < low) return null;
        var p = new BlockPos.MutableBlockPos();
        // Only search the selected terrain band, even when a sky island hides the lower one.
        for (int y = Math.min(top, sky ? 190 : 104); y >= low; y--) {
            p.set(x,y,z);
            if (w.getBlockState(p).is(Flora.SOIL.get())) return p.above();
        }
        return null;
    }

    private static void scatter(WorldGenLevel w, BlockPos center, RandomSource r, Block plant,
                                int tries, int radius, int vertical) {
        scatter(w, center, r, plant, tries, radius, vertical, tries);
    }

    // As in RandomPatchFeature, only the center is projected onto the terrain.
    private static void scatter(WorldGenLevel w, BlockPos center, RandomSource r, Block plant,
                                int tries, int radius, int vertical, int limit) {
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < tries && limit > 0; i++) {
            pos.setWithOffset(center, spread(r, radius), spread(r, vertical), spread(r, radius));
            if (w.isEmptyBlock(pos) && w.getBlockState(pos.below()).is(Flora.SOIL.get())
                    && w.setBlock(pos, plant.defaultBlockState(), 2)) limit--;
        }
    }

    private static int spread(RandomSource r, int radius) {
        return r.nextInt(radius+1) - r.nextInt(radius+1);
    }

    // Player-applied bone meal retains the original, more generous ground search.
    static void patch(WorldGenLevel w, BlockPos center, RandomSource r, Block plant, int count) {
        for (int i = 0; i < count; i++) {
            var p = center.offset(r.nextInt(5)-r.nextInt(5), 0, r.nextInt(5)-r.nextInt(5));
            if (!w.hasChunkAt(p)) continue;
            for (int y = 2; y >= -2; y--) {
                var target = p.above(y);
                if (!w.getBlockState(target.below()).is(Flora.SOIL.get())) continue;
                if (w.isEmptyBlock(target)) w.setBlock(target, plant.defaultBlockState(), 2);
                break;
            }
        }
    }
}
