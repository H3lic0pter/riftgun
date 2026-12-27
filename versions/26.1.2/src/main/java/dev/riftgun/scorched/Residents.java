package dev.riftgun.scorched;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.Map;

public final class Residents {
    private static final Map<Item,Integer> FOOD = com.google.common.collect.ImmutableMap.<Item,Integer>builder()
        .putAll(Villager.FOOD_POINTS).put(Items.GLOW_BERRIES,1).build();

    public static boolean local(Villager v) {
        return v.getVillagerData().type().value()==CityContent.TYPE.get();
    }

    public static Map<Item,Integer> food(Villager v) { return local(v) ? FOOD : Villager.FOOD_POINTS; }

    public static void adapt(Villager v) {
        v.setVillagerData(v.getVillagerData().withType(net.minecraft.core.registries.BuiltInRegistries.VILLAGER_TYPE.wrapAsHolder(CityContent.TYPE.get())));
    }

    public static Villager create(net.minecraft.world.level.Level level, boolean child) {
        var v=new Villager(EntityType.VILLAGER, level);
        adapt(v);
        if (child) v.setAge(-24000);
        return v;
    }
}
