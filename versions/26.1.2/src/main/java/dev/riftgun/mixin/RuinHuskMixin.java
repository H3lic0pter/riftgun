package dev.riftgun.mixin;

import dev.riftgun.scorched.RuinSpawns;
import dev.riftgun.scorched.worldgen.settlement.ChamberPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Monster.class)
abstract class RuinHuskMixin {
    @Redirect(method="checkSurfaceMonstersSpawnRules",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/ServerLevelAccessor;canSeeSky(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean riftgun$buriedCity(ServerLevelAccessor world,BlockPos pos,net.minecraft.world.entity.EntityType<?> type) {
        return world.canSeeSky(pos) || type==net.minecraft.world.entity.EntityType.HUSK && world instanceof ServerLevel level
            && RuinSpawns.state(level,pos)==ChamberPlan.State.DEAD;
    }
}
