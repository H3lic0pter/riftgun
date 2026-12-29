package dev.riftgun.scorched;

import dev.riftgun.RiftGun;
import dev.riftgun.scorched.fluid.GlowJuice;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.*;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.EntityHitResult;

public final class CivilizationChecks {
    private static void check(boolean ok,String msg) {
        if (!ok) throw new IllegalStateException(msg);
    }

    public static void run(ServerLevel level) {
        var pos=new BlockPos(8,180,8);
        var resident=(ScorchedVillager)Residents.create(level,false);
        resident.snapTo(pos,0,0);
        level.getChunkAt(pos);
        check(level.addFreshEntity(resident),"Resident spawn");
        check(level.getEntitiesOfClass(ScorchedVillager.class,resident.getBoundingBox()).contains(resident),"Inactive test chunk");
        try {
            wet(level,resident);
            trade(level,resident);
            press(level,pos.east(3));
            System.out.println("Civilization checks passed");
        } finally {
            resident.discard();
        }
    }

    private static void wet(ServerLevel level,ScorchedVillager target) {
        class Bottle extends ThrownSplashPotion {
            Bottle() { super(level,target.getX(),target.getY(),target.getZ(),new ItemStack(Items.SPLASH_POTION)); }
            void hit(Item item) {
                hitStack(PotionContents.createItemStack(item,Potions.WATER));
            }
            void hitStack(ItemStack stack) {
                setItem(stack);
                onHit(new EntityHitResult(target));
            }
        }
        new Bottle().hit(Items.LINGERING_POTION);
        check(!target.hasEffect(RiftGun.WET),"Lingering applied wet");
        var custom=PotionContents.createItemStack(Items.SPLASH_POTION,Potions.WATER);
        custom.set(DataComponents.POTION_CONTENTS,new PotionContents(Potions.WATER)
            .withEffectAdded(new MobEffectInstance(MobEffects.SPEED,20)));
        new Bottle().hitStack(custom);
        check(!target.hasEffect(RiftGun.WET),"Custom water applied wet");
        target.addEffect(new MobEffectInstance(RiftGun.SUNBURN,100));
        new Bottle().hit(Items.SPLASH_POTION);
        check(target.hasEffect(RiftGun.WET) && target.getEffect(RiftGun.WET).getDuration()==600
            && !target.hasEffect(RiftGun.SUNBURN),"Splash did not protect");
        target.setRemainingFireTicks(77);
        check(ScorchedWorld.tick(target,level,19)==0 && target.getRemainingFireTicks()==77,"Real fire lost");
        target.clearFire();
        Wetness.tick(target,level.getServer().overworld());
        check(!target.hasEffect(RiftGun.WET),"Wet outside dimension");
        var pos=target.blockPosition();
        var old=level.getBlockState(pos);
        level.setBlock(pos,GlowJuice.BLOCK.get().defaultBlockState(),2);
        target.baseTick();
        check(!target.hasEffect(RiftGun.WET),"Juice applied wet");
        level.setBlock(pos,Blocks.WATER.defaultBlockState(),2);
        target.baseTick();
        check(target.hasEffect(RiftGun.WET) && target.getEffect(RiftGun.WET).getDuration()==400,"Immersion "+target.isInWater()+" "+target.getEffect(RiftGun.WET));
        var held=target.getEffect(RiftGun.WET);
        for (int i=0;i<60;i++) target.baseTick();
        check(held==target.getEffect(RiftGun.WET) && held.getDuration()==400,"Wet instance replaced while immersed");
        target.removeEffect(RiftGun.WET);
        target.baseTick();
        check(target.getEffect(RiftGun.WET).getDuration()==400,"Wet not restored after removal");
        new Bottle().hit(Items.SPLASH_POTION);
        Wetness.tick(target,level);
        check(target.getEffect(RiftGun.WET).getDuration()==600,"Water shortened splash");
        level.setBlock(pos,old,2);
        target.baseTick();
        check(target.getEffect(RiftGun.WET).getDuration()==599,"Splash must count down outside water");
    }

