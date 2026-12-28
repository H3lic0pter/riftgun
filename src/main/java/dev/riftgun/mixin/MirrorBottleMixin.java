package dev.riftgun.mixin;

import dev.riftgun.scorched.relic.RelicEvents;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BottleItem.class)
abstract class MirrorBottleMixin {
    @Inject(method="use",at=@At("HEAD"),cancellable=true)
    //? if <1.21.11 {
    private void riftgun$mirror(Level level,Player p,InteractionHand hand,CallbackInfoReturnable<InteractionResultHolder<ItemStack>> ci) {
    //?} else {
    /*private void riftgun$mirror(Level level,Player p,InteractionHand hand,CallbackInfoReturnable<InteractionResult> ci) {
    *///?}
        if (p.getItemInHand(hand).is(Items.GLASS_BOTTLE)) {
            var result=RelicEvents.bottle(level,p,hand);
            if (result!=null) ci.setReturnValue(result);
        }
    }
}
