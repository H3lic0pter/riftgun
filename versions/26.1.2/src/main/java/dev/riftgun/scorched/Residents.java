package dev.riftgun.scorched;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.Map;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;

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

    // A temporary view for AcquirePoi only. Never store direct holders in VillagerData.
    public static Holder<VillagerProfession> jobs(Villager entity, Holder<VillagerProfession> profession) {
        if (!profession.is(VillagerProfession.NONE)) return profession;
        var job=profession.value();
        boolean nativeBorn=local(entity);
        return Holder.direct(new VillagerProfession(job.name(),job.heldJobSite(),poi -> {
            boolean custom=CityContent.GROWER.get().heldJobSite().test(poi)
                || CityContent.MINER.get().heldJobSite().test(poi) || CityContent.KEEPER.get().heldJobSite().test(poi);
            if (!nativeBorn) return !custom && job.acquirableJobSite().test(poi);
            var jobs=BuiltInRegistries.VILLAGER_PROFESSION;
            return custom || jobs.getOrThrow(VillagerProfession.MASON).value().heldJobSite().test(poi)
                || jobs.getOrThrow(VillagerProfession.ARMORER).value().heldJobSite().test(poi);
        },job.requestedItems(),job.secondaryPoi(),job.workSound(),job.tradeSetsByLevel()));
    }
}
