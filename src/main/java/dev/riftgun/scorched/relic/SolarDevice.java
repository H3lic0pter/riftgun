package dev.riftgun.scorched.relic;

import static dev.riftgun.scorched.relic.SolarBlock.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

public final class SolarDevice extends BlockEntity {
    private BlockPos coreOffset;
    // Older towers have the original layout and no depth data. Index 0 is the bottom lens.
    private static final int[] ORIGINAL_DEPTHS={26,18,10};
    private int[] depths=ORIGINAL_DEPTHS;

    public int depth(int layer) { return layer==3 ? 0 : depths[layer]; }

    /** Radius of the combined vertical beam immediately above this layer. */
    public static float radius(int locks,int layer) {
        return switch (Integer.bitCount(locks & ((1 << (layer+1))-1))) {
            case 1 -> .10f;
            case 2 -> .18f;
            case 3 -> .26f;
            default -> 0f;
        };
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        var tag=new CompoundTag();
        if (depths!=ORIGINAL_DEPTHS) tag.putIntArray("LensDepths",depths);
        return tag;
    }

    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    private long powerAt;
    private boolean draft;
    private java.util.UUID operator;
    private boolean pending,active,started;
    public SolarDevice(BlockPos at,BlockState s) { super(Relics.DEVICE.get(),at,s); }
    //? if <1.21.11 {
    @Override protected void saveAdditional(CompoundTag data,HolderLookup.Provider r) {
        super.saveAdditional(data,r);
    //?} else {
    /*@Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput data) {
        super.saveAdditional(data);
    *///?}
        if (depths!=ORIGINAL_DEPTHS) data.putIntArray("LensDepths",depths);
        if (draft) data.putBoolean("Draft",true);
        if (coreOffset!=null) data.putLong("CoreOffset",coreOffset.asLong());
    }
    //? if <1.21.11 {
    @Override protected void loadAdditional(CompoundTag data,HolderLookup.Provider r) {
        super.loadAdditional(data,r);
        var saved=data.getIntArray("LensDepths");
    //?} else {
    /*@Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput data) {
        super.loadAdditional(data);
        var saved=data.getIntArray("LensDepths").orElse(ORIGINAL_DEPTHS);
    *///?}
        depths=saved.length==3 && saved[0]<42 && saved[0]>saved[1] && saved[1]>saved[2] && saved[2]>0
            ? saved : ORIGINAL_DEPTHS;
        //? if <1.21.11 {
        draft=data.getBoolean("Draft");
        coreOffset=data.contains("CoreOffset")?BlockPos.of(data.getLong("CoreOffset")):null;
        //?} else {
        /*draft=data.getBooleanOr("Draft",false);
        coreOffset=data.getLong("CoreOffset").map(BlockPos::of).orElse(null);
        *///?}
    }
    private void forget() {
        if (active && level instanceof ServerLevel world) SolarField.index(world,worldPosition,false);
        started=active=false;
    }
    @Override public void setRemoved() { forget(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { forget(); }

    void checkPower(ServerLevel world,BlockState s,BlockPos from) {
        if (draft) return;
        boolean on=!world.hasNeighborSignal(worldPosition);
        if (s.getValue(LIT)==on) {
            pending=false;
            operator=null;
            return;
        }
        if (!pending && on) operator=RelicEvents.operator(world,from);
        if (world.getGameTime()<powerAt) { pending=true; return; }
        pending=false;
        powerAt=world.getGameTime()+20;
        // Block updates can synchronously feed back through comparators.
        var actor=operator;
        operator=null;
        if (!world.setBlockAndUpdate(worldPosition,s.setValue(LIT,on))) return;
        if (on && actor!=null && world.getPlayerByUUID(actor) instanceof ServerPlayer p)
            RelicEvents.lit(p,worldPosition);
        update(world,on);
    }
    private void update(ServerLevel world,boolean on) {
        active=on;
        SolarField.index(world,worldPosition,on);
        SolarLight.project(world,worldPosition,on);
    }
    void tick(ServerLevel world,BlockState s) {
        if (draft) return;
        if (s.is(Relics.LENS.get())) {
            if (s.getValue(LIT) && coreOffset!=null && world.getGameTime()%2==0) beams(world,s);
            return;
        }
        if (s.getValue(LOCK)!=0) {
            if (world.getGameTime()%2==0) column(world,s.getValue(LOCK));
            return;
        }
        if (!started || pending && world.getGameTime()>=powerAt) {
            started=true;
            checkPower(world,s,null);
            s=getBlockState();
        }
        if (active!=s.getValue(LIT)) update(world,!active);
        else if (active && (SolarField.dirty(world,worldPosition)
                || Math.floorMod(world.getGameTime()+worldPosition.hashCode(),200)==0))
            SolarLight.project(world,worldPosition,true);
    }
    void dismantled(ServerPlayer p,BlockState s) {
        if (coreOffset==null) return;
        //? if <1.21.11 {
        var world=p.serverLevel();
        //?} else {
        /*var world=p.level();
        *///?}
        var top=worldPosition.offset(coreOffset);
        if (!world.hasChunkAt(top)) return;
        var core=world.getBlockState(top);
        if (!core.is(Relics.SUN.get())) return;
        int left=core.getValue(LOCK)&~s.getValue(LOCK);
        if (left==core.getValue(LOCK)) return;
        world.setBlockAndUpdate(top,core.setValue(LOCK,left));
        world.playSound(null,worldPosition,SoundEvents.COPPER_TRAPDOOR_CLOSE,SoundSource.BLOCKS,1,.7f);
        //? if <1.21.11 {
        p.displayClientMessage(Component.translatable(left==0?"message.riftgun.unlocked":"message.riftgun.lens",3-Integer.bitCount(left)),true);
        //?} else {
        /*p.sendSystemMessage(Component.translatable(left==0?"message.riftgun.unlocked":"message.riftgun.lens",3-Integer.bitCount(left)),true);
        *///?}
        if (left==0) {
            world.playSound(null,top,SoundEvents.BEACON_ACTIVATE,SoundSource.BLOCKS,2,.6f);
            world.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,top.getX()+.5,top.getY()+.5,top.getZ()+.5,32,.5,.5,.5,.1);
        }
    }
    public static int count(BlockState s) { return Integer.numberOfTrailingZeros(s.getValue(LOCK))+1; }
    public static Vec3 ray(Level world,BlockPos p,int count,int i,float partial) {
        int period=280-40*count;
        double a=2*Math.PI*((world.getGameTime()%period+partial)/period+(double)i/count);
        Vec3 origin=Vec3.atCenterOf(p);
        Vec3 direction=new Vec3(Math.cos(a),0,Math.sin(a));
        // From the lens centre to the inside of each storey's wall, even across open windows.
        Vec3 delta=direction.scale(switch (count) {
            case 1 -> 6.5;
            case 2 -> 5.5;
            default -> 4.5;
        });
        Vec3 end=origin.add(delta);
        return BlockGetter.traverseBlocks(origin,end,world,(level,check)-> {
            if (check.equals(p)) return null;
            if (level.hasChunkAt(check)) {
                var state=level.getBlockState(check);
                if (state.is(Blocks.GLASS) || state.is(Blocks.IRON_BARS)
                        || state.getBlock() instanceof StainedGlassBlock || !SolarField.blocks(state)) return null;
            }
            return new AABB(check).clip(origin,end).orElse(end).subtract(origin);
        },level->delta);
    }
    // One query for the entire shaft. Solid blocks do not interrupt the power link.
    void column(ServerLevel world,int locks) {
        Vec3 top=Vec3.atCenterOf(worldPosition);
        int bottom=Integer.numberOfTrailingZeros(locks);
        var area=new AABB(top,top.add(0,-depth(bottom),0)).inflate(radius(locks,2),0,radius(locks,2));
        for (var target:world.getEntitiesOfClass(LivingEntity.class,area)) {
            var box=target.getBoundingBox();
            for (int i=bottom;i<3;i++) {
                if (box.maxY<=top.y-depth(i) || box.minY>=top.y-depth(i+1)) continue;
                double dx=Math.max(0,Math.max(box.minX-top.x,top.x-box.maxX));
                double dz=Math.max(0,Math.max(box.minZ-top.z,top.z-box.maxZ));
                float r=radius(locks,i);
                if (dx*dx+dz*dz<=r*r) {
                    damage(world,target);
                    break;
                }
            }
        }
    }
    private static void damage(ServerLevel world,LivingEntity target) {
        if (target.fireImmune()) return;
        var tag=target.getPersistentData();
        long now=world.getGameTime();
        //? if <1.21.11 {
        if (tag.contains("riftgun:beam") && now-tag.getLong("riftgun:beam")<10) return;
        //?} else {
        /*if (tag.contains("riftgun:beam") && now-tag.getLongOr("riftgun:beam",0)<10) return;
        *///?}
        tag.putLong("riftgun:beam",now);
        target.hurt(world.damageSources().onFire(),4);
    }
    private void beams(ServerLevel world,BlockState s) {
        int n=count(s);
        var origin=Vec3.atCenterOf(worldPosition);
        for(int i=0;i<n;i++) {
            var end=origin.add(ray(world,worldPosition,n,i,0));
            for(var target:world.getEntitiesOfClass(LivingEntity.class,new AABB(origin,end).inflate(.15))) {
                var box=target.getBoundingBox().inflate(.13);
                if (target.fireImmune() || !box.contains(origin) && box.clip(origin,end).isEmpty()) continue;
                damage(world,target);
            }
        }
    }
}
