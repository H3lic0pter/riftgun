package dev.riftgun.scorched.relic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

/** The relic and the salvaged frame occupy the same shallow, waterloggable footprint. */
class StarMirror extends Block implements SimpleWaterloggedBlock {
    private static final VoxelShape SHAPE = Shapes.or(box(3,0,0,13,2,16), box(0,0,3,16,2,13),
        box(1,0,2,15,2,14), box(2,0,1,14,2,15));

    StarMirror(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED,false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override protected VoxelShape getShape(BlockState s,BlockGetter level,BlockPos p,CollisionContext context) {
        return SHAPE;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATERLOGGED,
            context.getLevel().getFluidState(context.getClickedPos()).getType()==Fluids.WATER);
    }

    @Override protected FluidState getFluidState(BlockState s) {
        return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(s);
    }

    //? if <1.21.11 {
    @Override protected BlockState updateShape(BlockState s,Direction side,BlockState neighbor,
            LevelAccessor level,BlockPos pos,BlockPos other) {
        if (s.getValue(WATERLOGGED)) level.scheduleTick(pos,Fluids.WATER,Fluids.WATER.getTickDelay(level));
        return super.updateShape(s,side,neighbor,level,pos,other);
    //?} else {
    /*@Override protected BlockState updateShape(BlockState s,net.minecraft.world.level.LevelReader level,net.minecraft.world.level.ScheduledTickAccess ticks,
            BlockPos pos,net.minecraft.core.Direction side,BlockPos other,BlockState neighbor,net.minecraft.util.RandomSource random) {
        if (s.getValue(WATERLOGGED)) ticks.scheduleTick(pos,Fluids.WATER,Fluids.WATER.getTickDelay(level));
        return super.updateShape(s,level,ticks,pos,side,other,neighbor,random);
    *///?}
    }

    // Both mirrors project stars. Only the naturally generated block is eligible for bottling.
    static final class Projecting extends StarMirror implements EntityBlock {
        Projecting(Properties properties) {
            super(properties);
        }
        @Override public void animateTick(BlockState s,Level level,BlockPos p,RandomSource rng) {
            if (rng.nextInt(24)!=0) return;
            double height = level.getFluidState(p.above()).isSource() ? 1.94 : s.getValue(WATERLOGGED) ? .94 : .22;
            level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,
                p.getX()+rng.nextDouble(),p.getY()+height,p.getZ()+rng.nextDouble(),0,.01,0);
        }
        @Override public SolarDevice newBlockEntity(BlockPos p,BlockState s) {
            return new SolarDevice(p,s);
        }
    }
}
