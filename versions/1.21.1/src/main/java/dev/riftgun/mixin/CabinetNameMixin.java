package dev.riftgun.mixin;

import dev.riftgun.scorched.CityContent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BarrelBlockEntity.class)
abstract class CabinetNameMixin {
    @Inject(method="getDefaultName",at=@At("HEAD"),cancellable=true)
    private void riftgun$title(CallbackInfoReturnable<Component> result) {
        var state=((BarrelBlockEntity)(Object)this).getBlockState();
        if (state.is(CityContent.CABINET.get()) || state.is(CityContent.COPPER_CABINET.get()))
            result.setReturnValue(state.getBlock().getName());
    }
}
