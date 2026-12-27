package dev.riftgun.mixin;

import dev.riftgun.acid.AcidContent;
import net.minecraft.advancements.AdvancementNode;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AdvancementTab.class)
abstract class GunAdvancementTabMixin {
    @Shadow public abstract AdvancementNode getRootNode();

    // Only the tab caches this icon. Leave the root widget and advancement toast untouched.
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStackTemplate;create()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack riftgun$tabIcon(ItemStackTemplate display) {
        return getRootNode().holder().id().toString().equals("riftgun:adventure/root")
            ? AcidContent.CORE.get().getDefaultInstance() : display.create();
    }

    @Inject(method = "getTitle", at = @At("HEAD"), cancellable = true)
    private void riftgun$tabTitle(CallbackInfoReturnable<Component> callback) {
        var id = getRootNode().holder().id();
        if (!id.getNamespace().equals("riftgun")) return;
        switch (id.getPath()) {
            case "gun/open" -> callback.setReturnValue(Component.translatable("advancement.riftgun.root"));
            case "adventure/root" -> callback.setReturnValue(Component.translatable("advancement.riftgun.adventure"));
        }
    }
}
