package dev.riftgun.mixin;

import dev.riftgun.scorched.Wetness;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownPotion.class)
abstract class WetBottleMixin {
    @Inject(method="applyWater",at=@At("TAIL"))
    private void riftgun$wet(CallbackInfo ci) {
        Wetness.splash((ThrownPotion)(Object)this);
    }
}
