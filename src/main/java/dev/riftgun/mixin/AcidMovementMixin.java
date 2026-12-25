package dev.riftgun.mixin;

import dev.riftgun.acid.CorrosionController;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Entity.class)
abstract class AcidMovementMixin {
    // Apply the water-relative factor to input acceleration, never to accumulated velocity.
    @ModifyVariable(method = "moveRelative", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float riftgun$acidSpeed(float speed) {
        return (Object) this instanceof LivingEntity living && CorrosionController.inAcid(living)
            ? speed * (dev.riftgun.acid.CorrosionEffect.hasCore(living) ? 1.2F : 0.8F) : speed;
    }
}
