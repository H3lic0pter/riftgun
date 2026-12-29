package dev.riftgun.flora;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

public final class FloraChecks {
    public static void run(ServerLevel level) {
        checkGroundCover(level.getSeed());
        checkPatches(level);
        int[] counts = new int[4];
        var random = RandomSource.create(45361);
        for (int i = 0; i < 50000; i++) {
            int x = random.nextInt(64000)-32000, z = random.nextInt(64000)-32000;
            counts[(int) Math.round(GroveDensity.zone(level.getSeed(), x, z))]++;
        }
        System.out.println("Flora zones " + Arrays.toString(counts));
        int[] expected = {20000,12500,12500,5000};
        for (int i = 0; i < 4; i++) check(Math.abs(expected[i]-counts[i]) < 700, "Noise quantile " + i);
        var root = new BlockPos(8, 120, 8);
        level.getChunkAt(root);
        var mushroom = (BonemealableBlock) Flora.MUSHROOM.get();
        var bud = Flora.MUSHROOM.get().defaultBlockState();
        level.setBlock(root.below(), Blocks.DIRT.defaultBlockState(), 3);
        checkOffsets(level, root, Flora.SPROUT.get(), 4, 2);
        checkOffsets(level, root, Flora.FLOWER.get(), 4, 0);
        checkOffsets(level, root, Flora.MUSHROOM.get(), 3, 0);
        for (var vine : Flora.VINE.get().getStateDefinition().getPossibleStates())
            check(!vine.hasOffsetFunction(), "Vine alignment");
        level.setBlock(root, bud, 3);
        check(!mushroom.isValidBonemealTarget(level, root, bud), "Ordinary dirt");
        level.setBlock(root.below(), Flora.SOIL.get().defaultBlockState(), 3);
        check(mushroom.isValidBonemealTarget(level, root, bud), "Mycelium");
        int successes = 0;
        for (int i = 0; i < 10000; i++) if (mushroom.isBonemealSuccess(level, random, root, bud)) successes++;
        check(Math.abs(successes-4000) < 200, "Bone meal probability");
        level.setBlock(root.above(), Blocks.GLASS.defaultBlockState(), 3);
        mushroom.performBonemeal(level, random, root, bud);
        check(level.getBlockState(root).is(Flora.MUSHROOM.get()) && level.getBlockState(root.above()).is(Blocks.GLASS),
            "Failed growth must preserve the scene");
        level.setBlock(root.above(), Blocks.AIR.defaultBlockState(), 3);
        for (int kind = 0; kind < 3; kind++) {
            var p = root.east(32*kind);
            for (int dx : new int[]{-12,0,12}) for (int dz : new int[]{-12,0,12}) level.getChunkAt(p.offset(dx,0,dz));
            level.setBlock(p.below(), Flora.SOIL.get().defaultBlockState(), 3);
            level.setBlock(p, bud, 3);
            check(MushroomPlan.grow(level, p, random, kind, true), "Grow " + kind);
            check(level.getBlockState(p).is(Flora.STEM.get()), "Missing stem");
            int h = 0;
            for (int y = 0; y < 30; y++) {
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                    if (level.getBlockState(p.offset(dx,y,dz)).is(Flora.CAP.get())) h = y+1;
            }
            check(h >= new int[]{4,7,15}[kind] && h <= new int[]{7,12,28}[kind], "Height " + kind);
        }
        var cap = root.above(50);
        level.setBlock(cap, Flora.CAP.get().defaultBlockState(), 3);
        check(level.getBlockState(cap).getLightEmission(level,cap) == 12, "Exposed gills");
        level.setBlock(cap.below(), Blocks.STONE.defaultBlockState(), 3);
        check(level.getBlockState(cap).getLightEmission(level,cap) == 7, "Covered gills");
        level.setBlock(cap.below(), Flora.VINE.get().defaultBlockState(), 3);
        check(level.getBlockState(cap).getLightEmission(level,cap) == 12, "Vines over gills");
        check(level.getBlockState(cap.below()).getLightEmission(level,cap.below()) == 6, "Glowing vine tip");
        level.setBlock(cap.below(2), Flora.VINE.get().defaultBlockState(), 3);
        check(level.getBlockState(cap.below()).getLightEmission(level,cap.below()) == 0, "Unlit vine stem");
        check(level.getBlockState(cap.below(2)).getLightEmission(level,cap.below(2)) == 6, "New vine tip");
        level.removeBlock(cap, false);
        check(level.isEmptyBlock(cap.below()), "Unsupported vine");
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++)
            level.setBlock(cap.offset(x,-1,z), Flora.SOIL.get().defaultBlockState(), 3);
        ((BonemealableBlock) Flora.SOIL.get()).performBonemeal(level, random, cap.below(), level.getBlockState(cap.below()));
        int plants = 0;
        for (var pos : BlockPos.betweenClosed(cap.offset(-5,0,-5),cap.offset(5,0,5)))
            if (!level.isEmptyBlock(pos)) plants++;
        check(plants > 0, "Mycelium patch");
        var silk = new ItemStack(Items.SHEARS);
        silk.enchant(level.registryAccess().holderOrThrow(Enchantments.SILK_TOUCH), 1);
        for (var item : Flora.items()) {
            if (item == Flora.STEW.get() || item == Flora.SPORE_DUST.get()) continue;
            var block = Block.byItem(item);
            var drops = Block.getDrops(block.defaultBlockState(), level, root, null, null, silk);
            check(drops.size() == 1 && drops.getFirst().is(item) && drops.getFirst().getCount() == 1, "Silk " + item);
            var bare = Block.getDrops(block.defaultBlockState(), level, root, null);
            if (block == Flora.VINE.get() || block == Flora.SPROUT.get()) {
                check(bare.isEmpty(), "Hand harvest " + item);
                var cut = Block.getDrops(block.defaultBlockState(), level, root, null, null, new ItemStack(Items.SHEARS));
                check(cut.size() == 1 && cut.getFirst().is(item), "Shears " + item);
            } else if (block == Flora.CAP.get()) {
                // A zero roll can leave an empty stack in Block.getDrops on 1.21.1.
                check(bare.size() <= 2 && bare.stream().allMatch(stack -> stack.isEmpty()
                    || (stack.is(Flora.SPORE_DUST.get()) && stack.getCount() == 1)
                    || (stack.is(Flora.MUSHROOM.get().asItem()) && stack.getCount() <= 2)), "Cap loot " + bare);
            } else {
                check(bare.size() == 1 && bare.getFirst().is(block == Flora.SOIL.get() ? Items.DIRT : item), "Loot " + item);
            }
        }
    }

    private static void checkPatches(ServerLevel level) {
        var origin = new BlockPos(-96, 0, -96);
        var random = RandomSource.create(8293);
        for (int y : new int[]{72, 160}) {
            for (var p : BlockPos.betweenClosed(origin.offset(-7,y,-7), origin.offset(22,y,22)))
                level.setBlock(p, Flora.SOIL.get().defaultBlockState(), 2);
        }
        // Fully generated test chunks no longer carry the generation-time heightmap.
        Heightmap.primeHeightmaps(level.getChunkAt(origin), java.util.EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG));
        GroveFeature.plantLayer(level, origin, false, random, new GroveDensity.Cover(0, 0, 4, -1));
        GroveFeature.plantLayer(level, origin, true, random, new GroveDensity.Cover(0, 2, 0, 1));
        for (int y : new int[]{73, 161}) {
            int count = 0;
            for (var p : BlockPos.betweenClosed(origin.offset(-7,y,-7), origin.offset(22,y,22))) {
                var state = level.getBlockState(p);
                if (state.isAir()) continue;
                check(state.is(y == 73 ? Flora.MUSHROOM.get() : Flora.FLOWER.get()), "Wrong vegetation layer");
                count++;
            }
            check(count > 0 && (y != 73 || count <= 36), "Unexpected cluster size " + count);
        }
    }

    private static void checkGroundCover(long seed) {
        var r = RandomSource.create(82741);
        for (boolean sky : new boolean[]{false, true}) {
            int flowers = 0, mushrooms = 0;
            double grass = 0;
            for (int i = 0; i < 50000; i++) {
                int x = r.nextInt(4000)*16 - 31992, z = r.nextInt(4000)*16 - 31992;
                var cover = GroveDensity.cover(seed, x, z, 0, sky);
                if (cover.accent() >= 0.5) flowers++;
                if (cover.accent() <= -0.5) mushrooms++;
                if (cover.accent() == 1) check(cover.mushrooms() == 0, "Mushrooms in flower core");
                if (cover.accent() == -1) check(cover.flowers() == 0, "Flowers in mushroom core");
                grass += cover.grass();
            }
            int target = sky ? 7500 : 4000;
            System.out.println("Flora cover sky=" + sky + " flowers=" + flowers + " mushrooms=" + mushrooms
                + " grass patches=" + grass/50000);
            check(Math.abs(flowers-target) < 500 && Math.abs(mushrooms-target) < 500, "Special areas");
            check(Math.abs(grass/50000 - (sky ? 12.75 : 9.2)) < 0.4, "Grass density");
        }
        int[] chance = {15,30,50,80};
        for (int kind = 0; kind < chance.length; kind++) {
            for (int roll = 0; roll < 100; roll++)
                check(GroveDensity.companions(kind, roll) == (roll < chance[kind]), "Companion chance");
        }
    }

    private static void checkOffsets(ServerLevel level, BlockPos root, Block plant, int radiusPx, int dropPx) {
        var state = plant.defaultBlockState();
        var placement = new DirectionalPlaceContext(level, root, Direction.DOWN, new ItemStack(plant), Direction.UP);
        check(plant.getStateForPlacement(placement) == state, "Placement state " + plant);
        var bounds = Block.box(3, 0, 3, 13, 11, 13).bounds();
        var initial = state.getOffset(level, root);
        var range = new AABB(initial, initial);
        for (var pos : BlockPos.betweenClosed(root.offset(-8, 0, -8), root.offset(7, 0, 7))) {
            var offset = state.getOffset(level, pos);
            range = range.minmax(new AABB(offset, offset));
            check(offset.equals(state.getOffset(level, pos)), "Unstable offset " + plant);
            check(state.getShape(level, pos).bounds().equals(bounds.move(offset)), "Selection box " + plant);
            check(state.getCollisionShape(level, pos).isEmpty(), "Plant collision " + plant);
        }
        double radius = radiusPx / 16.0;
        var expected = new AABB(-radius, -dropPx / 16.0, -radius, radius, 0, radius);
        check(range.equals(expected), "Offset range " + plant + " " + range);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }
}
