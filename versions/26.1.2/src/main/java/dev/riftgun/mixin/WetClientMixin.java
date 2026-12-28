package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// In 26.1 tickClient no longer receives the entity, so intercept at its caller.
@Mixin(LivingEntity.class)
abstract class WetClientMixin {
    @WrapOperation(method="tickEffects", at=@At(value="INVOKE",
        target="Lnet/minecraft/world/effect/MobEffectInstance;tickClient()V"))
    private void riftgun$wetTimer(MobEffectInstance effect, Operation<Void> original) {
        if (!dev.riftgun.scorched.relic.ScorchedHooks.holdsWet(effect,(LivingEntity)(Object)this))
            original.call(effect);
    }
}
