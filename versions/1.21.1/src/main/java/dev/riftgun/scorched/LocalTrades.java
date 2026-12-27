package dev.riftgun.scorched;

import dev.riftgun.scorched.fluid.GlowJuice;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.npc.VillagerProfession;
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
    private void rare(ItemCost cost,int pay,int limit) {
        offers.add(new MerchantOffer(cost,new ItemStack(coin,pay),limit,xp,0));
    }
    private void potion(Item item,Holder<Potion> type,int pay,int limit) {
        rare(new ItemCost(item).withComponents(b->b.expect(DataComponents.POTION_CONTENTS,new PotionContents(type))),pay,limit);
    }
    private void fire(int variant) {
        switch(variant) {
            case 0 -> potion(POTION,Potions.FIRE_RESISTANCE,24,2);
            case 1 -> potion(POTION,Potions.LONG_FIRE_RESISTANCE,48,1);
            case 2 -> potion(SPLASH_POTION,Potions.FIRE_RESISTANCE,32,2);
            case 3 -> potion(SPLASH_POTION,Potions.LONG_FIRE_RESISTANCE,56,1);
        }
    }

    static void unlock(ScorchedVillager v,MerchantOffers offers) {
        int rank=v.getVillagerData().getLevel();
        var job=v.getVillagerData().getProfession();
        var t=new LocalTrades(offers,rank);
        var juice=GlowJuice.BUCKET.get();
        int choice=Math.floorMod(v.getUUID().hashCode(),4);
        if(job==CityContent.KEEPER.get()) {
            switch(rank) {
                case 1 -> { t.potion(SPLASH_POTION,Potions.WATER,20,3); t.rare(new ItemCost(WATER_BUCKET),48,2); t.sell(12,BUCKET,1); }
                case 2 -> t.fire(0);
                case 3 -> t.fire(2);
                case 4 -> t.fire(1);
                case 5 -> t.fire(3);
            }
        } else if(job==CityContent.GROWER.get()) {
            switch(rank) {
                case 1 -> { t.buy(GLOW_BERRIES,24,1); t.sell(1,GLOW_BERRIES,8); }
                case 2 -> { t.sell(4,CityContent.FARM.get(),1); t.potion(SPLASH_POTION,Potions.WATER,12,3); }
                case 3 -> offers.add(new MerchantOffer(new ItemCost(t.coin,2),Optional.of(new ItemCost(BUCKET)),new ItemStack(juice),8,t.xp,.05f));
                case 4 -> { t.sell(14,juice,1); if(choice%2==0) t.rare(new ItemCost(WATER_BUCKET),32,2); }
                case 5 -> t.sell(4,CityContent.PRESS.get(),1);
            }
        } else if(job==CityContent.MINER.get()) {
            switch(rank) {
                case 1 -> { t.buy(COAL,8,1); t.buy(RAW_COPPER,4,1); }
                case 2 -> { t.buy(RAW_IRON,1,1); t.potion(SPLASH_POTION,Potions.WATER,8,3); }
                case 3 -> t.sell(6,IRON_INGOT,1);
                case 4 -> t.fire(choice);
                case 5 -> t.sell(12,BUCKET,1);
            }
        } else if(job==VillagerProfession.MASON) {
            switch(rank) {
                case 1 -> { t.buy(Blocks.STONE,32,1); t.sell(2,Blocks.STONE_BRICKS,16); }
                case 2 -> t.buy(Blocks.ANDESITE,16,1);
                case 3 -> t.sell(4,Blocks.CHISELED_STONE_BRICKS,8);
                case 4 -> t.sell(3,Blocks.POLISHED_ANDESITE,12);
                case 5 -> t.sell(5,Blocks.CHISELED_DEEPSLATE,8);
            }
        } else if(job==VillagerProfession.ARMORER) {
            switch(rank) {
                case 1 -> { t.buy(IRON_INGOT,1,2); t.sell(16,IRON_BOOTS,1); }
                case 2 -> t.sell(20,IRON_HELMET,1);
                case 3 -> t.fire(choice);
                case 4 -> t.sell(28,IRON_LEGGINGS,1);
                case 5 -> { t.sell(32,IRON_CHESTPLATE,1); if(choice%2==1) t.fire(choice-1); }
            }
        }
    }
}
