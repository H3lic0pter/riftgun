package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.scorched.fluid.GlowJuice;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** No neighbor reads. Every column owns its lining, liquid, vegetation and air space. */
final class ChamberGarden {
    private final ChamberPlan plan;
    private final int base;
    private final int head, intake, width, channelEnd;
    private final boolean dry, overgrown;
    private final BlockState juice;

    ChamberGarden(ChamberPlan plan, int base) {
        this.plan = plan;
        this.base = base;
        dry = plan.state == ChamberPlan.State.DEAD;
        overgrown = plan.state == ChamberPlan.State.ABANDONED;
        juice = dry ? Blocks.CAVE_AIR.defaultBlockState() : GlowJuice.BLOCK.get().defaultBlockState();
        head = (plan.tiers - 1) * plan.step + 3;
        intake = (int) (plan.radius * 0.56);
        width = plan.size == ChamberPlan.Size.SMALL ? 0 : 1;
        channelEnd = (int) (plan.radius * 0.34);
    }

    void decorate(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int floor, int roof) {
        double distance = Math.hypot(x, z);
        int ax = Math.abs(x), az = Math.abs(z);
        boolean pool = distance <= plan.pool;
        boolean culvert = az == 0 && ax <= channelEnd;
        boolean rim = distance < plan.pool + 1.2 || az <= 1 && ax <= channelEnd + 1;
        BlockState brick = (dry || overgrown) && plan.sample(x, z, 31) < 0.4
            ? (dry ? Blocks.CRACKED_STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS).defaultBlockState()
            : Blocks.STONE_BRICKS.defaultBlockState();

        if (pool || culvert || rim) {
            // Shallow ledges at the edge lead out of the basin. Carve through terrace lips.
            int depth = pool ? Math.min(5, 1 + (int) (plan.pool - distance)) : culvert ? 1 : 0;
            for (int y = base - depth; y <= floor; y++) {
                var block = y == base - depth ? brick : y <= base ? juice : Blocks.CAVE_AIR.defaultBlockState();
                level.setBlock(pos.setY(y), block, 2);
            }
            floor = base;
        } else if (!dry) {
            double wet = Math.min(distance - plan.pool, Math.hypot(Math.max(0, ax - channelEnd), az));
            double roll = plan.sample(x, z, 75);
            if (wet <= 2.8 || (overgrown && roll < 0.32)) {
                level.setBlock(pos.setY(floor), Blocks.MOSS_BLOCK.defaultBlockState(), 2);
                if (roll < 0.65) level.setBlock(pos.setY(floor + 1),
                    (roll < 0.09 ? Blocks.FERN : Blocks.MOSS_CARPET).defaultBlockState(), 2);
            } else if (wet < 6 && roll < 0.35) {
                level.setBlock(pos.setY(floor + 1), Blocks.MOSS_CARPET.defaultBlockState(), 2);
            } else if (wet < 10 && roll < 0.14) {
                level.setBlock(pos.setY(floor + 1),
                    Blocks.GLOW_LICHEN.defaultBlockState().setValue(BlockStateProperties.DOWN, true), 2);
            }
        }

        // Light the lower terraces independently of the height of the canopy.
        // Stagger recessed lamps so there are no long dark strips between pillars.
        if (plan.city.occupied && !pool && !culvert && !rim && z % 6 == 0
                && Math.floorMod(x + Math.floorDiv(z,6)*3, 7)==0) {
            level.setBlock(pos.setY(floor), Blocks.OCHRE_FROGLIGHT.defaultBlockState(), 2);
        }

        // A raised header tank feeds the central pool. Keep vertical sheets flowing, never stacked sources.
        int clearance = pool || culvert ? 1 : 4;
        int lip = plan.pool - 1;
        if (z == lip && ax <= width) {
            var falling = dry ? juice : GlowJuice.FLOWING.get().getFlowing(8, true).createLegacyBlock();
            for (int y = 1; y < head; y++) level.setBlock(pos.setY(base + y), falling, 2);
            if (!dry) level.setBlock(pos.setY(base + head),
                GlowJuice.FLOWING.get().getFlowing(6, false).createLegacyBlock(), 2);
            floor = base + head;
            clearance = 1;
        } else if (z >= plan.pool && z <= intake + 3) {
            int half = z >= intake - 3 ? width + 2 : width;
            boolean wall = ax == half + 1 || z == intake + 3 || (z == intake - 3 && ax > width);
            if (ax <= half + 1) {
                if (z >= intake - 3 || (ax == width + 1 && (z - plan.pool) % 6 == 0)) {
                    for (int y = floor + 1; y < base + head - 1; y++) level.setBlock(pos.setY(y), brick, 2);
                }
                level.setBlock(pos.setY(base + head - 1), brick, 2);
                level.setBlock(pos.setY(base + head), wall ? brick : juice, 2);
                floor = base + head;
                clearance = wall ? 3 : 1;
            }
        }

        int length = Canopy.length(plan, x, z, roof - floor - clearance);
        if (length > 0) {
            if (!dry && plan.sample(x, z, 80) < 0.68)
                level.setBlock(pos.setY(roof), Blocks.MOSS_BLOCK.defaultBlockState(), 2);
            for (int i = 1; i <= length; i++) {
                boolean tip = i == length;
                var vine = tip ? Blocks.CAVE_VINES.defaultBlockState().setValue(BlockStateProperties.AGE_25, 25)
                    : Blocks.CAVE_VINES_PLANT.defaultBlockState();
                boolean berries = !dry && plan.sample(x, z, 100 + i) < (tip ? 0.78 : 0.35);
                level.setBlock(pos.setY(roof - i), vine.setValue(BlockStateProperties.BERRIES, berries), 2);
            }
        } else if (!dry && roof - floor > 3 && plan.sample(x, z, 85) < 0.08) {
            level.setBlock(pos.setY(roof - 1),
                Blocks.GLOW_LICHEN.defaultBlockState().setValue(BlockStateProperties.UP, true), 2);
        }
    }
}
