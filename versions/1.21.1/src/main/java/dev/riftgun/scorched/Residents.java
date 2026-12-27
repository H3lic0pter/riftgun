package dev.riftgun.scorched;

import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.Map;

public final class Residents {
    private static final Map<Item,Integer> FOOD = com.google.common.collect.ImmutableMap.<Item,Integer>builder()
        .putAll(Villager.FOOD_POINTS).put(Items.GLOW_BERRIES,1).build();

    public static boolean local(Villager v) {
        return v instanceof ScorchedVillager;
    }

    public static Map<Item,Integer> food(Villager v) { return local(v) ? FOOD : Villager.FOOD_POINTS; }

    public static Villager create(net.minecraft.world.level.Level level, boolean child) {
        var v=new ScorchedVillager(CityContent.RESIDENT.get(),level);
        if (child) v.setAge(-24000);
        return v;
    }

    public static net.minecraft.world.entity.npc.VillagerProfession jobs(Villager v,net.minecraft.world.entity.npc.VillagerProfession job) {
        if (job!=net.minecraft.world.entity.npc.VillagerProfession.NONE) return job;
        boolean nativeBorn=local(v);
        // The predicate is used for claims only. Never put this view in VillagerData.
        return new net.minecraft.world.entity.npc.VillagerProfession(job.name(),job.heldJobSite(),poi -> {
            boolean custom=CityContent.GROWER.get().heldJobSite().test(poi)
                || CityContent.MINER.get().heldJobSite().test(poi) || CityContent.KEEPER.get().heldJobSite().test(poi);
            if (!nativeBorn) return !custom && job.acquirableJobSite().test(poi);
            return custom || net.minecraft.world.entity.npc.VillagerProfession.MASON.heldJobSite().test(poi)
                || net.minecraft.world.entity.npc.VillagerProfession.ARMORER.heldJobSite().test(poi);
        },job.requestedItems(),job.secondaryPoi(),job.workSound());
    }
}
