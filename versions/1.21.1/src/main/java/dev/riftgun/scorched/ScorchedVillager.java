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
        return world.getBlockState(table).is(CityContent.FARM.get())
            && CaveVines.hasGlowBerries(world.getBlockState(table.above()));
    }

    private void farm(ServerLevel world) {
        var site=getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
        if (site==null || !site.dimension().equals(world.dimension()) ||
            !blockPosition().closerThan(site.pos(),14) || !world.getBlockState(site.pos()).is(CityContent.PRESS.get())
            || !net.neoforged.neoforge.event.EventHooks.canEntityGrief(world,this)) return;
        var berry=new ItemStack(Items.GLOW_BERRIES);
        if (!getInventory().canAddItem(berry)) return;
        if (crop==null || !mature(world,crop) || !crop.closerThan(site.pos(),8.01)) {
            crop=null;
            double best=Double.MAX_VALUE;
            for(var t:BlockPos.betweenClosed(site.pos().offset(-8,-1,-8),site.pos().offset(8,1,8))) {
                double dist=t.distSqr(blockPosition());
                if (dist<best && t.distSqr(site.pos())<=64 && mature(world,t)) {
                    crop=t.immutable();
                    best=dist;
                }
            }
        }
        if (crop==null) return;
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
