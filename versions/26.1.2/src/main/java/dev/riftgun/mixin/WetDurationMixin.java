package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MobEffectInstance.class)
abstract class WetDurationMixin {
    // Leave longer splash durations, milk removal and all other effects to vanilla.
    @WrapOperation(method="tickServer",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/effect/MobEffectInstance;tickDownDuration()V"))
    private void riftgun$holdWet(MobEffectInstance effect,Operation<Void> original,net.minecraft.server.level.ServerLevel level,LivingEntity mob) {
        if (dev.riftgun.scorched.relic.ScorchedHooks.holdsWet(effect,mob)) return;
        original.call(effect);
    }
}
