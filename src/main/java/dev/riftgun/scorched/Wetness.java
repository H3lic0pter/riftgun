package dev.riftgun.scorched;

import dev.riftgun.RiftGun;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
//? if <1.21.11 {
import net.minecraft.world.entity.projectile.ThrownPotion;
//?} else {
/*import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
*///?}
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

public final class Wetness {
    private Wetness() {}

    //? if <1.21.11 {
    public static void splash(ThrownPotion bottle) {
    //?} else {
    /*public static void splash(AbstractThrownPotion bottle) {
    *///?}
        if (!(bottle.level() instanceof ServerLevel level) || !level.dimension().equals(ScorchedWorld.KEY)) return;
        var stack=bottle.getItem();
        if (!stack.is(Items.SPLASH_POTION) ||
            !stack.getOrDefault(DataComponents.POTION_CONTENTS,PotionContents.EMPTY).is(Potions.WATER)) return;
        for (var mob:level.getEntitiesOfClass(LivingEntity.class,bottle.getBoundingBox().inflate(4,2,4)))
            if (mob.isAlive() && bottle.distanceToSqr(mob)<16) apply(mob,600);
    }

    private static void apply(LivingEntity mob,int ticks) {
        var previous=mob.getEffect(RiftGun.WET);
        if (previous==null || (!previous.isInfiniteDuration() && previous.getDuration()<ticks))
            mob.forceAddEffect(new MobEffectInstance(RiftGun.WET,ticks,0,false,false,true),null);
        if (mob.hasEffect(RiftGun.SUNBURN)) mob.removeEffect(RiftGun.SUNBURN);
    }

    public static boolean tick(LivingEntity mob,ServerLevel level) {
        if (!level.dimension().equals(ScorchedWorld.KEY)) {
            if (mob.hasEffect(RiftGun.WET)) mob.removeEffect(RiftGun.WET);
            return false;
        }
        // WetDurationMixin holds the last 400 ticks while immersed, including on the client.
        if (dev.riftgun.scorched.relic.ScorchedHooks.inWater(mob) && mob.isAlive()) apply(mob,400);
        if (!mob.hasEffect(RiftGun.WET)) return false;
        if (mob.hasEffect(RiftGun.SUNBURN)) mob.removeEffect(RiftGun.SUNBURN);
        if ((mob.tickCount+mob.getId())%25==0)
            level.sendParticles(ParticleTypes.DRIPPING_WATER,mob.getX(),mob.getY(.7),mob.getZ(),1,.2,.15,.2,0);
        return true;
    }
}
