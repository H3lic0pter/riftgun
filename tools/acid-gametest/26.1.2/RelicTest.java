package dev.riftgun.scorched.relic;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.sky.SolarCycle;
import java.util.Comparator;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;

public final class RelicTest {
    private static BlockPos locate(ServerLevel world,String tag) {
        var pos=world.findNearestMapStructure(TagKey.create(Registries.STRUCTURE,
            Identifier.parse("riftgun:"+tag)),BlockPos.ZERO,6,false);
        if (pos==null) throw new IllegalStateException("No "+tag);
        world.getChunkAt(pos);
        return pos;
    }
    public static void relics(GameTestHelper h) {
        dev.riftgun.adventure.structure.LighthouseEditorChecks.check(h);
        var main=h.getLevel();
        var level=main.getServer().getLevel(ScorchedWorld.KEY);
        var tower=locate(level,"lighthouses");
        int x=tower.getX()>>4,z=tower.getZ()>>4;
        boolean forced=level.setChunkForced(x,z,true);
        h.runAfterDelay(10,()->{
            // GameTest environments share the same dimension in arbitrary order.
            var storage=level.getDataStorage();
            var previous=storage.computeIfAbsent(NightSky.FACTORY);
            storage.set(NightSky.FACTORY,new NightSky());
            try { checkRoute(h,level,tower); }
            finally {
                storage.set(NightSky.FACTORY,previous);
                if (forced) level.setChunkForced(x,z,false);
            }
        });
    }

