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
    private final int head, intake, width, channelEnd, drop;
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
        width = plan.city.declining || plan.size == ChamberPlan.Size.SMALL ? 0 : 1;
        drop = plan.city.declining ? (plan.pool>=5 ? 2 : 1) : 0;
        channelEnd = (int) (plan.radius * 0.34);
    }

    // Each tier ends with a vertical sheet. Channel sidewalls follow the same profile.
    private int channelHeight(int z) {
        if (plan.city.layout!=CityPlan.Layout.TERRACES || plan.city.declining) return head;
        int span=intake-3-plan.pool;
        if (span<3) return head;
        int steps=Math.min(3,span/3);
        int tier=Math.clamp((z-plan.pool)*(steps+1)/span,0,steps);
        return head-(steps-tier)*Math.max(1,(head-3)/(steps+1));
    }

    void decorate(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int floor, int roof) {
        double distance = Math.hypot(x, z);
        int ax = Math.abs(x), az = Math.abs(z);
        int channel=channelHeight(z);
        boolean pool = distance <= plan.pool || (overgrown && distance<plan.pool+2+plan.sample(x,z,932)*2);
        boolean culvert = az == 0 && ax <= channelEnd;
        boolean rim = distance < plan.pool + 1.2 || az <= 1 && ax <= channelEnd + 1;
        BlockState brick = (dry || overgrown) && plan.sample(x, z, 31) < 0.4
            ? (dry ? Blocks.CRACKED_STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS).defaultBlockState()
            : Blocks.STONE_BRICKS.defaultBlockState();

        if (pool || culvert || rim) {
            // Shallow ledges at the edge lead out of the basin. Carve through terrace lips.
            int depth = pool ? Math.clamp(1 + (int)(plan.pool-distance),1,5) : culvert ? 1 : 0;
            boolean dryBranch=drop>0 && culvert && !pool && x<0;
            if (drop>0 && culvert && !pool && !dryBranch) depth+=drop;
            if (dry && pool && plan.sample(x,z,88)<.24)
                brick=(plan.sample(x,z,89)<.65 ? Blocks.GRAVEL : Blocks.SANDSTONE).defaultBlockState();
            // Expose the old stone waterline while keeping the eastern channel connected.
            if (drop>0 && pool && ((az==0 && x>0) || (x==0 && z==plan.pool-1)))
                depth=Math.max(depth,drop+1);
            for (int y = base - depth; y <= floor; y++) {
                var block = y == base - depth ? brick : y <= base-drop && !dryBranch ? juice : Blocks.CAVE_AIR.defaultBlockState();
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

        if (dry && !pool && !rim && !culvert && plan.sample(x,z,87)<.016)
            level.setBlock(pos.setY(floor+1), Blocks.GLOW_LICHEN.defaultBlockState()
                .setValue(BlockStateProperties.DOWN,true),2);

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
            for (int y = 1-drop; y < channel; y++) level.setBlock(pos.setY(base + y), falling, 2);
            if (!dry) level.setBlock(pos.setY(base + channel),
                GlowJuice.FLOWING.get().getFlowing(6, false).createLegacyBlock(), 2);
            floor = base + channel;
            clearance = 1;
        } else if (z >= plan.pool && z <= intake + 3) {
            int half = z >= intake - 3 ? width + 2 : width;
            boolean wall = ax == half + 1 || z == intake + 3 || (z == intake - 3 && ax > width);
            if (ax <= half + 1) {
                if (z >= intake - 3 || (ax == width + 1 && (z - plan.pool) % 6 == 0)) {
                    for (int y = floor + 1; y < base + channel - 1; y++) level.setBlock(pos.setY(y), brick, 2);
                }
                level.setBlock(pos.setY(base + channel - 1), brick, 2);
                int next=channelHeight(z+1);
                if (next>channel) {
                    for(int h=channel+1;h<=next;h++) level.setBlock(pos.setY(base+h),
                        wall ? brick : dry ? juice : GlowJuice.FLOWING.get().getFlowing(8,true).createLegacyBlock(),2);
                }
                level.setBlock(pos.setY(base + channel), wall ? brick : juice, 2);
                floor = base + next;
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
                double chance=plan.city.declining ? (tip ? .34 : .12) : (tip ? .78 : .35);
                if (dry) chance=tip ? .65 : .15;
                boolean berries = plan.sample(x, z, 100 + i) < chance;
                level.setBlock(pos.setY(roof - i), vine.setValue(BlockStateProperties.BERRIES, berries), 2);
            }
        } else if (roof - floor > 3 && plan.sample(x, z, 85) < (dry ? .021 : .08)) {
            level.setBlock(pos.setY(roof - 1),
                Blocks.GLOW_LICHEN.defaultBlockState().setValue(BlockStateProperties.UP, true), 2);
        }
    }
}
