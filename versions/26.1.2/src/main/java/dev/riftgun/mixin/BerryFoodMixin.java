package dev.riftgun.mixin;

import dev.riftgun.scorched.CityContent;
import dev.riftgun.scorched.Residents;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(Villager.class)
abstract class BerryFoodMixin {
    @Redirect(method={"countFoodPointsInInventory","eatUntilFull"}, at=@At(value="FIELD",
        target="Lnet/minecraft/world/entity/npc/villager/Villager;FOOD_POINTS:Ljava/util/Map;"))
    private java.util.Map<Item,Integer> riftgun$food() {
        return Residents.food((Villager)(Object)this);
    }

    @Inject(method="wantsToPickUp",at=@At("HEAD"),cancellable=true)
    private void riftgun$pickup(ServerLevel level, ItemStack stack, CallbackInfoReturnable<Boolean> result) {
        var v=(Villager)(Object)this;
        if (stack.is(Items.GLOW_BERRIES) && Residents.local(v)) result.setReturnValue(v.getInventory().canAddItem(stack));
    }

    @Inject(method="getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/npc/villager/Villager;",
        at=@At("RETURN"))
    private void riftgun$child(ServerLevel level, AgeableMob other, CallbackInfoReturnable<Villager> result) {
        if (result.getReturnValue()!=null && Residents.local((Villager)(Object)this) && other instanceof Villager v && Residents.local(v))
            Residents.adapt(result.getReturnValue());
    }

    @Inject(method="customServerAiStep",at=@At("TAIL"))
    private void riftgun$harvest(CallbackInfo ci) {
        var v=(Villager)(Object)this;
        if ((v.tickCount+v.getId())%40!=0 || v.isSleeping() || !Residents.local(v)
                || v.getVillagerData().profession().value()!=CityContent.GROWER.get()) return;
        var site=v.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
        if (site==null || !site.dimension().equals(v.level().dimension()) || !v.blockPosition().closerThan(site.pos(),3)) return;
        var level=(ServerLevel)v.level();
        if (!level.getBlockState(site.pos()).is(CityContent.FARM.get())
                || !net.neoforged.neoforge.event.EventHooks.canEntityGrief(level,v)) return;
        var pos=site.pos().above();
        var state=level.getBlockState(pos);
        var crop=new ItemStack(Items.GLOW_BERRIES);
        if (CaveVines.hasGlowBerries(state) && v.getInventory().canAddItem(crop)
                && level.setBlock(pos,state.setValue(BlockStateProperties.BERRIES,false),3))
            v.getInventory().addItem(crop);
    }
}
