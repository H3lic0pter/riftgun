package dev.riftgun.adventure.entity;

import dev.riftgun.adventure.structure.Industry;

import dev.riftgun.acid.AcidContent;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
//? if <1.21.11 {
import net.minecraft.world.entity.monster.Drowned;
//?} else {
/*import net.minecraft.world.entity.monster.zombie.Drowned;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.Vec3;

public final class AcidDrowned extends AcidMobHooks.Guard {
    private final GuardNavigation swim;
    //? if >=1.21.11 {
    /*private final net.minecraft.world.entity.ai.navigation.PathNavigation land;
    *///?}
    private static final int MEMORY = 8 * 20;
    private static final int PATROL = 6, LIMIT = 32;
    private BlockPos home;

    public AcidDrowned(EntityType<? extends AcidDrowned> type, Level level) {
        super(type,level);
        //? if >=1.21.11 {
        /*land = navigation;
        *///?}
        swim = new GuardNavigation(this,level);
        moveControl = new GuardNavigation.Control(this);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Drowned.createAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.ATTACK_DAMAGE,3)
            .add(Attributes.ARMOR,4).add(Attributes.KNOCKBACK_RESISTANCE,0.1).add(Attributes.FOLLOW_RANGE,16);
    }

    public static void spawn(WorldGenLevel world, BlockPos pos) {
        if (world.getDifficulty()==Difficulty.PEACEFUL) return;
        //? if <1.21.11 {
        var guard=Industry.DROWNED.get().create(world.getLevel());
        //?} else {
        /*var guard=Industry.DROWNED.get().create(world.getLevel(), EntitySpawnReason.STRUCTURE);
        *///?}
        if (guard==null) return;
        guard.home=pos.immutable();
        //? if <1.21.11 {
        guard.moveTo(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,Math.floorMod(pos.asLong(),360),0);
        //?} else {
        /*guard.snapTo(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,Math.floorMod(pos.asLong(),360),0);
        *///?}
        guard.setPersistenceRequired();
        world.addFreshEntityWithPassengers(guard);
    }

    @Override public void restoreFrom(Entity original) {
        super.restoreFrom(original);
        // A portal transfer detaches the guard from its old labyrinth.
        if (original.level().dimension()!=level().dimension()) home=null;
    }

    //? if <1.21.11 {
    @Override public void addAdditionalSaveData(CompoundTag tag) {
    //?} else {
    /*@Override public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
    *///?}
        super.addAdditionalSaveData(tag);
        if (home!=null) tag.putLong("GuardHome",home.asLong());
    }

    //? if <1.21.11 {
    @Override public void readAdditionalSaveData(CompoundTag tag) {
    //?} else {
    /*@Override public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {
    *///?}
        super.readAdditionalSaveData(tag);
        //? if <1.21.11 {
        home=tag.contains("GuardHome") ? BlockPos.of(tag.getLong("GuardHome")) : null;
        //?} else {
        /*home=tag.getLong("GuardHome").map(BlockPos::of).orElse(null);
        *///?}
    }

    // Skip zombie jockeys, equipment, reinforcements and the drowned shell roll.
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty,
            //? if <1.21.11 {
            MobSpawnType reason, SpawnGroupData group) {
            //?} else {
            /*EntitySpawnReason reason, SpawnGroupData group) {
            *///?}
        return group;
    }

    @Override public void setBaby(boolean baby) { super.setBaby(false); }
    @Override public boolean canPickUpLoot() { return false; }
    @Override public boolean canAttack(LivingEntity target) {
        return !(target instanceof AcidSilverfish || target instanceof AcidDrowned)
            && (home==null || home.closerThan(blockPosition(),LIMIT)) && super.canAttack(target);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(2,new ZombieAttackGoal(this,1.0,true));
        goalSelector.addGoal(5,new Patrol());
        goalSelector.addGoal(8,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(9,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this,AcidSilverfish.class,AcidDrowned.class) {
            @Override public void start() { super.start(); unseenMemoryTicks=MEMORY; }
        });
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true).setUnseenMemoryTicks(MEMORY));
    }

    private final class Patrol extends Goal {
        private BlockPos destination;
        private int nextPatrol;
        Patrol() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override public boolean canUse() {
            if (getTarget()!=null || tickCount<nextPatrol) return false;
            // Bound retries even when a cramped room has no reachable waypoint.
            nextPatrol=tickCount+20+random.nextInt(21);
            var origin=home==null ? blockPosition() : home;
            if (!origin.closerThan(blockPosition(),PATROL)) {
                destination=origin;
                return true;
            }
            for (int i=0;i<8;i++) {
                var p=origin.offset(random.nextInt(2*PATROL+1)-PATROL,random.nextInt(3)-1,random.nextInt(2*PATROL+1)-PATROL);
                if (p.closerThan(blockPosition(),2) || !origin.closerThan(p,PATROL+0.1) || !level().hasChunkAt(p)) continue;
                if (isSwimming() ? level().getFluidState(p).isEmpty() : !level().getBlockState(p.below()).isSolid()) continue;
                destination=p;
                return true;
            }
            return false;
        }
        @Override public void start() { navigation.moveTo(destination.getX()+0.5,destination.getY(),destination.getZ()+0.5,0.8); }
        @Override public boolean canContinueToUse() { return getTarget()==null && !navigation.isDone(); }
        @Override public void stop() {
            navigation.stop();
            nextPatrol=tickCount+10+random.nextInt(21);
        }
    }

    private boolean inAcid() { return getFluidTypeHeight(AcidContent.TYPE.get())>0; }
    @Override protected boolean isSunSensitive() { return !inAcid() && super.isSunSensitive(); }
    @Override protected SoundEvent getAmbientSound() { return inAcid()?SoundEvents.DROWNED_AMBIENT_WATER:super.getAmbientSound(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return inAcid()?SoundEvents.DROWNED_HURT_WATER:super.getHurtSound(source); }
    @Override protected SoundEvent getDeathSound() { return inAcid()?SoundEvents.DROWNED_DEATH_WATER:super.getDeathSound(); }

    @Override public void updateSwimming() {
        //? if <1.21.11 {
        if (level().isClientSide) return;
        //?} else {
        /*if (level().isClientSide()) return;
        *///?}
        boolean wet=isEffectiveAi() && (inAcid() || isInWater());
        //? if <1.21.11 {
        var next=wet ? swim : groundNavigation;
        //?} else {
        /*var next=wet ? swim : land;
        *///?}
        if (navigation!=next) navigation.stop();
        navigation=next;
        setSwimming(wet);
    }

    @Override public void travel(Vec3 input) {
        //? if <1.21.11 {
        if (isControlledByLocalInstance() && isSwimming()) {
        //?} else {
        /*if (isLocalInstanceAuthoritative() && isSwimming()) {
        *///?}
            moveRelative(0.01F,input);
            move(MoverType.SELF,getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
        } else super.travel(input);
    }
}
