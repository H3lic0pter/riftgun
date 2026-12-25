package dev.riftgun.mixin;

import dev.riftgun.acid.CorrosionController;
import dev.riftgun.acid.CorrosionEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class CorrosionLivingMixin {
    @Inject(method = "baseTick", at = @At("TAIL"))
    private void riftgun$observeAcid(CallbackInfo ci) {
        CorrosionController.observe((LivingEntity) (Object) this);
    }

    @Inject(method = "onEffectAdded", at = @At("HEAD"))
    private void riftgun$prepareCore(MobEffectInstance effect, net.minecraft.world.entity.Entity source, CallbackInfo ci) {
        var entity = (LivingEntity) (Object) this;
        if (effect.getEffect().value() instanceof CorrosionEffect && entity.level() instanceof net.minecraft.server.level.ServerLevel) {
            CorrosionEffect.setInverted(entity.getAttributes(), CorrosionEffect.hasCore(entity));
        }
    }

    // Level changes only refresh modifiers and must not restore health.
    //? if >=1.21.11 {
    /*@Inject(method = "onEffectsRemoved", at = @At("HEAD"))
    private void riftgun$endCorrosion(java.util.Collection<MobEffectInstance> removed, CallbackInfo ci) {
        for (var effect : removed) {
            if (effect.getEffect().value() instanceof CorrosionEffect) {
                CorrosionController.finish((LivingEntity) (Object) this);
                break;
            }
        }
    }
    *///?} else {
    @Inject(method = "onEffectRemoved", at = @At("HEAD"))
    private void riftgun$endCorrosion(MobEffectInstance removed, CallbackInfo ci) {
        if (removed.getEffect().value() instanceof CorrosionEffect) {
            CorrosionController.finish((LivingEntity) (Object) this);
        }
    }
    //?}
}
