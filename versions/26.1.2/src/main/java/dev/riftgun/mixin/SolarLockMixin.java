package dev.riftgun.mixin;

import dev.riftgun.client.render.SolarRenderer;
import dev.riftgun.scorched.relic.SolarBlock;
import dev.riftgun.scorched.relic.SolarDevice;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class SolarLockMixin {
    // Changing the last lock recompiles the section but keeps the existing block entity.
    @Inject(method = "sendBlockUpdated", at = @At("TAIL"))
    private void riftgun$lockChanged(BlockPos pos, BlockState old, BlockState next, int flags, CallbackInfo ci) {
        if (!(old.getBlock() instanceof SolarBlock) || old.getBlock() != next.getBlock()) return;
        boolean global = SolarRenderer.projectsBeam(next);
        if (global == SolarRenderer.projectsBeam(old)) return;
        var level = (ClientLevel)(Object)this;
        if (level.getBlockEntity(pos) instanceof SolarDevice device) {
            var beams = level.getGloballyRenderedBlockEntities();
            if (global) beams.add(device);
            else beams.remove(device);
        }
    }
}
