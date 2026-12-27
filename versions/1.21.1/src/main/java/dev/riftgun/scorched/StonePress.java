package dev.riftgun.scorched;

import dev.riftgun.scorched.fluid.GlowJuice;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class StonePress extends Block implements EntityBlock {
    public static final IntegerProperty FILL=IntegerProperty.create("fill",0,9);
    private static final VoxelShape SHAPE=Shapes.join(Shapes.block(),box(2,3,2,14,16,14),BooleanOp.ONLY_FIRST);
    StonePress(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FILL,0)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(FILL);
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext context) { return SHAPE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new PressInventory(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world,BlockState s,BlockEntityType<T> type) {
        if(world.isClientSide || type!=CityContent.INVENTORY.get()) return null;
        return (level,pos,state,be)->((PressInventory)be).process((ServerLevel)level,state);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack item,BlockState state,Level level,BlockPos pos,
            Player player,InteractionHand hand,BlockHitResult hit) {
        int fill=state.getValue(FILL);
        if(item.is(Items.GLOW_BERRIES) && fill<8) {
            if(!level.isClientSide) {
                item.consume(1,player);
                add(level,pos,state);
            }
        } else if(item.is(Items.BUCKET) && fill==9) {
            if(!level.isClientSide) {
                player.setItemInHand(hand,ItemUtils.createFilledResult(item,player,new ItemStack(GlowJuice.BUCKET.get())));
                empty(level,pos,state);
            }
        } else return super.useItemOn(item,state,level,pos,player,hand,hit);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected boolean triggerEvent(BlockState state,Level world,BlockPos pos,int id,int param) {
        if (id!=1) return super.triggerEvent(state,world,pos,id,param);
        if (world.isClientSide) dev.riftgun.client.render.TintableSplashParticle.pressSplash(pos,world.random);
        return true;
    }

    static void sound(Level level,BlockPos pos,SoundEvent sound,float pitch) {
        level.playSound(null,pos,sound,SoundSource.BLOCKS,.65f,pitch);
    }
    static void add(Level level,BlockPos pos,BlockState state) {
        int next=state.getValue(FILL)+1;
        level.setBlock(pos,state.setValue(FILL,next),3);
        sound(level,pos,next==8 ? SoundEvents.COMPOSTER_FILL_SUCCESS : SoundEvents.COMPOSTER_FILL,.9f);
    }
    static void empty(Level level,BlockPos pos,BlockState state) {
        level.setBlock(pos,state.setValue(FILL,0),3);
        sound(level,pos,SoundEvents.BUCKET_FILL,1);
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState s,Level level,BlockPos p) {
        int n=s.getValue(FILL);
        return n==9 ? 15 : n;
    }
    @Override protected void onRemove(BlockState s,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!s.is(next.getBlock()) && level.getBlockEntity(pos) instanceof PressInventory inventory)
            Containers.dropContents(level,pos,inventory);
        super.onRemove(s,level,pos,next,moving);
    }
}
