package dev.riftgun.mixin;

import dev.riftgun.scorched.Residents;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.TradeWithVillager;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TradeWithVillager.class)
abstract class BerryShareMixin {
    @Redirect(method="tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/villager/Villager;J)V",
        at=@At(value="FIELD", target="Lnet/minecraft/world/entity/npc/villager/Villager;FOOD_POINTS:Ljava/util/Map;"))
    private java.util.Map<Item,Integer> riftgun$share(ServerLevel level, Villager v, long time) {
        var target=v.getBrain().getMemory(MemoryModuleType.INTERACTION_TARGET).orElse(null);
        return target instanceof Villager other && Residents.local(other) ? Residents.food(v) : Villager.FOOD_POINTS;
    }
}
