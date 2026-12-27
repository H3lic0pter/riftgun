package dev.riftgun.adventure.entity;

import dev.riftgun.adventure.structure.Industry;

import dev.riftgun.acid.AcidContent;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** No vanilla merge/wake goals: the two families of infested blocks must stay independent. */
public final class AcidSilverfish extends AcidMobHooks.Fish {
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int SEARCH_LIMIT = 256;
    private static final int SEARCH_RADIUS = 12;
    private final it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap parents =
        new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();
    private BlockPos goal;
    private final PriorityQueue<BlockPos> frontier =
        new PriorityQueue<>(Comparator.comparingInt(pos -> pos.distManhattan(goal)));

    private static final int TRACK_TICKS = 40;
    private static final double CHASE_SPEED = 0.125;
    private static final double DRIFT_SPEED = 0.04;
    private int alarm, idle, bite, memory, nextSearch;
    private Vec3 drift;
    private Vec3 lastSeen, hidingSpot;
    private final Deque<BlockPos> route=new ArrayDeque<>();

    public AcidSilverfish(EntityType<? extends AcidSilverfish> type, Level level) { super(type,level); }


    private boolean swimmingInAcid() { return getFluidTypeHeight(AcidContent.TYPE.get())>0; }

    @Override protected void registerGoals() {
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1,false) {
            @Override public boolean canUse() { return !swimmingInAcid() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !swimmingInAcid() && super.canContinueToUse(); }
        });
        goalSelector.addGoal(4,new RandomStrollGoal(this,1) {
            @Override public boolean canUse() { return !swimmingInAcid() && super.canUse(); }
            @Override public boolean canContinueToUse() { return !swimmingInAcid() && super.canContinueToUse(); }
        });
    }

    //? if <1.21.11 {
    @Override public boolean hurt(DamageSource source,float amount) {
        boolean hit=super.hurt(source,amount);
    //?} else {
    /*@Override public boolean hurtServer(ServerLevel world, DamageSource source,float amount) {
        boolean hit=super.hurtServer(world,source,amount);
    *///?}
        if (hit && isAlive() && alarm==0 && (source.getEntity()!=null || source.is(DamageTypeTags.ALWAYS_TRIGGERS_SILVERFISH)))
            alarm=20;
        return hit;
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world) || !isAlive() || isNoAi()) return;
        if (alarm>0 && --alarm==0 && mayGrief(world) &&
                //? if <1.21.11 {
                world.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
                //?} else {
                /*world.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.BLOCK_DROPS)) {
                *///?}
            int left=2+random.nextInt(3), attempts=128;
            for (BlockPos p:BlockPos.withinManhattan(blockPosition(),5,4,5)) {
                if (--attempts<0) break;
                if (!world.hasChunkAt(p) || !world.getBlockState(p).is(Industry.NEST.get())) continue;
                if (!roomForOne(world,p)) break;
                if (world.destroyBlock(p,false,this)) {
                    release(world,p.immutable());
                    if (--left==0) break;
                }
            }
        }
        if (getTarget()!=null || memory>0) {
            drift=null;
            idle=0;
            hidingSpot=null;
            return;
        }
        if (++idle<200 || idle%20!=0) return;
        hidingSpot=null;
        if (!mayGrief(world)) return;
        // Sample the wall once per second, including failed searches in open shafts.
        int reach=swimmingInAcid()?5:1;
        for (int r=1;r<=reach;r++) for (Direction d:DIRECTIONS) {
            var p=blockPosition().relative(d,r);
            if (!world.hasChunkAt(p) || !world.getBlockState(p).is(Industry.BRICK.get())) continue;
            if (r==1) {
                if (!world.setBlockAndUpdate(p,Industry.NEST.get().defaultBlockState())) continue;
                discard();
            } else hidingSpot=Vec3.atCenterOf(p);
            return;
        }
    }

    @Override public void travel(Vec3 input) {
        if (!swimmingInAcid() || !isEffectiveAi()) {
            memory=0;
            drift=null;
            route.clear();
            super.travel(input);
            return;
        }
        if (bite>0) bite--;
        var target=getTarget();
        boolean visible=target!=null && target.isAlive() && distanceToSqr(target)<=SEARCH_RADIUS*SEARCH_RADIUS && getSensing().hasLineOfSight(target);
        Vec3 point;
        double stopDistance=0;
        double speed=CHASE_SPEED;
        if (visible) {
            memory=TRACK_TICKS;
            lastSeen=target.getBoundingBox().getCenter();
            route.clear();
            point=lastSeen;
            boolean inReach=isWithinMeleeAttackRange(target);
            // Brake outside the target's hitbox, but never before we can bite.
            if (inReach) stopDistance=(getBbWidth()+target.getBbWidth())*0.5+0.15;
            if (bite==0 && inReach) {
                //? if <1.21.11 {
                doHurtTarget(target);
                //?} else {
                /*doHurtTarget((ServerLevel) level(), target);
                *///?}
                bite=20;
            }
        } else if (memory>0) {
            memory--;
            if (tickCount>=nextSearch && (route.isEmpty() || horizontalCollision || verticalCollision)) {
                nextSearch=tickCount+10+getId()%5;
                search(BlockPos.containing(lastSeen));
            }
            while (!route.isEmpty() && getBoundingBox().getCenter().closerThan(Vec3.atCenterOf(route.peek()),0.32)) route.remove();
            point=route.isEmpty()?lastSeen:Vec3.atCenterOf(route.peek());
            if (memory==0 || (route.isEmpty() && getBoundingBox().getCenter().closerThan(lastSeen,0.25))) {
                memory=0;
                route.clear();
                setTarget(null);
            }
        } else {
            // Do not let an unseen target keep the fish suspended indefinitely.
            if (target!=null) setTarget(null);
            point=hidingSpot;
            if (point==null) {
                point=idleWaypoint();
                speed=DRIFT_SPEED;
            }
        }
        steer(point,speed,stopDistance);
    }

    private Vec3 idleWaypoint() {
        var center=getBoundingBox().getCenter();
        if (horizontalCollision || verticalCollision || drift!=null && center.closerThan(drift,0.2)) drift=null;
        if (idle>0 && idle%40==0) {
            var next=blockPosition().relative(DIRECTIONS[random.nextInt(DIRECTIONS.length)]);
            drift=level().hasChunkAt(next) && level().getBlockState(next).is(AcidContent.BLOCK.get())
                ? Vec3.atCenterOf(next) : null;
        }
        return drift;
    }

    private void steer(Vec3 point,double speed,double stopDistance) {
        var v=getDeltaMovement().scale(0.75);
        if (point!=null) {
            var delta=point.subtract(getBoundingBox().getCenter());
            double distance=delta.length();
            double desired=Math.min(speed,Math.max(0,distance-stopDistance)*0.35);
            v=v.lerp(distance<1.0e-6 ? Vec3.ZERO : delta.scale(desired/distance),0.65);
            if (delta.horizontalDistanceSqr()>0.01) {
                float yaw=(float)Math.toDegrees(Math.atan2(-delta.x,delta.z));
                setYRot(Mth.approachDegrees(getYRot(),yaw,20));
            }
        }
        setDeltaMovement(v);
        move(MoverType.SELF,v);
    }

    private void search(BlockPos end) {
        route.clear();
        BlockPos start=blockPosition();
        goal = end;
        var open = frontier;
        open.clear();
        parents.clear();
        parents.put(start.asLong(), start.asLong());
        open.add(start);
        for (int i=0;i<SEARCH_LIMIT && !open.isEmpty();i++) {
            var p=open.remove();
            if (p.equals(end)) {
                for (;!p.equals(start);p=BlockPos.of(parents.get(p.asLong()))) route.addFirst(p);
                return;
            }
            for (var d:DIRECTIONS) {
                var n=p.relative(d);
                if (!parents.containsKey(n.asLong()) && start.distSqr(n)<=SEARCH_RADIUS*SEARCH_RADIUS && level().hasChunkAt(n)
                        && level().getBlockState(n).is(AcidContent.BLOCK.get())) {
                    parents.put(n.asLong(),p.asLong());
                    open.add(n);
                }
            }
        }
    }

    private static boolean roomForOne(ServerLevel level,BlockPos p) {
        var center=Vec3.atCenterOf(p);
        return level.getDifficulty()!=Difficulty.PEACEFUL && level.getEntitiesOfClass(AcidSilverfish.class,
            new AABB(p).inflate(16),fish->fish.isAlive() && fish.distanceToSqr(center)<=256).size()<12;
    }

    private static void release(ServerLevel level,BlockPos p) {
        //? if <1.21.11 {
        var fish=Industry.FISH.get().create(level);
        //?} else {
        /*var fish=Industry.FISH.get().create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        *///?}
        if (fish!=null) {
            //? if <1.21.11 {
            fish.moveTo(p.getX()+0.5,p.getY(),p.getZ()+0.5,0,0);
            //?} else {
            /*fish.snapTo(p.getX()+0.5,p.getY(),p.getZ()+0.5,0,0);
            *///?}
            level.addFreshEntity(fish);
            fish.spawnAnim();
        }
    }

    public static final class Nest extends Block {
        public Nest(Properties properties) { super(properties); }
        @Override protected void spawnAfterBreak(BlockState state,ServerLevel level,BlockPos pos,ItemStack tool,boolean xp) {
            //? if <1.21.11 {
            if (level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)
            //?} else {
            /*if (level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.BLOCK_DROPS)
            *///?}
                    && !EnchantmentHelper.hasTag(tool,EnchantmentTags.PREVENTS_INFESTED_SPAWNS) && roomForOne(level,pos))
                release(level,pos);
        }
    }
}
