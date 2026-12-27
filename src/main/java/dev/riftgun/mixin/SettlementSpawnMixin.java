package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.worldgen.settlement.DigPiece;
import dev.riftgun.scorched.worldgen.settlement.Excavation;
import dev.riftgun.scorched.worldgen.settlement.ChamberPiece;
import dev.riftgun.scorched.worldgen.settlement.SettlementStructure;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NaturalSpawner.class)
abstract class SettlementSpawnMixin {
    @Inject(method="isValidPositionForMob",at=@At("HEAD"),cancellable=true)
    private static void riftgun$protection(ServerLevel level, Mob mob, double distance, CallbackInfoReturnable<Boolean> result) {
        if (!level.dimension().equals(ScorchedWorld.KEY) || mob.getType().getCategory()!=MobCategory.MONSTER) return;
        for (var start : level.structureManager().startsForStructure(mob.chunkPosition(), s -> s instanceof SettlementStructure || s instanceof Excavation))
            for (var piece : start.getPieces())
                if (piece instanceof ChamberPiece chamber && chamber.protects(mob.blockPosition())
                        || piece instanceof DigPiece dig && dig.protects(mob.blockPosition())) {
                    result.setReturnValue(false);
                    return;
                }
    }
}
