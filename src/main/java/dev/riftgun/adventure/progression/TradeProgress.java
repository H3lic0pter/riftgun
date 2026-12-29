package dev.riftgun.adventure.progression;

import com.google.common.collect.MapMaker;
import dev.riftgun.scorched.CityContent;
import dev.riftgun.scorched.ScorchedVillager;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
//? if <1.21.11 {
import net.minecraft.resources.ResourceLocation;
//?} else {
/*import net.minecraft.resources.Identifier;
*///?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class TradeProgress {
    // Weak identity keys isolate sessions even when a respawn reuses the player's entity ID.
    private static final Map<ServerPlayer, Long> DRINKS = new MapMaker().weakKeys().makeMap();

    private TradeProgress() {}

    private static AdvancementHolder advancement(ServerPlayer player, String name) {
        //? if <1.21.11 {
        return player.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath("riftgun", "scorched/" + name));
        //?} else {
        /*return player.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("riftgun", "scorched/" + name));
        *///?}
    }

    private static void award(ServerPlayer player, String name, String criterion) {
        var entry = advancement(player, name);
        if (entry != null) player.getAdvancements().award(entry, criterion);
    }

    public static void trade(ServerPlayer player, ScorchedVillager vendor, MerchantOffer offer) {
        //? if <1.21.11 {
        var job = vendor.getVillagerData().getProfession();
        //?} else {
        /*var job = vendor.getVillagerData().profession().value();
        *///?}
        award(player, "trade", "get");
        award(player, "free_trade", BuiltInRegistries.VILLAGER_PROFESSION.getKey(job).toString());

        var cost = offer.getBaseCostA();
        var result = offer.getResult();
        if (result.is(CityContent.COIN.get()) && isWater(cost)) {
            if (job == CityContent.KEEPER.get() && cost.is(Items.WATER_BUCKET)) award(player, "water", "get");
            creditWater(player, result.getCount());
        } else if (cost.is(CityContent.COIN.get())) {
            if (job == CityContent.GROWER.get() && result.is(CityContent.CONCENTRATE.get()))
                award(player, "sugar_free", "get");
            if ((job == CityContent.KEEPER.get() || job == CityContent.MINER.get())
                    && result.is(Items.FILLED_MAP) && offer.getCostB().is(Items.COMPASS))
                award(player, "buy_map", "get");
        }
    }

    private static boolean isWater(ItemStack stack) {
        return stack.is(Items.WATER_BUCKET) || stack.is(Items.SPLASH_POTION)
            && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
    }

    // Vanilla owns persistence, progress text, rewards and /advancement revoke.
    private static void creditWater(ServerPlayer player, int coins) {
        var entry = advancement(player, "disaster_capitalism");
        if (entry == null) return;
        var tracker = player.getAdvancements();
        var progress = tracker.getOrStartProgress(entry);
        if (progress.isDone()) return;
        for (String criterion : progress.getRemainingCriteria()) {
            tracker.award(entry, criterion);
            if (--coins == 0) break;
        }
    }

    public static void drink(ServerPlayer player) {
        DRINKS.put(player, player.level().getGameTime());
    }

    public static void harvest(ServerPlayer player, BlockState state) {
        if (!state.is(Blocks.DIAMOND_ORE) && !state.is(Blocks.DEEPSLATE_DIAMOND_ORE)) return;
        Long start = DRINKS.remove(player);
        if (start == null) return;
        long elapsed = player.level().getGameTime() - start;
        if (elapsed >= 0 && elapsed <= 200) award(player, "another_shift", "get");
    }
}