    private static void checkBeds(GameTestHelper h,ServerLevel world,BlockPos foot) {
        var bed=dev.riftgun.scorched.CityContent.BED.get();
        var player=FakePlayerFactory.getMinecraft(world);
        var head=foot.north();
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        for (boolean creative:new boolean[]{false,true}) {
            player.gameMode.changeGameModeForPlayer(creative?net.minecraft.world.level.GameType.CREATIVE:net.minecraft.world.level.GameType.SURVIVAL);
            for (var part:java.util.List.of(foot,head)) {
                var state=bed.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING,Direction.NORTH);
                world.setBlock(foot,state,2);
                world.setBlock(head,state.setValue(net.minecraft.world.level.block.BedBlock.PART,
                    net.minecraft.world.level.block.state.properties.BedPart.HEAD),2);
                h.assertTrue(!state.requiresCorrectToolForDrops() && new ItemStack(Items.WOODEN_PICKAXE).getDestroySpeed(state)>1,"Bed mining");
                h.assertTrue(player.gameMode.destroyBlock(part) && world.isEmptyBlock(foot) && world.isEmptyBlock(head),"Broken bed");
                var drops=world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(foot).inflate(2),e->e.getItem().is(bed.asItem()));
                h.assertTrue(drops.size()==(creative?0:1),"Bed drops "+drops.size()+" at "+part+" creative="+creative);
                drops.forEach(e->e.discard());
            }
        }
        player.gameMode.changeGameModeForPlayer(net.minecraft.world.level.GameType.SURVIVAL);
    }

    private static void checkFlow(GameTestHelper h,ServerLevel world,BlockPos source) {
        var target=source.east();
        for (int x=-1;x<=2;x++) for (int z=-1;z<=1;z++)
            world.setBlockAndUpdate(source.offset(x,-1,z),Blocks.STONE.defaultBlockState());
        // Force a single outlet so vanilla slope selection cannot choose the other three edges.
        for (var side:Direction.Plane.HORIZONTAL) if (side!=Direction.EAST)
            world.setBlockAndUpdate(source.relative(side),Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(source.above(3),Blocks.STONE.defaultBlockState());
        world.setBlockAndUpdate(source,Blocks.WATER.defaultBlockState());
        var water=net.minecraft.world.level.material.Fluids.WATER;
        for (int i=0;i<10;i++) {
            water.tick(world,source,world.getBlockState(source),world.getFluidState(source));
            h.assertTrue(world.isEmptyBlock(target),"Flow must stop before writing exposed water");
        }
        world.setBlockAndUpdate(target.above(3),Blocks.STONE.defaultBlockState());
        h.assertTrue(world.getFluidTicks().hasScheduledTick(source,water),"Reschedule on shade");
        water.tick(world,source,world.getBlockState(source),world.getFluidState(source));
        h.assertTrue(!world.getFluidState(target).isEmpty(),"Sheltered spread");
        world.removeBlock(target.above(3),false);
        dev.riftgun.scorched.Sunlight.flush(world);
        h.assertTrue(world.isEmptyBlock(target) && world.getFluidState(source).isSource(),"Uncovered flow");
        world.setBlockAndUpdate(source,Blocks.AIR.defaultBlockState());
        world.removeBlock(source.above(3),false);
        for (var side:Direction.Plane.HORIZONTAL) if (side!=Direction.EAST)
            world.removeBlock(source.relative(side),false);
        for (int x=-1;x<=2;x++) for (int z=-1;z<=1;z++) world.removeBlock(source.offset(x,-1,z),false);
    }

    private static void checkEclipseSpawns(GameTestHelper h,ServerLevel level,BlockPos at) {
        var main=level.getServer().overworld();
        var original=main.getDefaultClockTime();
        try {
            for (int phase=0;phase<8;phase++) {
                for (int tick:new int[]{6000,13669,13670,18000,22329,22330}) {
                    main.clockManager().setTotalTicks(main.dimensionType().defaultClock().orElseThrow(),phase*24000L+tick);
                    level.updateSkyBrightness();
                    boolean expected=phase==4 && tick>=13670 && tick<22330;
                    int light=level.getMaxLocalRawBrightness(at);
                    h.assertTrue((light<=7)==expected,"Open sky light "+phase+" / "+tick+" light="+light);
                    var random=net.minecraft.util.RandomSource.create(1234L);
                    boolean allowed=false;
                    for(int n=0;n<64;n++)
                        allowed|=net.minecraft.world.entity.monster.Monster.isDarkEnoughToSpawn(level,at,random);
                    h.assertTrue(allowed==expected,"Vanilla darkness check "+phase+" / "+tick);
                }
            }
        } finally {
            main.clockManager().setTotalTicks(main.dimensionType().defaultClock().orElseThrow(),original);
            level.updateSkyBrightness();
        }
        System.out.println("All 8 phases and vanilla darkness checks passed");
    }

    private static void checkRoute(GameTestHelper h,ServerLevel level,BlockPos tower) {
        var main=h.getLevel();
        var player=FakePlayerFactory.getMinecraft(level);
        var devices=level.getChunkAt(tower).getBlockEntities().values().stream()
            .filter(SolarDevice.class::isInstance).map(SolarDevice.class::cast)
            .sorted(Comparator.comparingInt(d->d.getBlockPos().getY())).toList();
        h.assertTrue(devices.size()==4,"Three lenses and one solar core at "+tower);
        var sun=devices.getLast().getBlockPos();
        h.assertTrue(level.getBlockState(sun).getValue(SolarBlock.LOCK)==7,"Tower is locked");
        var core=devices.getLast();
        h.assertTrue(core.depth(0)==26 && core.depth(1)==18 && core.depth(2)==10,"Vertical layout");
        h.assertTrue(SolarDevice.radius(7,2)==.26f && SolarDevice.radius(5,2)==.18f &&
            SolarDevice.radius(5,1)==.10f && SolarDevice.radius(4,1)==0,"Combined shaft radii");
        // Use the ticking test chunk. Remote /locate chunks have terrain but no active entity index.
        var shaft=h.absolutePos(BlockPos.ZERO).above(35);
        checkBeds(h,main,shaft.above(5));
        checkFlow(h,level,sun.above(15));
        checkEclipseSpawns(h,level,sun.above(22));
        var emitter=new SolarDevice(shaft,core.getBlockState());
        var victim=net.minecraft.world.entity.EntityType.COW.create(main,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        victim.snapTo(shaft.getX()+.5,shaft.getY()-6,shaft.getZ()+.5,0,0);
        main.addFreshEntity(victim);
        h.assertTrue(main.getEntity(victim.getUUID())==victim,"Test victim must be tracked");
        main.setBlockAndUpdate(shaft.below(8),Blocks.STONE.defaultBlockState());
        float hp=victim.getHealth();
        emitter.column(main,7);
        victim.invulnerableTime=0;
        emitter.column(main,7);
        h.assertTrue(victim.getHealth()==hp-4,"Column passes through stone, one hit per cooldown, hp="+victim.getHealth());
        victim.discard();
        main.removeBlock(shaft.below(8),false);
        for (int i:new int[]{2,0,1}) {
            var lens=devices.get(i);
            h.assertTrue(SolarDevice.count(lens.getBlockState())==i+1,"Lens order");
            var pos=lens.getBlockPos();
            var state=level.getBlockState(pos);
            int beforeLocks=level.getBlockState(sun).getValue(SolarBlock.LOCK);
            int period=280-40*(i+1);
            float phase=-(level.getGameTime()%period);
            for (int tick=0;tick<period;tick++) {
                double length=SolarDevice.ray(level,pos,i+1,0,phase+tick).length();
                h.assertTrue(length<=6.50001-i,"Beam escaped floor "+i);
            }
            var guard=pos.east(2);
            var previous=level.getBlockState(guard);
            level.setBlockAndUpdate(guard,Blocks.IRON_BARS.defaultBlockState());
            h.assertTrue(Math.abs(SolarDevice.ray(level,pos,i+1,0,phase).length()-(6.5-i))<1e-6,
                "Open window range through iron bars");
            level.setBlockAndUpdate(guard,Blocks.STONE.defaultBlockState());
            h.assertTrue(Math.abs(SolarDevice.ray(level,pos,i+1,0,phase).length()-1.5)<1e-6,"Beam through stone");
            level.setBlockAndUpdate(guard,previous);
            if (i>0) {
                h.assertTrue(level.getBlockState(pos.east()).is(Blocks.YELLOW_STAINED_GLASS),"Missing glass housing");
                h.assertTrue(SolarDevice.ray(level,pos,i+1,0,phase).length()>1.5,"Glass blocked rotating beam");
                level.removeBlock(pos.east(),false);
            }
            state.useWithoutItem(level,player,new net.minecraft.world.phys.BlockHitResult(
                Vec3.atCenterOf(pos),Direction.EAST,pos,false));
            h.assertTrue(level.getBlockState(sun).getValue(SolarBlock.LOCK)==beforeLocks,"Interaction unlocked lens");
            h.assertTrue(state.getDestroyProgress(player,level,pos)>0,"Unbreakable lens");
            h.assertTrue(state.onDestroyedByPlayer(level,pos,player,player.getMainHandItem(),true,state.getFluidState())
                && level.isEmptyBlock(pos) && level.getBlockEntity(pos)==null,"Lens not removed");
            h.assertTrue(level.getBlockState(sun).getValue(SolarBlock.LOCK)==(beforeLocks & ~(1<<i)),"Wrong lock removed");
        }
        h.assertTrue(level.getBlockState(sun).getValue(SolarBlock.LOCK)==0,"Unfinished tower");
        h.assertTrue(net.minecraft.world.level.block.Block.getDrops(
            level.getBlockState(sun),level,sun,level.getBlockEntity(sun),player,ItemStack.EMPTY)
            .stream().anyMatch(i->i.is(Relics.SUN.get().asItem())),"Hand harvest");

        var pool=locate(level,"reservoirs");
        var mirror=BlockPos.betweenClosedStream(pool.below(48),pool).filter(q->level.getBlockState(q).is(Relics.MIRROR.get()))
            .findFirst().orElseThrow(()->new IllegalStateException("Missing mirror "+pool)).immutable();
        h.assertTrue(level.getBlockEntity(mirror) instanceof SolarDevice,"Mirror renderer");
        var cabinet=(net.minecraft.world.level.block.entity.BarrelBlockEntity)level.getBlockEntity(mirror.offset(-5,2,0));
        h.assertTrue(cabinet!=null && cabinet.countItem(Items.GLASS_BOTTLE)>=2 && cabinet.countItem(Items.DIAMOND)>=3
            && cabinet.countItem(Items.GOLDEN_APPLE)>=1 && cabinet.countItem(dev.riftgun.scorched.CityContent.COIN.get())==0,
            "Reservoir treasure missing");
        h.assertTrue(java.util.stream.IntStream.range(0,27).mapToObj(cabinet::getItem)
            .anyMatch(stack->stack.isEnchanted() && stack.getItem().getDescriptionId().startsWith("item.minecraft.diamond_")),
            "Missing enchanted diamond equipment");
        var oldMode=player.gameMode.getGameModeForPlayer();
        player.gameMode.changeGameModeForPlayer(net.minecraft.world.level.GameType.CREATIVE);
        int mapsBefore=player.getInventory().countItem(Items.FILLED_MAP);
        level.getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS),"riftgun debug map dead_city");
        h.assertTrue(player.getInventory().countItem(Items.FILLED_MAP)==mapsBefore+1,"Dead city map command");
        player.gameMode.changeGameModeForPlayer(oldMode);
        System.out.println("Reservoir cabinet and dead city command passed");
        h.assertTrue(level.getFluidState(mirror).isSource() && level.getBlockState(mirror)
            .getShape(level,mirror).max(Direction.Axis.Y)==2.0/16,"Thin waterlogged mirror");
        var originalMirror=level.getBlockState(mirror);
        player.snapTo(mirror.getX()+.5,mirror.getY()+2,mirror.getZ()+.5,0,90);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.GLASS_BOTTLE));
        var night=((net.minecraft.world.InteractionResult.Success)Items.GLASS_BOTTLE.use(level,player,InteractionHand.MAIN_HAND)).heldItemTransformedTo();
        h.assertTrue(night.getUseAnimation()==ItemUseAnimation.BOW,"Raise full bottle");
        h.assertTrue(night.is(Relics.NIGHT.get()) && !LastNight.empty(night),"Filled bottle");
        h.assertTrue(level.getBlockState(mirror).is(Relics.FADED.get()) && level.getFluidState(mirror).isSource(),"Keep pool");
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.GLASS_BOTTLE));
        h.assertTrue(((net.minecraft.world.InteractionResult.Success)Items.GLASS_BOTTLE.use(level,player,InteractionHand.MAIN_HAND)).heldItemTransformedTo().is(Items.POTION),
            "Used mirror must only give ordinary water");
        var grid=net.minecraft.world.item.crafting.CraftingInput.of(3,3,java.util.stream.IntStream.range(0,9)
            .mapToObj(i->i==4 ? new ItemStack(Relics.FADED.get()) : i%2==1 ? new ItemStack(Items.AMETHYST_SHARD) : ItemStack.EMPTY).toList());
        var recipe=level.getServer().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,grid,level).orElseThrow();
        var restored=recipe.value().assemble(grid);
        h.assertTrue(restored.is(Relics.RESTORED.get().asItem()) && restored.getCount()==1,"Restore mirror recipe");
        var decoration=Relics.RESTORED.get().withPropertiesOf(level.getBlockState(mirror));
        level.setBlockAndUpdate(mirror,decoration);
        h.assertTrue(level.getBlockEntity(mirror) instanceof SolarDevice && level.getFluidState(mirror).isSource()
            && decoration.getDestroySpeed(level,mirror)>0 && decoration.getLightEmission(level,mirror)==0,"Decorative mirror");
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.GLASS_BOTTLE));
        h.assertTrue(((net.minecraft.world.InteractionResult.Success)Items.GLASS_BOTTLE.use(level,player,InteractionHand.MAIN_HAND)).heldItemTransformedTo().is(Items.POTION)
            && level.getBlockState(mirror).is(Relics.RESTORED.get()),"Restored mirror must only give water");
        h.assertTrue(net.minecraft.world.level.block.Block.getDrops(decoration,level,mirror,level.getBlockEntity(mirror),player,ItemStack.EMPTY)
            .stream().anyMatch(stack->stack.is(Relics.RESTORED.get().asItem())),"Recover decoration");
        level.setBlockAndUpdate(mirror,originalMirror);
        System.out.println("Restored mirror crafting, projection device, water bottle and drops passed");
        // Pre-waterlogging saves have their source one block above the old mirror.
        var legacy=shaft.east(5);
        var visitor=FakePlayerFactory.getMinecraft(main);
        main.setBlockAndUpdate(legacy,Relics.MIRROR.get().defaultBlockState());
        main.setBlockAndUpdate(legacy.above(),Blocks.WATER.defaultBlockState());
        visitor.snapTo(legacy.getX()+.5,legacy.getY()+2,legacy.getZ()+.5,0,90);
        visitor.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.GLASS_BOTTLE));
        h.assertTrue(((net.minecraft.world.InteractionResult.Success)Items.GLASS_BOTTLE.use(main,visitor,InteractionHand.MAIN_HAND)).heldItemTransformedTo().is(Relics.NIGHT.get())
            && main.getFluidState(legacy.above()).isSource() && main.getFluidState(legacy).isEmpty(),"Legacy pool");
        main.removeBlock(legacy.above(),false);
        main.removeBlock(legacy,false);
        long before=main.getDefaultClockTime();
        main.clockManager().setTotalTicks(main.dimensionType().defaultClock().orElseThrow(),6000);
        night.set(DataComponents.CUSTOM_NAME,Component.literal("QA"));
        night.finishUsingItem(level,player);
        h.assertTrue(LastNight.empty(night) && main.getDefaultClockTime()==6000 && SolarCycle.eclipse(NightSky.time(level)),"Independent eclipse");
        level.updateSkyBrightness();
        h.assertTrue(level.getMaxLocalRawBrightness(sun.above(22))==4,"Bottle eclipse brightness");
        h.assertTrue(night.getUseAnimation()==ItemUseAnimation.BOW,"Raise empty bottle");
        var other=new ItemStack(Relics.NIGHT.get());
        other.finishUsingItem(level,player);
        h.assertTrue(!LastNight.empty(other),"Active eclipse must reject a second bottle");
        h.assertTrue(LastNight.remaining(night,level)==300 && LastNight.remaining(other,level)==0,"Independent cooldown");
        main.clockManager().setTotalTicks(main.dimensionType().defaultClock().orElseThrow(),19000);
        visitor.snapTo(0,200,0,0,-90);
        main.setBlockAndUpdate(new BlockPos(0,204,0),Blocks.TINTED_GLASS.defaultBlockState());
        night.set(Relics.NIGHT_READY_AT.get(),main.getGameTime());
        visitor.setXRot(0);
        night.finishUsingItem(main,visitor);
        h.assertTrue(LastNight.empty(night) && LastNight.remaining(night,main)==0,"Failed capture must not cool down");
        main.removeBlock(new BlockPos(0,204,0),false);
        // Use an already ticking, open column. The lighting engine may still be
        // processing the removal of the tinted glass in the previous column.
        visitor.snapTo(shaft.getX()+.5,200,shaft.getZ()+.5,0,-90);
        h.assertTrue(main.canSeeSky(BlockPos.containing(visitor.getEyePosition())),"Open sky fixture");
        night.finishUsingItem(main,visitor);
        h.assertTrue(!LastNight.empty(night) && main.getDefaultClockTime()==24000 && night.getHoverName().getString().equals("QA"),"Capture dawn");
        night.finishUsingItem(main,visitor);
        h.assertTrue(!LastNight.empty(night) && LastNight.remaining(night,main)==300,"Immediate release blocked");
        night.set(Relics.NIGHT_READY_AT.get(),main.getGameTime());
        night.finishUsingItem(main,visitor);
        h.assertTrue(LastNight.empty(night) && main.getDefaultClockTime()==37000,"Release night");
        main.clockManager().setTotalTicks(main.dimensionType().defaultClock().orElseThrow(),before);
        var source=new BlockPos(8,179,8);
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) main.getChunkAt(source.offset(x*16,0,z*16));
        main.setBlockAndUpdate(source,Relics.SUN.get().defaultBlockState());
        var be=(SolarDevice)main.getBlockEntity(source);
        be.tick(main,be.getBlockState());
        var target=source.east(12);
        h.assertTrue(main.getBlockState(target).is(Relics.LIGHT.get()) && SolarField.lit(main,Vec3.atCenterOf(target)),"Solar reach");
        var tip=source.east(4);
        main.setBlockAndUpdate(tip.below(2),Blocks.SAND.defaultBlockState());
        main.setBlockAndUpdate(tip.below(),Blocks.CACTUS.defaultBlockState()
            .setValue(net.minecraft.world.level.block.CactusBlock.AGE,15));
        SolarLight.project(main,source,true);
        h.assertTrue(main.isEmptyBlock(tip),"Light obstructed cactus");
        main.getBlockState(tip.below()).randomTick(main,tip.below(),main.getRandom());
        h.assertTrue(main.getBlockState(tip).is(Blocks.CACTUS),"Cactus did not grow through light");
        main.removeBlock(tip,false);
        main.removeBlock(tip.below(),false);
        main.removeBlock(tip.below(2),false);
        SolarLight.project(main,source,true);
        h.assertTrue(main.getBlockState(tip).is(Relics.LIGHT.get()),"Light did not recover after harvest");
        main.setBlockAndUpdate(source.east(2),Blocks.STONE.defaultBlockState());
        SolarLight.project(main,source,true);
        h.assertTrue(main.isEmptyBlock(target) && !SolarField.lit(main,Vec3.atCenterOf(target)),"Solar occlusion");
        main.setBlockAndUpdate(source.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.assertTrue(!be.getBlockState().getValue(SolarBlock.LIT) && main.isEmptyBlock(source.west(12)),"Redstone shutdown");
        var otherUser=FakePlayerFactory.get(main,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"Other"));
        var unrelated=source.north(3);
        main.setBlockAndUpdate(unrelated,Blocks.REDSTONE_BLOCK.defaultBlockState());
        for (var who:java.util.List.of(visitor,otherUser)) {
            var input=who==visitor?source.west():unrelated;
            var hit=new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(input),Direction.UP,input,false);
            ScorchedHooks.operate(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(
                who,InteractionHand.MAIN_HAND,input,hit));
        }
        h.assertTrue(source.west().equals(SolarBlock.input(main,source,Blocks.REDSTONE_BLOCK,null)),"Lost signal input");
        h.assertTrue(visitor.getUUID().equals(RelicEvents.operator(main,source.west())),"Second switch stole operator");
        h.assertTrue(otherUser.getUUID().equals(RelicEvents.operator(main,unrelated)),"Wrong second operator");
        main.removeBlock(unrelated,false);
        var second=source.north(8);
        main.setBlockAndUpdate(second,Relics.SUN.get().defaultBlockState());
        var secondBe=(SolarDevice)main.getBlockEntity(second);
        secondBe.tick(main,secondBe.getBlockState());
        h.assertTrue(main.getBlockState(second.east(4)).is(Relics.LIGHT.get()),"Second source");
        main.removeBlock(second,false);
        h.assertTrue(main.isEmptyBlock(second.east(4)),"Orphan auxiliary light");
        main.removeBlock(source,false);
        main.removeBlock(source.east(2),false);
        main.removeBlock(source.west(),false);
        System.out.println("Relic routes passed, tower "+sun+" mirror "+mirror);
        h.succeed();
    }
}
