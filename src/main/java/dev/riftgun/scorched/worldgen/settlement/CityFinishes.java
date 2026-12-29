package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.scorched.CityContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Live previews are built in tiles. Resolve neighbours once all the tiles exist. */
public final class CityFinishes {
    private record Bed(BlockPos position, BlockState state) {}
    private final List<Bed> beds = new ArrayList<>();
    private final List<BlockPos> bars = new ArrayList<>();

    public void record(BlockPos pos, BlockState state) {
        if (state.is(Blocks.IRON_BARS)) bars.add(pos.immutable());
        else if (state.is(CityContent.BED.get())) beds.add(new Bed(pos.immutable(),state));
    }

    public void finish(WorldGenLevel level) {
        // Excavating the next tile can clear one end of a bed across the boundary.
        for (var bed : beds) if (level.isEmptyBlock(bed.position()))
            level.setBlock(bed.position(),bed.state(),Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        for (var pos : bars) {
            var state=level.getBlockState(pos);
            if (!state.is(Blocks.IRON_BARS)) continue;
            var joined=Block.updateFromNeighbourShapes(state,level,pos);
            if (joined!=state) level.setBlock(pos,joined,Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}
