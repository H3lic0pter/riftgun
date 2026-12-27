package dev.riftgun.mixin;

import dev.riftgun.scorched.RuinSpawns;
import dev.riftgun.scorched.worldgen.settlement.ChamberPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Husk.class)
abstract class RuinHuskMixin {
    @Redirect(method="checkHuskSpawnRules",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/ServerLevelAccessor;canSeeSky(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean riftgun$buriedCity(ServerLevelAccessor world,BlockPos pos) {
        return world.canSeeSky(pos) || world instanceof ServerLevel level
            && RuinSpawns.state(level,pos)==ChamberPlan.State.DEAD;
    }
}
