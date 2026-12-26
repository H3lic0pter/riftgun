package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BedBlock.class)
abstract class HotBedMixin {
    @Inject(method="useWithoutItem",at=@At("HEAD"),cancellable=true)
    private void riftgun$heat(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit,
                              CallbackInfoReturnable<InteractionResult> result) {
        if (!level.dimension().equals(ScorchedWorld.KEY)) return;
        if (!level.isClientSide()) {
            var msg = Component.translatable("message.riftgun.scorched.no_sleep");
            //? if >=1.21.11 {
            /*player.sendOverlayMessage(msg);
            *///?} else {
            player.displayClientMessage(msg,true);
            //?}
        }
        result.setReturnValue(InteractionResult.SUCCESS);
    }
}
