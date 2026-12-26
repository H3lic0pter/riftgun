package dev.riftgun.scorched;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class BerryTable extends Block {
    public BerryTable(Properties properties) { super(properties); }

    @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        var vine = level.getBlockState(pos.above());
        if (vine.is(Blocks.CAVE_VINES) && !vine.getValue(BlockStateProperties.BERRIES))
            level.setBlock(pos.above(), vine.setValue(BlockStateProperties.BERRIES,true),3);
    }
}
