package dev.riftgun.mixin;

import dev.riftgun.acid.CorrosionEffect;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AttributeInstance.class)
abstract class CorrosionAttributeMixin {
    // Only dirty attributes recalculate. Tolerate round-off at integral health values.
    @Inject(method = "calculateValue", at = @At("RETURN"), cancellable = true)
    private void riftgun$floorCorrosion(CallbackInfoReturnable<Double> result) {
        var health = (AttributeInstance) (Object) this;
        var modifier = health.getModifier(CorrosionEffect.ID);
        if (modifier != null && modifier.amount() == 0) {
            double boosted = dev.riftgun.acid.CorrosionRules.boosted(result.getReturnValueD(), CorrosionEffect.coreLevel(health));
            result.setReturnValue(health.getAttribute().value().sanitizeValue(boosted));
        } else if (modifier != null) {
            // Vanilla multiplies before clamping. For a nonnegative remaining fraction f,
            // min(raw * f, cap * f) == min(raw, cap) * f. Keep other modifiers intact.
            double reduced = result.getReturnValueD();
            if (health.getAttribute().value() instanceof RangedAttribute range)
                reduced = Math.min(reduced, range.getMaxValue() * (1 + modifier.amount()));
            result.setReturnValue(Math.max(1, Math.floor(reduced + 1e-9)));
        }
    }
}
