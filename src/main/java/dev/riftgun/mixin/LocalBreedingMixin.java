package dev.riftgun.mixin;

import dev.riftgun.scorched.ScorchedVillager;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.behavior.VillagerMakeLove;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
//? if <1.21.11 {
import net.minecraft.world.entity.npc.Villager;
//?} else {
/*import net.minecraft.world.entity.npc.villager.Villager;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VillagerMakeLove.class)
abstract class LocalBreedingMixin {
    @Inject(method="isBreedingPossible",at=@At("HEAD"),cancellable=true)
    private void riftgun$pair(Villager v,CallbackInfoReturnable<Boolean> result) {
        if (!(v instanceof ScorchedVillager)) return;
        var brain=v.getBrain();
        var partner=brain.getMemory(MemoryModuleType.BREED_TARGET).orElse(null);
        result.setReturnValue(partner instanceof ScorchedVillager && v.canBreed() && partner.canBreed()
            && BehaviorUtils.targetIsValid(brain,MemoryModuleType.BREED_TARGET,v.getType()));
    }
}
