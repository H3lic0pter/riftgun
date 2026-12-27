package dev.riftgun.mixin;

import dev.riftgun.acid.CorrosionController;
import dev.riftgun.acid.CorrosionEffect;
//? if <1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//?}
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

    //? if >=1.21.11 {
    /*@Inject(method = "onEffectAdded", at = @At("HEAD"))
    private void riftgun$prepareCore(MobEffectInstance effect, net.minecraft.world.entity.Entity source, CallbackInfo ci) {
        var entity = (LivingEntity) (Object) this;
        if (effect.getEffect().value() instanceof CorrosionEffect && entity.level() instanceof net.minecraft.server.level.ServerLevel) {
            CorrosionEffect.setInverted(entity.getAttributes(), CorrosionEffect.hasCore(entity));
        }
    }
    *///?} else {
    @WrapMethod(method = "onEffectAdded")
    private void riftgun$addCore(MobEffectInstance effect, net.minecraft.world.entity.Entity source,
                                Operation<Void> original) {
        var entity = (LivingEntity) (Object) this;
        var gain = CorrosionController.beforeChange(entity, effect, true);
        original.call(effect, source);
        if (gain != null) gain.apply(entity);
    }

    @WrapMethod(method = "onEffectUpdated")
    private void riftgun$upgradeCore(MobEffectInstance effect, boolean reapply, net.minecraft.world.entity.Entity source,
                                    Operation<Void> original) {
        var entity = (LivingEntity) (Object) this;
        // Same-level refreshes still send the vanilla effect update, but need no attribute rebuild.
        if (reapply && effect.getEffect().value() instanceof CorrosionEffect
                && entity.level() instanceof net.minecraft.server.level.ServerLevel
                && CorrosionEffect.matchesLevel(entity, effect.getAmplifier())) {
            reapply = false;
        }
        var gain = reapply ? CorrosionController.beforeChange(entity, effect, false) : null;
        original.call(effect, reapply, source);
        if (gain != null) gain.apply(entity);
    }
    //?}

    // Only actual removal restores a non-player's health ratio.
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
