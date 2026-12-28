package dev.riftgun.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import dev.riftgun.scorched.relic.SolarField;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
abstract class SolarCropMixin {
    // Extra natural attempts preserve each crop's own light, soil, season and event checks.
    @WrapOperation(method="tickChunk",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/state/BlockState;randomTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"))
    private void riftgun$grow(BlockState s,ServerLevel world,BlockPos pos,RandomSource rng,Operation<Void> original) {
        original.call(s,world,pos,rng);
        if (!SolarField.crop(s) || !SolarField.lit(world,Vec3.atCenterOf(pos))) return;
        for (int i=0;i<2;i++) {
            var current=world.getBlockState(pos);
            if (!current.is(s.getBlock()) || !current.isRandomlyTicking()) return;
            original.call(current,world,pos,rng);
        }
    }
}
