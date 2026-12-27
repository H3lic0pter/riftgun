package dev.riftgun.mixin;

import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Only the dedicated GameTest preset disables structures. Exercise actual start/reference generation. */
@Mixin(GameTestServer.class)
abstract class EnableTestStructuresMixin {
    @ModifyArg(method = "<clinit>", index = 1, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/WorldOptions;<init>(JZZ)V"))
    private static boolean riftgun$structures(boolean original) {
        return true;
    }
}
