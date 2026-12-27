package dev.riftgun.acid;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class AcidMistEntity extends Entity {
    public static final int LIFE = 80;
    private static final int PERIOD = 5;
    private static final EntityDataAccessor<Long> BORN = SynchedEntityData.defineId(AcidMistEntity.class, EntityDataSerializers.LONG);
    //? if >=1.21.11 {
    /*private static final EntityDataAccessor<org.joml.Vector3fc> AIM = SynchedEntityData.defineId(AcidMistEntity.class, EntityDataSerializers.VECTOR3);
    *///?} else {
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(AcidMistEntity.class, EntityDataSerializers.VECTOR3);
    //?}
    private static final EntityDataAccessor<String> MASK = SynchedEntityData.defineId(AcidMistEntity.class, EntityDataSerializers.STRING);
    private MistCone cone;
    private java.util.UUID sprayer;

    public MistCone cone() { return cone; }

    public int remainingTicks() {
        return (int) Math.clamp(entityData.get(BORN) + LIFE - level().getGameTime(), 0L, LIFE);
    }

    public AcidMistEntity(EntityType<? extends AcidMistEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BORN, 0L);
        builder.define(AIM, new Vector3f());
        builder.define(MASK, "");
    }

    public static boolean spray(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition(), direction = player.getLookAngle();
        Vec3 start = eye.add(direction.scale(0.5));
        if (clip(level, player, eye, start).getType() != HitResult.Type.MISS) return false;
        var cloud = new AcidMistEntity(AcidContent.MIST.get(), level);
        cloud.sprayer = player.getUUID();
        cloud.setPos(start);
        cloud.cone = new MistCone(start, direction, end -> {
            var hit = clip(level, player, start, end);
            return hit.getType() == HitResult.Type.MISS ? 1 : start.distanceTo(hit.getLocation()) / start.distanceTo(end);
        });
        cloud.entityData.set(BORN, level.getGameTime());
        cloud.entityData.set(AIM, direction.toVector3f());
        cloud.entityData.set(MASK, cloud.cone.encode());
        return level.addFreshEntity(cloud);
    }

    private static HitResult clip(ServerLevel level, Player player, Vec3 start, Vec3 end) {
        return level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    @Override public void tick() {
        long now = level().getGameTime();
        long age = now - entityData.get(BORN);
        if (age >= LIFE) {
            if (!level().isClientSide()) discard();
            return;
        }
        if (cone == null) {
            if (entityData.get(MASK).isEmpty()) return;
            cone = MistCone.decode(position(), new Vec3(entityData.get(AIM)), entityData.get(MASK));
        }
        // Client rendering shares the existing visible-entity pass and its camera.
        if (level().isClientSide()) return;
        double length = MistCone.LENGTH * Math.clamp((age + 1) / 4.0, 0, 1);
        if (age <= 4 || (now + getId()) % PERIOD == 0) {
            long until = Math.min(entityData.get(BORN) + LIFE, now + PERIOD + 1);
            //? if <1.21.11 {
            MistBatch.submit((ServerLevel) level(), cone, length, until, sprayer);
            //?} else {
            /*for (var living : level().getEntitiesOfClass(LivingEntity.class, cone.bounds(length))) {
                if (living.isAlive() && cone.hits(living.getBoundingBox(), length)) {
                    CorrosionController.mist(living, until, sprayer);
                }
            }*/
            //?}
        }
    }

    //? if >=1.21.11 {
    /*@Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {}
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {}
    @Override public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source,
                                        float amount) { return false; }
    *///?} else {
    @Override protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {}
    //?}
}
