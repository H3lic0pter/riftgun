package dev.riftgun.scorched;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class ScorchedVillager extends Villager {
    private BlockPos crop;
    private BlockPos lastSite;
    private int misses,nextScan;
    private record Beds(long until,java.util.List<BlockPos> tables) {}
    private static final java.util.Map<ServerLevel,java.util.Map<BlockPos,Beds>> BEDS=new java.util.WeakHashMap<>();

    private static java.util.List<BlockPos> beds(ServerLevel world,BlockPos site) {
        var cache=BEDS.computeIfAbsent(world,k->new java.util.LinkedHashMap<>(64,.75f,true));
        var known=cache.get(site);
        if (known!=null && known.until>world.getGameTime()) return known.tables;
        var tables=new java.util.ArrayList<BlockPos>();
        for (var t:BlockPos.betweenClosed(site.offset(-8,-1,-8),site.offset(8,1,8)))
            if (t.distSqr(site)<=64 && world.hasChunkAt(t) && world.getBlockState(t).is(CityContent.FARM.get()))
                tables.add(t.immutable());
        cache.put(site.immutable(),new Beds(world.getGameTime()+120,tables));
        if (cache.size()>256) cache.remove(cache.keySet().iterator().next());
        return tables;
    }
    boolean chartQueued;
    long retryChartAt;

    public ScorchedVillager(EntityType<? extends ScorchedVillager> type,Level level) {
        super(type,level,CityContent.TYPE.get());
    }

    @Override public void setVillagerData(VillagerData data) {
        super.setVillagerData(data.setType(CityContent.TYPE.get()));
    }

    @Override public Villager getBreedOffspring(ServerLevel level,AgeableMob other) {
        return other instanceof ScorchedVillager ? Residents.create(level,true) : null;
    }

    @Override protected void updateTrades() {
        LocalTrades.unlock(this,getOffers());
    }

    // Vanilla resets uses both during ordinary restock and when catching up after a missed day.
    private void retireSoldMaps() {
        if (offers!=null) offers.removeIf(o -> o.isOutOfStock() && o.getResult().is(Items.FILLED_MAP));
    }

    @Override public boolean shouldRestock() {
        retireSoldMaps();
        return super.shouldRestock();
    }

    @Override public void restock() {
        retireSoldMaps();
        super.restock();
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (getVillagerData().getLevel()==5 && ((tickCount+getId())%20==0 || tickCount==1)) TradeMaps.enqueue(this);
        if (isBaby() || isSleeping() || isTrading()) return;
        var brain=getBrain();
        if ((tickCount+getId())%20!=0) return;
        if (brain.isActive(Activity.IDLE) || brain.isActive(Activity.MEET)) {
            var nearby=brain.getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
            if (nearby.isPresent()) {
                nearby.get().findClosest(e->e instanceof ScorchedVillager && e!=this)
                    .ifPresent(e->brain.setMemory(MemoryModuleType.INTERACTION_TARGET,e));
                if (brain.isActive(Activity.IDLE) && canBreed() && random.nextInt(5)==0)
                    nearby.get().findClosest(e->e instanceof ScorchedVillager v && v!=this && v.canBreed())
                        .ifPresent(e->brain.setMemory(MemoryModuleType.BREED_TARGET,(ScorchedVillager)e));
            }
        }
        if (brain.isActive(Activity.WORK) && getVillagerData().getProfession()==CityContent.GROWER.get())
            farm((ServerLevel)level());
        else crop=null;
    }

    private boolean mature(ServerLevel world,BlockPos table) {
        return world.hasChunkAt(table) && world.getBlockState(table).is(CityContent.FARM.get())
            && CaveVines.hasGlowBerries(world.getBlockState(table.above()));
    }

    private void farm(ServerLevel world) {
        var site=getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
        if (site==null || !site.dimension().equals(world.dimension()) ||
            !blockPosition().closerThan(site.pos(),14) || !world.hasChunkAt(site.pos()) || !world.getBlockState(site.pos()).is(CityContent.PRESS.get())
            || !net.neoforged.neoforge.event.EventHooks.canEntityGrief(world,this)) return;
        if (!site.pos().equals(lastSite)) {
            lastSite=site.pos();
            nextScan=misses=0;
            crop=null;
        }
        if (crop==null && tickCount<nextScan) return;
        var berry=new ItemStack(Items.GLOW_BERRIES);
        if (!getInventory().canAddItem(berry)) return;
        if (crop==null || !mature(world,crop) || !crop.closerThan(site.pos(),8.01)) {
            crop=null;
            double best=Double.MAX_VALUE;
            for(var t:beds(world,site.pos())) {
                double dist=t.distSqr(blockPosition());
                if (dist<best && t.distSqr(site.pos())<=64 && mature(world,t)) {
                    crop=t.immutable();
                    best=dist;
                }
            }
        }
        if (crop==null) {
            misses=Math.min(3,misses+1);
            nextScan=tickCount+(20<<misses);
            return;
        }
        misses=0;
        nextScan=0;
        if (!blockPosition().closerThan(crop,2.6)) {
            getBrain().setMemory(MemoryModuleType.WALK_TARGET,new WalkTarget(crop,.5f,1));
            return;
        }
        var pos=crop.above();
        if (world.setBlock(pos,world.getBlockState(pos).setValue(BlockStateProperties.BERRIES,false),3))
            getInventory().addItem(berry);
        crop=null;
    }
}
