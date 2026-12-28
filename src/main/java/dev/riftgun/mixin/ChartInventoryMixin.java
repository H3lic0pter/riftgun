package dev.riftgun.mixin;

import dev.riftgun.adventure.structure.ChartRequests;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MapItem.class)
abstract class ChartInventoryMixin {
    @Inject(method="inventoryTick",at=@At("HEAD"))
    //? if <1.21.11 {
    private void riftgun$chart(ItemStack stack,net.minecraft.world.level.Level level,Entity owner,
                              int slot,boolean selected,CallbackInfo ci) {
        if (level instanceof ServerLevel server) ChartRequests.inventory(server,stack);
    }
    //?} else {
    /*private void riftgun$chart(ItemStack stack,ServerLevel level,Entity owner,
                              net.minecraft.world.entity.EquipmentSlot slot,CallbackInfo ci) {
        ChartRequests.inventory(level,stack);
    }
    *///?}
}
