package dev.riftgun.flora;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Plan whole mushrooms before writing. The same seed reconstructs every chunk of a landmark. */
final class MushroomPlan {
    private static final int[] LOW = {4, 7, 15, 35}, HIGH = {7, 12, 28, 50};
    private static final int[] MIN_RADIUS = {2, 3, 4, 9}, MAX_RADIUS = {3, 5, 7, 12};
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final RandomSource random;
    private final int kind;

    MushroomPlan(BlockPos base, RandomSource random, int kind) {
        this.random = random;
        this.kind = kind;
        int height = random.nextIntBetweenInclusive(LOW[kind], HIGH[kind]);
        int radius = random.nextIntBetweenInclusive(MIN_RADIUS[kind], MAX_RADIUS[kind]);
        int thick = kind == 3 ? 1 + random.nextInt(2) : 0;
        Direction bend = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int roll = random.nextInt(100);
        int shifts = kind == 3 ? 3 : kind == 2 ? (roll < 40 ? 0 : 2) : (roll < 12 ? 1 : 0);
        int branches = kind == 3 ? 3 : kind == 2 && roll >= 75 ? 1 : 0;
        if (kind == 3) {
            // The landmark accepts slopes of up to two blocks. Anchor its entire footprint.
            stem(base.below(2), thick);
            stem(base.below(), thick);
        }
        int nextShift = height / 3;
        BlockPos top = base;
        for (int y = 0; y < height - 1; y++) {
            top = base.above(y);
            stem(top, thick);
            if (shifts > 0 && y == nextShift) {
                nextShift += height / 8;
                base = base.relative(bend);
                top = top.relative(bend);
                stem(top, thick);
                shifts--;
            }
        }
        crown(top.above(), radius, kind == 0);
        for (int i = 0; i < branches; i++) {
            Direction dir = i == 0 ? bend.getOpposite() : i == 1 ? bend.getClockWise() : bend.getCounterClockWise();
            int y = height / 2 + i * 5 - (kind == 3 ? 6 : 0);
            BlockPos branch = base.above(y);
            // Connect back to the trunk even if its final bend is above this branch.
            for (int back = 0; back <= 3 && !blocks.containsKey(branch.relative(bend, -back)); back++)
                stem(branch.relative(bend, -back), 0);
            int reach = kind == 3 ? 7 : 4;
            for (int step = 1; step <= reach; step++) {
                branch = branch.relative(dir);
                stem(branch, 0);
                if (step % 2 == 0) {
                    branch = branch.above();
                    stem(branch, 0);
                }
            }
            crown(branch.above(), kind == 3 ? 4 : 2, false);
        }
    }

    private void stem(BlockPos center, int radius) {
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            if (x*x + z*z <= radius*radius + 1) blocks.put(center.offset(x, 0, z), Flora.STEM.get().defaultBlockState());
        }
    }

    private void crown(BlockPos center, int radius, boolean dome) {
        int shortAxis = radius > 3 && random.nextBoolean() ? radius - 1 : radius;
        boolean swap = random.nextBoolean();
        int curl = random.nextBoolean() ? 1 : 0;
        double tilt = random.nextDouble() * 0.55 - 0.275;
        // Elliptic scan lines have a continuous rim. No per-cell jitter or missing edge blocks.
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            double u = x / ((swap ? radius : shortAxis) + 0.35);
            double v = z / ((swap ? shortAxis : radius) + 0.35);
            double r2 = u*u + v*v;
            if (r2 > 1) continue;
            int drop = (int) Math.round((dome ? 1.65 : radius * 0.18) * r2 + tilt * u);
            int depth = (dome || radius >= 5 ? Math.max(1, radius / 5) : drop == 0 ? 1 : 0) + (r2 > 0.75 ? curl : 0);
            if (dome) depth = Math.min(depth, LOW[0] - 2 - drop);
            Direction facing = Math.abs(x) > Math.abs(z) ? x < 0 ? Direction.WEST : Direction.EAST
                : z < 0 ? Direction.NORTH : Direction.SOUTH;
            var state = Flora.CAP.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
            for (int i = 0; i <= depth; i++) blocks.putIfAbsent(center.offset(x, -drop-i, z), state);
        }
    }

    static boolean grow(WorldGenLevel world, BlockPos root, RandomSource r, int kind, boolean cultivated) {
        if (!world.getBlockState(root.below()).is(Flora.SOIL.get())) return false;
        var plan = new MushroomPlan(root, r, kind);
        int overlap = 0;
        for (var e : plan.blocks.entrySet()) {
            BlockPos p = e.getKey();
            if (world.isOutsideBuildHeight(p) || !world.ensureCanWrite(p)
                    || cultivated && !world.hasChunkAt(p)) return false;
            var old = world.getBlockState(p);
            if (old.isAir() || p.equals(root) && old.is(Flora.MUSHROOM.get())) continue;
            if (!cultivated && (old.is(Flora.SPROUT.get()) || old.is(Flora.FLOWER.get()) || old.is(Flora.MUSHROOM.get()))) continue;
            if (!cultivated && old.is(Flora.CAP.get()) && e.getValue().is(Flora.CAP.get())
                    && ++overlap <= 4 && plan.edge(p)) continue;
            return false;
        }
        plan.place(world, null);
        return true;
    }

    private boolean edge(BlockPos p) {
        for (Direction d : Direction.Plane.HORIZONTAL) if (!blocks.containsKey(p.relative(d))) return true;
        return false;
    }

    void place(WorldGenLevel world, BoundingBox clip) {
        for (var e : blocks.entrySet()) {
            BlockPos p = e.getKey();
            BlockState s = e.getValue();
            boolean cap = s.is(Flora.CAP.get());
            // Draw vine lengths before clipping so chunk order cannot affect the silhouette.
            int vine = cap && kind != 0 && !blocks.containsKey(p.below()) && random.nextInt(19) == 0
                ? 1 + random.nextInt(5) : 0;
            if (clip != null && !clip.isInside(p)) continue;
            if (cap) {
                for (var d : Direction.values()) {
                    var adjacent = blocks.get(p.relative(d));
                    if (adjacent != null && (adjacent.is(Flora.CAP.get()) || d == Direction.DOWN))
                        s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), false);
                }
                if (!Flora.Cap.exposed(world.getBlockState(p.below()))) s = s.setValue(HugeMushroomBlock.DOWN, false);
            }
            world.setBlock(p, s, 2);
            if (vine > 0) {
                int n = 0;
                while (n < vine && !blocks.containsKey(p.below(n+1)) && world.isEmptyBlock(p.below(n+1))) n++;
                for (int i = 1; i <= n; i++)
                    world.setBlock(p.below(i), Flora.VINE.get().defaultBlockState().setValue(Flora.Vine.TIP, i == n), 2);
            }
        }
    }
}
