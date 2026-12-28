package dev.riftgun.scorched.relic;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Four-block grid clipped to Manhattan radius 12, including the source itself. */
final class SolarLight extends Block {
    private static final List<BlockPos> OFFSETS=new ArrayList<>();
    static {
        for(int x=-12;x<=12;x+=4) for(int z=-12;z<=12;z+=4)
            if ((x!=0||z!=0) && Math.abs(x)+Math.abs(z)<=12) OFFSETS.add(new BlockPos(x,0,z));
    }
    //? if <1.21.11 {
    SolarLight() {
        super(Properties.of().noCollission().noOcclusion().replaceable().instabreak().noLootTable()
    //?} else {
    /*SolarLight(net.minecraft.resources.Identifier id) {
        super(Properties.of().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,id)).noCollision().noOcclusion().replaceable().instabreak().noLootTable()
    *///?}
            .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).lightLevel(s->15));
    }
    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,BlockGetter world,
            BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    //? if <1.21.11 {
    @Override protected boolean propagatesSkylightDown(BlockState s,BlockGetter level,BlockPos p) { return true; }
    //?} else {
    /*@Override protected boolean propagatesSkylightDown(BlockState s) { return true; }
    *///?}
    // A replaceable block still fails the vanilla isEmptyBlock test above these plants.
    private static boolean growingTip(BlockState s) {
        var block=s.getBlock();
        return block instanceof CactusBlock || block instanceof SugarCaneBlock
            || block instanceof BambooStalkBlock || block instanceof BambooSaplingBlock;
    }
    //? if <1.21.11 {
    @Override protected BlockState updateShape(BlockState state,net.minecraft.core.Direction side,
            BlockState neighbor,LevelAccessor world,BlockPos pos,BlockPos other) {
    //?} else {
    /*@Override protected BlockState updateShape(BlockState state,net.minecraft.world.level.LevelReader level,net.minecraft.world.level.ScheduledTickAccess ticks,
            BlockPos pos,net.minecraft.core.Direction side,BlockPos other,BlockState neighbor,net.minecraft.util.RandomSource random) {
    *///?}
        if (side==net.minecraft.core.Direction.DOWN && growingTip(neighbor)) return Blocks.AIR.defaultBlockState();
        //? if <1.21.11 {
        return super.updateShape(state,side,neighbor,world,pos,other);
        //?} else {
        /*return super.updateShape(state,level,ticks,pos,side,other,neighbor,random);
        *///?}
    }
    @Override protected void onPlace(BlockState s,Level level,BlockPos at,BlockState old,boolean moved) {
        //? if <1.21.11 {
        if (!level.isClientSide) level.scheduleTick(at,this,500+Math.floorMod(at.hashCode(),100));
        //?} else {
        /*if (!level.isClientSide()) level.scheduleTick(at,this,500+Math.floorMod(at.hashCode(),100));
        *///?}
    }
    @Override protected void tick(BlockState s,ServerLevel level,BlockPos p,RandomSource rng) {
        if (!growingTip(level.getBlockState(p.below())) && needed(level,p,null)) level.scheduleTick(p,this,600);
        else level.removeBlock(p,false);
    }
    private static boolean needed(ServerLevel level,BlockPos p,BlockPos exclude) {
        for(var delta:OFFSETS) {
            var at=p.offset(delta);
            if (at.equals(exclude) || !level.hasChunkAt(at)) continue;
            var s=level.getBlockState(at);
            if (s.is(Relics.SUN.get()) && s.getValue(SolarBlock.LIT) && s.getValue(SolarBlock.LOCK)==0
                    && SolarField.clear(level,Vec3.atCenterOf(at),Vec3.atCenterOf(p))) return true;
        }
        return false;
    }
    static void project(ServerLevel level,BlockPos at,boolean lit) {
        var source=Vec3.atCenterOf(at);
        for(var delta:OFFSETS) {
            var p=at.offset(delta);
            if (!level.hasChunkAt(p)) continue;
            var s=level.getBlockState(p);
            boolean ours=s.is(Relics.LIGHT.get());
            if (!ours && (!lit || !s.isAir() || s.hasBlockEntity())) continue;
            if (lit && growingTip(level.getBlockState(p.below()))) {
                if (ours) level.removeBlock(p,false);
                continue;
            }
            if (lit && SolarField.clear(level,source,Vec3.atCenterOf(p))) {
                if (!ours) level.setBlock(p,Relics.LIGHT.get().defaultBlockState(),Block.UPDATE_CLIENTS);
            } else if (ours && !needed(level,p,at)) level.removeBlock(p,false);
        }
    }
}
