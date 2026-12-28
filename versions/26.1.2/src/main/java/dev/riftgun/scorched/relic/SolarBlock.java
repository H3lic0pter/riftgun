package dev.riftgun.scorched.relic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;

public final class SolarBlock extends Block implements EntityBlock {
    public static final BooleanProperty LIT=BlockStateProperties.LIT;
    // Sun stores one bit per remaining lock. Lenses store their own single bit.
    public static final IntegerProperty LOCK=IntegerProperty.create("locks",0,7);
    private final boolean lens;
    SolarBlock(net.minecraft.resources.Identifier id,boolean lens) {
        super(Properties.of().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,id)).strength(.8f,3600000).pushReaction(PushReaction.BLOCK).noOcclusion()
            .sound(SoundType.COPPER).lightLevel(s->s.getValue(LIT)?15:0));
        this.lens=lens;
        registerDefaultState(defaultBlockState().setValue(LOCK,0).setValue(LIT,!lens));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(LIT,LOCK); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(LIT,!lens && !ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }
    @Override public void setPlacedBy(Level l,BlockPos p,BlockState s,LivingEntity who,ItemStack stack) {
        if (!lens && s.getValue(LIT) && who instanceof ServerPlayer player) RelicEvents.lit(player,p);
    }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) { return new SolarDevice(p,s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type) {
        if (l.isClientSide() || type!=Relics.DEVICE.get()) return null;
        return (world,p,state,be)->((SolarDevice)be).tick((ServerLevel)world,state);
    }
    @Override protected float getDestroyProgress(BlockState s,Player player,BlockGetter w,BlockPos p) {
        return !lens && s.getValue(LOCK)!=0?0:super.getDestroyProgress(s,player,w,p);
    }
    @Override public boolean onDestroyedByPlayer(BlockState s,Level l,BlockPos p,Player player,ItemStack tool,boolean harvest,FluidState fluid) {
        if (!lens && !player.isCreative() && s.getValue(LOCK)!=0) return false;
        // Removal invalidates the block entity. Keep its link, but only credit a successful break.
        var device=lens && s.getValue(LOCK)!=0 && !l.isClientSide() ? l.getBlockEntity(p) : null;
        boolean removed=super.onDestroyedByPlayer(s,l,p,player,tool,harvest,fluid);
        if (removed && device instanceof SolarDevice link && player instanceof ServerPlayer user)
            link.dismantled(user,s);
        return removed;
    }
    @Override public boolean canEntityDestroy(BlockState s,BlockGetter l,BlockPos p,Entity entity) {
        return s.getValue(LOCK)==0 && super.canEntityDestroy(s,l,p,entity);
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState s) { return !lens; }
    @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos p,net.minecraft.core.Direction side) { return s.getValue(LIT)?15:0; }
    @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block block,net.minecraft.world.level.redstone.Orientation orientation,boolean moving) {
        if (!lens && !l.isClientSide() && s.getValue(LOCK)==0 && l.getBlockEntity(p) instanceof SolarDevice device)
            device.checkPower((ServerLevel)l,s,s.getValue(LIT) ? null : input((ServerLevel)l,p,block,orientation));
    }

    // Modern neighbour notifications omit the source position. Only accept a
    // matching adjacent signal, or the position of a switch just removed.
    static BlockPos input(ServerLevel level,BlockPos center,Block block,
            net.minecraft.world.level.redstone.Orientation orientation) {
        BlockPos found=null;
        for (var direction:net.minecraft.core.Direction.values()) {
            var pos=center.relative(direction);
            if (!level.hasChunkAt(pos)) continue;
            var state=level.getBlockState(pos);
            if (!state.is(block) && !state.isAir()) continue;
            if (RelicEvents.operator(level,pos)==null) continue;
            if (orientation!=null && direction==orientation.getFront().getOpposite()) return pos;
            if (found!=null) return null;
            found=pos;
        }
        return found;
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState s,ServerLevel world,BlockPos p,boolean moving) {
        if (!lens && s.getValue(LOCK)==0) {
            SolarField.index(world,p,false);
            SolarLight.project(world,p,false);
        }
        super.affectNeighborsAfterRemoval(s,world,p,moving);
    }
    @Override public void animateTick(BlockState s,Level l,BlockPos pos,RandomSource r) {
        if (s.getValue(LIT) && r.nextInt(4)==0) l.addParticle(net.minecraft.core.particles.ParticleTypes.SMALL_FLAME,
            pos.getX()+r.nextDouble(),pos.getY()+.85,pos.getZ()+r.nextDouble(),0,.02,0);
    }
}
