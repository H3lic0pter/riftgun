package dev.riftgun.adventure;

import dev.riftgun.data.Destination;
import dev.riftgun.data.PortalPlayerData;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import dev.riftgun.service.VanillaDestinationSafetyInspector;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.levelgen.Heightmap;

public final class AdventureLanding {
    private static final VanillaDestinationSafetyInspector SAFETY = new VanillaDestinationSafetyInspector();
    private static final TagKey<Block> UNSAFE = TagKey.create(Registries.BLOCK,
        DimensionIds.parse("riftgun:unsafe_adventure_landing"));
    private static final UUID PROBE = new UUID(0, 0);
    private AdventureLanding() {}

    public static int radius(AdventureDimensions.Definition def, int attempts, int budget) {
        return attempts < (budget + 1) / 2 ? def.searchRadius() : def.maximumSearchRadius();
    }

    /** Inspect only the exposed surface of the prepared column. Never tunnel down through liquid. */
    public static BlockPos inspect(ServerLevel level, int x, int z) {
        var feet = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
        return inspectFeet(level, feet);
    }

    public static BlockPos inspectShade(ServerLevel level,int x,int z) {
        int top=level.getHeight(Heightmap.Types.MOTION_BLOCKING,x,z);
        var pos=new BlockPos.MutableBlockPos();
        // Only the first sheltered floor under the roof, never descend into the city.
        for (int y=top-2; y>=top-12 && !level.isOutsideBuildHeight(pos.set(x,y,z)); y--) {
            if (!level.getBlockState(pos).isAir()) continue;
            if (level.getBlockState(pos.below()).isAir()) continue;
            if (dev.riftgun.scorched.Sunlight.exposed(level,x+.5,y+1.62,z+.5)) return null;
            return inspectFeet(level,pos.immutable());
        }
        return null;
    }

    private static BlockPos inspectFeet(ServerLevel level,BlockPos feet) {
        int x=feet.getX(),z=feet.getZ();
        if (!level.getWorldBorder().isWithinBounds(feet) || level.isOutsideBuildHeight(feet.above())
                || level.isOutsideBuildHeight(feet.below())) return null;
        var below = feet.below();
        var ground = level.getBlockState(below);
        if (!ground.isFaceSturdy(level, below, Direction.UP) || !ground.getFluidState().isEmpty()
                || ground.is(UNSAFE) || ground.is(BlockTags.LEAVES)
                || ground.is(Blocks.MAGMA_BLOCK) || ground.is(Blocks.CACTUS) || CampfireBlock.isLitCampfire(ground)
                || ground.is(Blocks.POWDER_SNOW)) return null;
        for (var pos : new BlockPos[]{feet, feet.above()}) {
            var state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty() || state.is(Blocks.SWEET_BERRY_BUSH)
                    || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.COBWEB)) return null;
        }
        var probe = new Destination(PROBE, "", PortalPlayerData.DEFAULT_GROUP_ID, level.dimension(),
            x + 0.5, feet.getY(), z + 0.5, 0, 0, 0, false);
        return SAFETY.inspect(level, probe).safe() ? feet : null;
    }
}
