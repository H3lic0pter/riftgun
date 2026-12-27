package dev.riftgun.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.riftgun.acid.AcidContent;
import dev.riftgun.acid.CorrosionEffect;

@Mixin(ServerPlayer.class)
abstract class CorrosionServerPlayerMixin {
    // Returning from the End copies health before replaying active effects.
    // Install the old limit first so the copy neither clips HP nor earns it twice.
    @WrapMethod(method = "restoreFrom")
    private void riftgun$copyCore(ServerPlayer source, boolean keepAlive, Operation<Void> original) {
        var effect = keepAlive ? source.getEffect(AcidContent.CORROSION) : null;
        if (effect == null || !CorrosionEffect.hasCore(source)) {
            original.call(source, keepAlive);
            return;
        }
        var player = (ServerPlayer) (Object) this;
        var attributes = player.getAttributes();
        CorrosionEffect.setInverted(attributes, true);
        // 26.1 copies permanent modifiers before health. Preinstalling them would duplicate IDs.
        //? if <1.21.11 {
        AcidContent.CORROSION.get().addAttributeModifiers(attributes, effect.getAmplifier());
        //?}
        original.call(source, keepAlive);
        // Another mod may have vetoed the copied effect.
        if (!player.hasEffect(AcidContent.CORROSION)) {
            CorrosionEffect.setInverted(attributes, false);
            AcidContent.CORROSION.get().removeAttributeModifiers(attributes);
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }
    }
}
