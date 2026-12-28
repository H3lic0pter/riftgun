package dev.riftgun.scorched;

import dev.riftgun.scorched.worldgen.settlement.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.neoforged.neoforge.event.EventHooks;

public final class RuinChecks {
    private static void check(boolean ok,String msg) {
        if (!ok) throw new IllegalStateException(msg);
    }

    public static void run(ServerLevel world,Player player) {
        PlotChecks.run(world);
        movement(player);
        ledge(world,player);
        var pos=new BlockPos(8,181,8);
        var enchant=world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(TwilightStrider.KEY);
        for (var block:java.util.List.of(CityContent.CABINET.get(),CityContent.COPPER_CABINET.get(),Blocks.BARREL)) {
            world.setBlock(pos,block.defaultBlockState(),3);
            var cabinet=(BarrelBlockEntity)world.getBlockEntity(pos);
            check(cabinet.getDisplayName().equals(block==Blocks.BARREL ? Component.translatable("container.barrel")
                : block.getName()),"Wrong title "+cabinet.getDisplayName());
            var named=new net.minecraft.world.item.ItemStack(block);
            named.set(DataComponents.CUSTOM_NAME,Component.literal("test"));
            cabinet.applyComponentsFromItemStack(named);
            check(cabinet.getDisplayName().getString().equals("test"),"Lost custom name");
            for (String name:java.util.List.of("survey","strider","household","overgrown","foundry","vault",
                    "crypt","mine","refuge","camp","deserted_camp")) {
                cabinet.clearContent();
                cabinet.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath(
                    "riftgun","chests/scorched/"+name)),1234L);
                check(!cabinet.isEmpty(),"Empty table "+name);
                if (name.equals("survey") || name.equals("strider")) {
                    var item=java.util.stream.IntStream.range(0,27).mapToObj(cabinet::getItem)
                        .filter(s->!s.isEmpty()).findFirst().orElseThrow();
                    if (name.equals("survey")) {
                        dev.riftgun.adventure.structure.ChartRequests.inventory(world,item);
                        dev.riftgun.adventure.structure.ChartTest.finish(world,item);
                        check(item.is(Items.FILLED_MAP) && item.has(DataComponents.MAP_ID),"Missing map "+item);
                        var mark=item.get(DataComponents.MAP_DECORATIONS).decorations().get("+");
                        check(mark.type().value().assetId().toString().equals("riftgun:reservoir"),"Missing water marker");
                        var target=BlockPos.containing(mark.x(),0,mark.z());
                        world.getChunkAt(target);
                        check(world.structureManager().startsForStructure(new ChunkPos(target),s->s instanceof Excavation)
                            .stream().anyMatch(s->s.getPieces().getFirst() instanceof DigPiece dig
                            && dig.origin().getX()==target.getX() && dig.origin().getZ()==target.getZ()
                            && dig.protects(dig.origin())),"Map missed reservoir "+target);
                    } else check(item.is(Items.ENCHANTED_BOOK) && item.get(DataComponents.STORED_ENCHANTMENTS)
                        .getLevel(enchant)>0,"Missing book");
                }
            }
            cabinet.clearContent();
            world.removeBlock(pos,false);
        }
        loot(world,pos);
        for(var state:java.util.List.of(ChamberPlan.State.DEAD,ChamberPlan.State.ABANDONED)) city(world,state);
        System.out.println("Ruin checks passed");
    }

    private static void loot(ServerLevel level,BlockPos pos) {
        level.setBlock(pos,CityContent.COPPER_CABINET.get().defaultBlockState(),3);
        var cabinet=(BarrelBlockEntity)level.getBlockEntity(pos);
        var enchant=level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(TwilightStrider.KEY);
        var rng=new java.util.Random(734);
        int apples=0,enchanted=0,books=0,maps=0;
        long millis=0;
        for(int i=0;i<1064;i++) {
            boolean water=i>=1000;
            cabinet.clearContent();
            String name=water?"vault_water":"vault";
            cabinet.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath(
                "riftgun","chests/scorched/"+name)),rng.nextLong());
            long start=System.nanoTime();
            check(!cabinet.isEmpty(),"Empty "+name);
            if(water) millis+=System.nanoTime()-start;
            int count=0,coins=0;
            boolean splash=false,gear=false,apple=false,rare=false;
            for(int slot=0;slot<27;slot++) {
                var stack=cabinet.getItem(slot);
                if(stack.isEmpty()) continue;
                if(stack.is(Items.ENCHANTED_BOOK) && stack.get(DataComponents.STORED_ENCHANTMENTS).getLevel(enchant)>0) count++;
                if(stack.is(CityContent.COIN.get())) coins+=stack.getCount();
                if(stack.is(Items.FILLED_MAP)) maps++;
                if(stack.is(Items.SPLASH_POTION)) splash=stack.get(DataComponents.POTION_CONTENTS)
                    .is(net.minecraft.world.item.alchemy.Potions.LONG_FIRE_RESISTANCE);
                if(stack.isDamageableItem() && stack.isEnchanted()) gear=true;
                apple|=stack.is(Items.GOLDEN_APPLE);
                rare|=stack.is(Items.ENCHANTED_GOLDEN_APPLE);
                check(!stack.is(Items.GLOW_BERRIES) && !stack.is(Items.AMETHYST_SHARD)
                    && !stack.is(Items.DIAMOND_HORSE_ARMOR),"Obsolete vault loot");
            }
            check(coins>=6 && gear,"Missing guaranteed rewards "+i);
            check(water ? splash && count>=1 && count<=2 : !splash && count==0,"Book or potion "+i);
            books+=count;
            if (!water && apple) apples++;
            if (!water && rare) enchanted++;
        }
        System.out.println("Vault trials 1000 apples="+apples+" enchanted="+enchanted+
            ", 64 water books="+books+" maps="+maps+" total ms="+millis/1000000);
        check(apples>400 && apples<560 && enchanted>20 && enchanted<80 && maps==64,"Vault distribution");
        cabinet.clearContent();
        level.removeBlock(pos,false);
    }

    private static void movement(Player p) {
        double speed=p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double jump=p.getAttributeValue(Attributes.JUMP_STRENGTH);
        TwilightStrider.apply(p,2,0);
        for(int i=0;i<9;i++) TwilightStrider.apply(p,2,15);
        check(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-1.3*speed)<1e-6,"Premature light change");
        TwilightStrider.apply(p,2,15);
        p.jumpFromGround();
        double height=0;
        for(double dy=p.getDeltaMovement().y;dy>0;dy=(dy-.08)*.98) height+=dy;
        check(height>3 && height<3.15,"Jump height "+height);
        for(int i=0;i<10;i++) TwilightStrider.apply(p,1,8);
        check(Math.abs(p.getAttributeValue(Attributes.JUMP_STRENGTH)-1.16*jump)<1e-6,"Middle band");
        TwilightStrider.apply(p,0,8);
        check(p.getAttributeValue(Attributes.JUMP_STRENGTH)==jump && p.getAttributeValue(Attributes.MOVEMENT_SPEED)==speed,
            "Modifiers persisted");
        System.out.println("Strider height "+height);
    }

    private static void ledge(ServerLevel world,Player player) {
        var start=new BlockPos(8,180,8);
        for(int x=0;x<4;x++) {
            for(int y=-1;y<6;y++) world.setBlock(start.offset(x,y,0),
                (y<0 || x>0 && y<3 ? Blocks.STONE : Blocks.AIR).defaultBlockState(),3);
        }
        var wearer=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(world);
        var boots=new net.minecraft.world.item.ItemStack(Items.IRON_BOOTS);
        boots.enchant(world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(TwilightStrider.KEY),2);
        var slot=net.minecraft.world.entity.EquipmentSlot.FEET;
        wearer.setPos(8.5,180,8.5);
        wearer.setItemSlot(slot,boots);
        var event=new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(wearer);
        TwilightStrider.tick(event);
        check(wearer.getAttribute(Attributes.JUMP_STRENGTH).getValue()>.42 ||
            wearer.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(
                ResourceLocation.fromNamespaceAndPath("riftgun","twilight_strider"))!=null,"Boot lookup");
        wearer.setItemSlot(slot,net.minecraft.world.item.ItemStack.EMPTY);
        TwilightStrider.tick(event);
        check(wearer.getAttribute(Attributes.JUMP_STRENGTH).getModifier(
            ResourceLocation.fromNamespaceAndPath("riftgun","twilight_strider"))==null,"Unequip");
        player.setPos(8.5,180,8.5);
        player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        player.setOnGround(true);
        TwilightStrider.apply(player,2,15);
        player.jumpFromGround();
        for(int tick=0;tick<14 && (tick==0 || !player.onGround());tick++) {
            player.setDeltaMovement(.22,player.getDeltaMovement().y,0);
            player.travel(net.minecraft.world.phys.Vec3.ZERO);
        }
        check(player.getY()==183 && player.getX()>9 && player.onGround(),"Missed 3 block ledge "+player.position());
        TwilightStrider.apply(player,0,0);
        for(int x=0;x<4;x++) for(int y=-1;y<3;y++) world.removeBlock(start.offset(x,y,0),false);
    }

    private static void city(ServerLevel world,ChamberPlan.State state) {
        var n=new Network(world.getSeed());
        for(int i=-12;i<=12;i++) for(int j=-12;j<=12;j++) {
            var p=Network.candidate(world.getSeed(),i,j,40,17,Network.CITY_SALT);
            var plan=new ChamberPlan(n.layout(p));
            if(plan.state!=state || plan.size!=ChamberPlan.Size.SMALL) continue;
            var chunk=world.getChunkAt(new BlockPos(p.x(),0,p.z()));
            var starts=world.structureManager().startsForStructure(chunk.getPos(),s->s instanceof SettlementStructure);
            if(starts.isEmpty()) continue;
            var piece=(ChamberPiece)starts.getFirst().getPieces().getFirst();
            var origin=piece.origin();
            var city=plan.city;
            int cabinets=0,vaults=0,spawners=0;
            for(var plot:city.plots) {
                int y=city.roadHeight(plot.z())+1;
                int count=0,copper=0,cages=0;
                for(int u=-2;u<=2;u++) for(int v=1;v<=5;v++) {
                    var at=origin.offset(plot.x(u,v),y,plot.z(u,v));
                    world.getChunkAt(at);
                    if(world.getBlockEntity(at) instanceof BarrelBlockEntity cabinet) {
                        check(cabinet.getLootTable()!=null,"Unstocked cabinet "+at);
                        if(cabinet.getBlockState().is(CityContent.COPPER_CABINET.get())) copper++;
                        count++;
                    }
                    if(world.getBlockEntity(at) instanceof SpawnerBlockEntity) cages++;
                }
                check(cages==copper && copper<=1,"Mismatched vault "+plot);
                if(count==0) continue;
                check(count==(plot.use()==CityPlan.Use.STORE?6-cages:plot.use()==CityPlan.Use.MINE?2:1),"Partial group "+plot);
                var marker=copper>0 ? Blocks.EXPOSED_CUT_COPPER : Blocks.CHISELED_STONE_BRICKS;
                check(world.getBlockState(origin.offset(plot.x(),y-1,plot.z())).is(marker),"Missing threshold");
                for(int v=-1;v<=1;v++) {
                    var step=origin.offset(plot.x(0,v),y,plot.z(0,v));
                    check((world.isEmptyBlock(step) || world.getBlockState(step).is(Blocks.MOSS_CARPET))
                        && world.isEmptyBlock(step.above()),"Blocked entrance "+step);
                }
                if(copper>0) vaults++;
                else cabinets++;
                spawners+=cages;
            }
            boolean dead=state==ChamberPlan.State.DEAD;
            if(dead) {
                for(int x=-city.ring;x<=city.ring;x++) for(int z=-city.ring;z<=city.ring;z++) {
                    if(Math.max(Math.abs(x),Math.abs(z))!=city.ring || !city.street(x,z)) continue;
                    var step=origin.offset(x,city.roadHeight(z)+1,z);
                    check(world.isEmptyBlock(step) && world.isEmptyBlock(step.above()),"Blocked street "+step);
                }
            }
            check(cabinets>=2 && cabinets<=3 && vaults==(dead ? 1 : 0) && spawners==vaults,
                "Ruin counts "+cabinets+"/"+vaults+"/"+spawners);
            var at=origin.offset(0,city.deck+1,-city.ring);
            world.getChunkAt(at);
            check(RuinSpawns.state(world,at)==state && !piece.protects(at),"Spawn boundary");
            var pool=EventHooks.getPotentialSpawns(world,MobCategory.MONSTER,at,world.getBiome(at)
                .value().getMobSettings().getMobs(MobCategory.MONSTER)).unwrap();
            check(pool.stream().noneMatch(s->s.type==EntityType.ZOMBIE_VILLAGER)
                && pool.stream().anyMatch(s->s.type==EntityType.HUSK)==dead,"Wrong monsters");
            return;
        }
        throw new IllegalStateException("No sample for "+state);
    }
}
