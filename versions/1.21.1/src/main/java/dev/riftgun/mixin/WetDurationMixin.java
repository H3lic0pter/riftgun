package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.riftgun.RiftGun;
import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MobEffectInstance.class)
abstract class WetDurationMixin {
    // Leave longer splash durations, milk removal and all other effects to vanilla.
    @WrapOperation(method="tick",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/effect/MobEffectInstance;tickDownDuration()I"))
    private int riftgun$holdWet(MobEffectInstance effect,Operation<Integer> original,LivingEntity mob) {
        if (effect.getDuration()==400 && effect.getEffect()==RiftGun.WET && mob.isInWater()
                && mob.level().dimension()==ScorchedWorld.KEY && mob.isAlive()) return 400;
        return original.call(effect);
    }
}
