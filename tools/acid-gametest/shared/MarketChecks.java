package dev.riftgun.scorched;

import com.mojang.authlib.GameProfile;
import dev.riftgun.acid.AcidContent;
import dev.riftgun.adventure.progression.TradeProgress;
import dev.riftgun.flora.Flora;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;

final class MarketChecks {
    private final Shopper player;
    private final Function<String, AdvancementHolder> lookup;

    // NeoForge deliberately ignores advancement grants to FakePlayer.
    private static final class Shopper extends ServerPlayer {
        Shopper(ServerLevel level) {
            super(level.getServer(), level, new GameProfile(UUID.randomUUID(), "Shopper"), ClientInformation.createDefault());
            connection = FakePlayerFactory.getMinecraft(level).connection;
            setGameMode(GameType.SURVIVAL);
        }

        void consume(ItemStack stack) {
            setItemInHand(InteractionHand.MAIN_HAND, stack);
            startUsingItem(InteractionHand.MAIN_HAND);
            completeUsingItem();
        }
    }

    MarketChecks(ServerLevel level, Function<String, AdvancementHolder> lookup) {
        this.lookup = lookup;
        player = new Shopper(level);
        var stew = Flora.STEW.get().getDefaultInstance();
        check(stew.getMaxStackSize() == 16, "Stew stack");
        player.consume(stew);
        check(player.getMainHandItem().is(Items.BOWL) && player.getMaxHealth() == 19, "Bowl and corrosion");
        check(progress("acid/stew").isDone() && progress("acid/corrosion").isDone(), "Stew advancements");
        player.removeEffect(AcidContent.CORROSION);
        player.getInventory().setItem(9, AcidContent.CORE.get().getDefaultInstance());
        player.addEffect(new MobEffectInstance(AcidContent.CORROSION, 20, 9));
        player.setHealth(11);
        player.consume(new ItemStack(Flora.STEW.get(), 2));
        var effect = player.getEffect(AcidContent.CORROSION);
        check(effect.getDuration() == 3600 && effect.getAmplifier() == 9 && player.getHealth() == 11,
            "Refresh X without healing");
        check(player.getMainHandItem().getCount() == 1 && player.getMainHandItem().is(Flora.STEW.get()), "Stack remainder");
        player.addEffect(new MobEffectInstance(AcidContent.CORROSION, 6000, 9));
        player.consume(new ItemStack(Flora.STEW.get()));
        check(player.getEffect(AcidContent.CORROSION).getDuration() == 6000, "Preserve longer corrosion");

        // The drink may have been bought by someone else.
        player.consume(new ItemStack(CityContent.CONCENTRATE.get()));
        TradeProgress.harvest(player, Blocks.STONE.defaultBlockState());
        check(!progress("scorched/another_shift").isDone(), "Wrong ore");
        TradeProgress.harvest(player, Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState());
        check(progress("scorched/another_shift").isDone(), "Drink before mining");
    }

    private AdvancementProgress progress(String id) {
        var entry = lookup.apply(id);
        check(entry != null, "Missing " + id);
        return player.getAdvancements().getOrStartProgress(entry);
    }

    private void trade(ScorchedVillager vendor, MerchantOffer offer) {
        NeoForge.EVENT_BUS.post(new TradeWithVillagerEvent(player, offer, vendor));
    }

    void visit(ScorchedVillager vendor, MerchantOffers offers) {
        var first = offers.getFirst();
        trade(vendor, first);
        for (var offer : offers) {
            var item = offer.getResult();
            if (item.is(Items.FILLED_MAP) || item.is(CityContent.CONCENTRATE.get())) trade(vendor, offer);
        }
        if (!first.getBaseCostA().is(Items.SPLASH_POTION)) return;
        int fireOffers = 0;
        for (var offer : offers) {
            var cost = offer.getBaseCostA();
            if (cost.is(Items.WATER_BUCKET)) check(offer.getMaxUses() == 4, "Keeper bucket quota");
            if (cost.is(Items.POTION) || cost.is(Items.SPLASH_POTION)) {
                if (cost.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS).is(Potions.WATER))
                    check(offer.getMaxUses() == 6, "Keeper water bottle quota");
                else {
                    check(offer.getMaxUses() == 3, "Keeper fire resistance quota");
                    fireOffers++;
                }
            }
        }
        check(fireOffers == 4, "Keeper potion tiers");
        var counter = progress("scorched/disaster_capitalism");
        var fire = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.FIRE_RESISTANCE);
        trade(vendor, offers.stream().filter(o -> o.satisfiedBy(fire, ItemStack.EMPTY)).findFirst().orElseThrow());
        check(counter.getPercent() == 6f / 256, "Only splash water counts");
        var bucket = offers.stream().filter(o -> o.getBaseCostA().is(Items.WATER_BUCKET)).findFirst().orElseThrow();
        for (int i = 0; i < 13; i++) trade(vendor, bucket);
        check(counter.getPercent() == 240f / 256, "Cumulative water sales");
        trade(vendor, bucket);
        check(counter.isDone(), "Four stacks with overshoot");
    }

    void finish() {
        for (String id : java.util.List.of("trade", "free_trade", "water", "sugar_free", "buy_map", "disaster_capitalism"))
            check(progress("scorched/" + id).isDone(), "Missing trade advancement " + id);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
