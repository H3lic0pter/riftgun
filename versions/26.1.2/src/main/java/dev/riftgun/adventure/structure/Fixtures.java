package dev.riftgun.adventure.structure;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Fixtures {
    static final class Grate extends Block {
        static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
        private static final VoxelShape LOW = box(0,0,0,16,3,16), HIGH = box(0,13,0,16,16,16);
        Grate(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(HALF); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction d = c.getClickedFace();
            boolean top = d == Direction.DOWN || d != Direction.UP && c.getClickLocation().y - c.getClickedPos().getY() > 0.5;
            return defaultBlockState().setValue(HALF, top ? Half.TOP : Half.BOTTOM);
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext c) {
            return s.getValue(HALF) == Half.TOP ? HIGH : LOW;
        }
    }

    // The fixture faces away from its backing surface. All models start facing north.
    private static VoxelShape face(Direction d, int inset, int depth) {
        int a = inset, b = 16 - inset, t = 16 - depth;
        return switch (d) {
            case NORTH -> Block.box(a,a,t,b,b,16);
            case SOUTH -> Block.box(a,a,0,b,b,depth);
            case WEST -> Block.box(t,a,a,16,b,b);
            case EAST -> Block.box(0,a,a,depth,b,b);
            case UP -> Block.box(a,0,a,b,depth,b);
            case DOWN -> Block.box(a,t,a,b,16,b);
        };
    }

    static final class Lamp extends Block {
        static final EnumProperty<Direction> FACE = BlockStateProperties.FACING;
        static final BooleanProperty POWER = BlockStateProperties.POWERED;
        static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, 2);
        static final int BROKEN = 1, FLICKER = 2;

        Lamp(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(FACE, Direction.UP).setValue(POWER, false).setValue(WEAR, 0));
        }
        static boolean lit(BlockState s) { return !s.getValue(POWER) && s.getValue(WEAR) != BROKEN; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACE, POWER, WEAR);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACE, c.getClickedFace())
                .setValue(POWER, c.getLevel().hasNeighborSignal(c.getClickedPos()));
        }
        @Override protected void neighborChanged(BlockState s, Level l, BlockPos p, Block b, net.minecraft.world.level.redstone.Orientation source, boolean moving) {
            if (!l.isClientSide() && l.hasNeighborSignal(p) != s.getValue(POWER))
                l.setBlock(p, s.cycle(POWER), Block.UPDATE_CLIENTS);
        }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACE, r.rotate(s.getValue(FACE))); }
        @Override protected BlockState mirror(BlockState s, Mirror m) { return s.setValue(FACE, m.mirror(s.getValue(FACE))); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext c) {
            return face(s.getValue(FACE), 2, 12);
        }
        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            if (lit(s) && s.getValue(WEAR) == FLICKER && r.nextInt(3) == 0)
                l.addParticle(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                    p.getX()+0.5, p.getY()+0.12, p.getZ()+0.5, 0, -0.07, 0);
        }
    }

    static final class Plaque extends HorizontalDirectionalBlock {
        private static final MapCodec<Plaque> CODEC = simpleCodec(Plaque::new);
        Plaque(Properties p) { super(p); }
        @Override protected MapCodec<? extends Plaque> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext c) {
            return face(s.getValue(FACING), 0, 1);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction d = c.getClickedFace();
            if (d.getAxis().isVertical()) return null;
            BlockState s = defaultBlockState().setValue(FACING, d);
            return s.canSurvive(c.getLevel(), c.getClickedPos()) ? s : null;
        }
        @Override protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
            Direction d = s.getValue(FACING);
            return l.getBlockState(p.relative(d.getOpposite())).isFaceSturdy(l, p.relative(d.getOpposite()), d);
        }
        @Override protected BlockState updateShape(BlockState s, LevelReader l, net.minecraft.world.level.ScheduledTickAccess ticks,
                BlockPos p, Direction d, BlockPos q, BlockState n, RandomSource random) {
            return d == s.getValue(FACING).getOpposite() && !s.canSurvive(l,p) ? Blocks.AIR.defaultBlockState() : s;
        }
    }

    private Fixtures() {}
}