    private static void trade(ServerLevel level,ScorchedVillager v) {
        var jobs=net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION;
        var ordinary=EntityType.VILLAGER.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        check(!net.neoforged.neoforge.event.EventHooks.canLivingConvert(v,EntityType.ZOMBIE_VILLAGER,t->{})
            && net.neoforged.neoforge.event.EventHooks.canLivingConvert(ordinary,EntityType.ZOMBIE_VILLAGER,t->{}),
            "Zombie conversion isolation");
        check(!level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.CAN_START_RAID,v.position()) && v.getMaxHealth()==20,"Resident defaults");
        check(v.getBreedOffspring(level,ordinary)==null && ordinary.getBreedOffspring(level,v)==null
            && v.getBreedOffspring(level,v) instanceof ScorchedVillager,"Mixed child");
        v.getInventory().addItem(new ItemStack(Items.GLOW_BERRIES,11));
        check(!v.canBreed(),"Insufficient berries");
        v.getInventory().addItem(new ItemStack(Items.GLOW_BERRIES));
        check(v.canBreed(),"Berries ignored");
        for (var b:java.util.List.of(CityContent.PRESS.get(),CityContent.SORTER.get(),CityContent.WATER_DESK.get())) {
            var poi=PoiTypes.forState(b.defaultBlockState()).orElseThrow();
            check(Residents.jobs(v,jobs.getOrThrow(VillagerProfession.NONE)).value().acquirableJobSite().test(poi)
                && !Residents.jobs(ordinary,jobs.getOrThrow(VillagerProfession.NONE)).value().acquirableJobSite().test(poi),"POI isolation");
        }
        var market = new MarketChecks(level, id -> level.getServer().getAdvancements().get(
            net.minecraft.resources.Identifier.parse("riftgun:" + id)));
        for (var job:java.util.List.of(jobs.getOrThrow(VillagerProfession.ARMORER).value(),jobs.getOrThrow(VillagerProfession.MASON).value(),
                CityContent.MINER.get(),CityContent.GROWER.get(),CityContent.KEEPER.get())) {
            v.setVillagerData(v.getVillagerData().withProfession(jobs.wrapAsHolder(job)).withLevel(1));
            var offers=v.getOffers();
            for(int rank=2;rank<=5;rank++) {
                int before=offers.size();
                v.setVillagerData(v.getVillagerData().withLevel(rank));
                LocalTrades.unlock(v,offers);
                if (rank==5) TradeMaps.tick(level,Long.MAX_VALUE);
                check(offers.size()>before,"Empty tier "+rank);
            }
            market.visit(v, offers);
            for(var deal:offers) check(deal.getCostA().is(CityContent.COIN.get()) != deal.getResult().is(CityContent.COIN.get()),"Currency");
            if(job==CityContent.KEEPER.get() || job==CityContent.MINER.get()) {
                boolean city=job==CityContent.KEEPER.get();
                var map=offers.stream().filter(o->o.getResult().is(Items.FILLED_MAP)).findFirst().orElseThrow();
                check(map.getCostA().getCount()==(city?64:32) && map.getCostB().is(Items.COMPASS),"Explorer price");
                var mark=map.getResult().get(DataComponents.MAP_DECORATIONS).decorations().get("+");
                check(mark!=null && map.getResult().has(DataComponents.MAP_ID),"Explorer marker");
                if(city) {
                    var pos=BlockPos.containing(mark.x(),0,mark.z());
                    var chunk=level.getChunkAt(pos);
                    check(level.structureManager().startsForStructure(chunk.getPos(),s->s instanceof dev.riftgun.scorched.worldgen.settlement.SettlementStructure)
                        .stream().flatMap(s->s.getPieces().stream()).anyMatch(piece->
                            piece instanceof dev.riftgun.scorched.worldgen.settlement.ChamberPiece room
                            && room.plan().state==dev.riftgun.scorched.worldgen.settlement.ChamberPlan.State.DEAD
                            && room.getLocatorPosition().atY(0).equals(pos)),"Dead city entrance");
                } else check(mark.type().value().assetId().toString().equals("riftgun:lighthouse"),"Tower marker");
                map.increaseUses();
                v.restock();
                check(!offers.contains(map),"Map restocked");
            }
            if(job==CityContent.GROWER.get()) {
                var juice=offers.stream().filter(o->o.getResult().is(CityContent.CONCENTRATE.get())).findFirst().orElseThrow();
                var consumer=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
                var bottle=juice.getResult().copy().finishUsingItem(level,consumer);
                check(juice.getCostA().getCount()==32 && bottle.is(Items.GLASS_BOTTLE)
                    && consumer.getEffect(MobEffects.HASTE).getDuration()==9600,"Concentrate");
                consumer.removeEffect(MobEffects.HASTE);
            }
            if(job==jobs.getOrThrow(VillagerProfession.ARMORER).value()) {
                for(var item:java.util.List.of(Items.DIAMOND_HELMET,Items.DIAMOND_BOOTS,Items.DIAMOND_CHESTPLATE,Items.DIAMOND_LEGGINGS))
                    check(offers.stream().anyMatch(o->o.getResult().is(item)),"Missing diamond armor");
                check(offers.stream().noneMatch(o->o.getResult().is(Items.ENCHANTED_BOOK)),"Book for sale");
            }
            if(job!=CityContent.KEEPER.get()) continue;
            check(offers.stream().anyMatch(o->o.getResult().is(Items.BUCKET) && o.getCostA().getCount()==12),
                "Bucket price");
            var water=offers.getFirst();
            var splash=PotionContents.createItemStack(Items.SPLASH_POTION,Potions.WATER);
            check(water.satisfiedBy(splash,ItemStack.EMPTY) && water.getResult().getCount()==6,"Splash price");
            splash.set(DataComponents.POTION_CONTENTS,new PotionContents(Potions.WATER)
                .withEffectAdded(new MobEffectInstance(MobEffects.POISON,5)));
            check(!water.satisfiedBy(splash,ItemStack.EMPTY) && !water.satisfiedBy(
                PotionContents.createItemStack(Items.POTION,Potions.WATER),ItemStack.EMPTY),"Fake water");
            check(offers.stream().anyMatch(o->o.satisfiedBy(PotionContents.createItemStack(Items.POTION,
                Potions.LONG_FIRE_RESISTANCE),ItemStack.EMPTY) && o.getResult().getCount()==40),"Long fire resistance");
            water.increaseUses();
            v.restock();
            check(water.getUses()==0,"Restock");
        }
        market.finish();
    }

    private static void press(ServerLevel level,BlockPos pos) {
        level.setBlock(pos,CityContent.PRESS.get().defaultBlockState(),3);
        level.setBlock(pos.below(),Blocks.HOPPER.defaultBlockState(),3);
        var be=(PressInventory)level.getBlockEntity(pos);
        check(HopperBlockEntity.addItem(null,be,new ItemStack(Items.GLOW_BERRIES,8),Direction.UP).isEmpty(),"Berry input");
        check(!HopperBlockEntity.addItem(null,be,new ItemStack(Items.BUCKET),Direction.UP).isEmpty(),"Bucket from top");
        check(HopperBlockEntity.addItem(null,be,new ItemStack(Items.BUCKET),Direction.EAST).isEmpty(),"Bucket input");
        for(int tick=1;tick<=108;tick++) {
            be.process(level,level.getBlockState(pos));
            check(level.getBlockState(pos).getAnalogOutputSignal(level,pos,net.minecraft.core.Direction.NORTH)==(tick==108 ? 15 : Math.min(tick,8)),"Press tick "+tick);
        }
        be.process(level,level.getBlockState(pos));
        var hopper=(HopperBlockEntity)level.getBlockEntity(pos.below());
        check(HopperBlockEntity.suckInItems(level,hopper) && hopper.getItem(0).is(GlowJuice.BUCKET.get())
            && be.isEmpty(),"Press output");
        hopper.clearContent();
        level.removeBlock(pos,false);
        level.removeBlock(pos.below(),false);
    }
}
