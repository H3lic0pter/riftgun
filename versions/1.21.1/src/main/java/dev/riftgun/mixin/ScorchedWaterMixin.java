package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.WaterBoundary;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowingFluid.class)
abstract class ScorchedWaterMixin {
    @Inject(method="spreadTo", at=@At("HEAD"), cancellable=true)
    private void riftgun$stopExposedWater(LevelAccessor world,BlockPos target,BlockState state,
            Direction direction,FluidState flow,CallbackInfo ci) {
        if (world instanceof ServerLevel level && level.dimension()==ScorchedWorld.KEY
                && flow.getType().isSame(Fluids.WATER) && WaterBoundary.exposed(level,target)) ci.cancel();
    }
}
