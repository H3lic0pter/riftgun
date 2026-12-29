package dev.riftgun.scorched;

import dev.riftgun.scorched.fluid.GlowJuice;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
//? if <1.21.11 {
import net.minecraft.world.entity.npc.VillagerProfession;
//?} else {
/*import net.minecraft.world.entity.npc.villager.VillagerProfession;
*///?}
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import static net.minecraft.world.item.Items.*;

final class LocalTrades {
    private final MerchantOffers offers;
    private final Item coin=CityContent.COIN.get();
    private final int xp;
    private LocalTrades(MerchantOffers offers,int rank) {
        this.offers=offers;
        xp=switch(rank) {case 1 -> 2; case 2 -> 5; case 3 -> 10; default -> 20;};
    }
    private void buy(ItemLike item,int count,int pay) {
        offers.add(new MerchantOffer(new ItemCost(item,count),new ItemStack(coin,pay),12,xp,.05f));
    }
    private void sell(int price,ItemLike item,int count) {
        offers.add(new MerchantOffer(new ItemCost(coin,price),new ItemStack(item,count),8,xp,.05f));
    }
    private void enchanted(ScorchedVillager v,Item item,int price) {
        var random=v.getRandom();
        var options=item==IRON_PICKAXE
            ? java.util.List.of(Enchantments.EFFICIENCY,Enchantments.UNBREAKING,Enchantments.FORTUNE)
            : java.util.List.of(Enchantments.PROTECTION,Enchantments.FIRE_PROTECTION,Enchantments.UNBREAKING);
        var key=options.get(random.nextInt(options.size()));
        var enchant=v.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        int level=1+random.nextInt(Math.min(3,enchant.value().getMaxLevel()));
        var stack=new ItemStack(item);
        stack.enchant(enchant,level);
        offers.add(new MerchantOffer(new ItemCost(coin,price+(level-1)*(item==IRON_PICKAXE?6:4)),stack,3,xp,.05f));
    }

    static void addMap(MerchantOffers offers,ItemStack map,boolean city) {
        var t=new LocalTrades(offers,5);
        offers.add(new MerchantOffer(new ItemCost(t.coin,city?64:32),
            Optional.of(new ItemCost(COMPASS)),map,1,t.xp,0));
    }

    private void rare(ItemCost cost,int pay,int limit) {
        offers.add(new MerchantOffer(cost,new ItemStack(coin,pay),limit,xp,0));
    }
    private void potion(Item item,Holder<Potion> type,int pay,int limit) {
        rare(new ItemCost(item).withComponents(b->b.expect(DataComponents.POTION_CONTENTS,new PotionContents(type))),pay,limit);
    }
    private void fire(int variant) {
        fire(variant, variant % 2 == 0 ? 2 : 1);
    }
    private void fire(int variant, int limit) {
        switch(variant) {
            case 0 -> potion(POTION,Potions.FIRE_RESISTANCE,24,limit);
            case 1 -> potion(POTION,Potions.LONG_FIRE_RESISTANCE,40,limit);
            case 2 -> potion(SPLASH_POTION,Potions.FIRE_RESISTANCE,32,limit);
            case 3 -> potion(SPLASH_POTION,Potions.LONG_FIRE_RESISTANCE,48,limit);
        }
    }

    static void unlock(ScorchedVillager v,MerchantOffers offers) {
        //? if <1.21.11 {
        int rank=v.getVillagerData().getLevel();
        var job=v.getVillagerData().getProfession();
        //?} else {
        /*int rank=v.getVillagerData().level();
        var job=v.getVillagerData().profession().value();
        *///?}
        var t=new LocalTrades(offers,rank);
        var juice=GlowJuice.BUCKET.get();
        int choice=Math.floorMod(v.getUUID().hashCode(),4);
        if(job==CityContent.KEEPER.get()) {
            switch(rank) {
                case 1 -> { t.potion(SPLASH_POTION,Potions.WATER,6,6); t.rare(new ItemCost(WATER_BUCKET),18,4); t.sell(12,BUCKET,1); }
                case 2 -> { t.fire(0,3); t.sell(2,GLASS_BOTTLE,4); }
                case 3 -> { t.fire(2,3); t.sell(16,SPONGE,1); }
                case 4 -> { t.fire(1,3); t.sell(24,CAULDRON,1); }
                case 5 -> { t.fire(3,3); TradeMaps.request(v,true); }
            }
        } else if(job==CityContent.GROWER.get()) {
            switch(rank) {
                case 1 -> { t.buy(GLOW_BERRIES,24,1); t.sell(1,GLOW_BERRIES,8); }
                case 2 -> { t.sell(4,CityContent.FARM.get(),1); t.potion(SPLASH_POTION,Potions.WATER,4,3); }
                case 3 -> offers.add(new MerchantOffer(new ItemCost(t.coin,2),Optional.of(new ItemCost(BUCKET)),new ItemStack(juice),8,t.xp,.05f));
                case 4 -> { t.sell(14,juice,1); if(choice%2==0) t.rare(new ItemCost(WATER_BUCKET),14,2); }
                case 5 -> { t.sell(4,CityContent.PRESS.get(),1); t.sell(32,CityContent.CONCENTRATE.get(),1); }
            }
        } else if(job==CityContent.MINER.get()) {
            switch(rank) {
                case 1 -> { t.buy(COAL,8,1); t.buy(RAW_COPPER,4,1); t.sell(2,TORCH,16); }
                case 2 -> { t.buy(RAW_IRON,1,1); t.sell(4,COPPER_INGOT,8); t.potion(SPLASH_POTION,Potions.WATER,3,3); }
                case 3 -> t.sell(6,IRON_INGOT,1);
                case 4 -> { t.fire(choice); t.enchanted(v,IRON_PICKAXE,24); }
                case 5 -> TradeMaps.request(v,false);
            }
        //? if <1.21.11 {
        } else if(job==VillagerProfession.MASON) {
        //?} else {
        /*} else if(v.getVillagerData().profession().is(VillagerProfession.MASON)) {
        *///?}
            switch(rank) {
                case 1 -> { t.buy(Blocks.STONE,32,1); t.sell(2,Blocks.STONE_BRICKS,16); }
                case 2 -> { t.buy(Blocks.ANDESITE,16,1); t.sell(2,Blocks.SMOOTH_SANDSTONE,16); }
                case 3 -> t.sell(3,Blocks.CHISELED_STONE_BRICKS,8);
                case 4 -> t.sell(4,Blocks.CHISELED_DEEPSLATE,8);
                case 5 -> t.sell(3,Blocks.POLISHED_ANDESITE,12);
            }
        //? if <1.21.11 {
        } else if(job==VillagerProfession.ARMORER) {
        //?} else {
        /*} else if(v.getVillagerData().profession().is(VillagerProfession.ARMORER)) {
        *///?}
            switch(rank) {
                case 1 -> { t.buy(IRON_INGOT,1,2); t.sell(16,IRON_BOOTS,1); }
                case 2 -> t.sell(20,IRON_HELMET,1);
                case 3 -> { t.fire(choice); t.enchanted(v,IRON_BOOTS,24); }
                case 4 -> {
                    t.enchanted(v,IRON_LEGGINGS,32);
                    t.sell(40,DIAMOND_BOOTS,1);
                    t.sell(48,DIAMOND_HELMET,1);
                }
                case 5 -> {
                    t.enchanted(v,IRON_CHESTPLATE,40);
                    t.sell(56,DIAMOND_LEGGINGS,1);
                    t.sell(64,DIAMOND_CHESTPLATE,1);
                    if(choice%2==1) t.fire(choice-1);
                }
            }
        }
    }
}
