package dev.riftgun.mixin;

import dev.riftgun.scorched.Residents;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Villager.class)
abstract class BerryFoodMixin {
    @Redirect(method={"countFoodPointsInInventory","eatUntilFull"}, at=@At(value="FIELD",
        target="Lnet/minecraft/world/entity/npc/Villager;FOOD_POINTS:Ljava/util/Map;"))
    private java.util.Map<Item,Integer> riftgun$food() {
        return Residents.food((Villager)(Object)this);
    }

    @Inject(method="wantsToPickUp",at=@At("HEAD"),cancellable=true)
    private void riftgun$pickup(ItemStack stack, CallbackInfoReturnable<Boolean> result) {
        var v=(Villager)(Object)this;
        if (stack.is(Items.GLOW_BERRIES) && Residents.local(v)) result.setReturnValue(v.getInventory().canAddItem(stack));
    }

    @ModifyArg(method="registerBrainGoals",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/entity/ai/behavior/VillagerGoalPackages;getCorePackage(Lnet/minecraft/world/entity/npc/VillagerProfession;F)Lcom/google/common/collect/ImmutableList;"),index=0)
    private net.minecraft.world.entity.npc.VillagerProfession riftgun$sites(net.minecraft.world.entity.npc.VillagerProfession job) {
        return Residents.jobs((Villager)(Object)this,job);
    }

    @Inject(method="getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/npc/Villager;",
        at=@At("HEAD"),cancellable=true)
    private void riftgun$child(ServerLevel level,AgeableMob other,CallbackInfoReturnable<Villager> result) {
        if (other instanceof dev.riftgun.scorched.ScorchedVillager) result.setReturnValue(null);
    }
}
