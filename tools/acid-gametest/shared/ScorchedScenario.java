package dev.riftgun.acid;

import static dev.riftgun.RiftGun.SUNBURN;

import dev.riftgun.scorched.ScorchedWorld;
import dev.riftgun.scorched.ecology.BerryDrips;
import dev.riftgun.scorched.worldgen.settlement.ChamberPiece;
import dev.riftgun.scorched.worldgen.settlement.Network;
import dev.riftgun.scorched.worldgen.settlement.SettlementStructure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import dev.riftgun.scorched.fluid.GlowJuice;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.riftgun.scorched.Sunlight;
import java.util.HashMap;
import java.util.Objects;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

final class ScorchedScenario {
    private static final class Sharing extends net.minecraft.world.entity.ai.behavior.TradeWithVillager {
        void verify(ServerLevel level) {
            var giver = dev.riftgun.scorched.Residents.create(level,false);
            var other = dev.riftgun.scorched.Residents.create(level,false);
            giver.setPos(0.5,130,0.5);
            other.setPos(1.5,130,0.5);
            giver.getInventory().addItem(new ItemStack(Items.GLOW_BERRIES,64));
            giver.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.INTERACTION_TARGET,other);
            giver.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
                AcidTest.visibleTarget(level,giver,other));
            check(checkExtraStartConditions(level,giver),"Villager cannot share with a local");
            start(level,giver,level.getGameTime());
            tick(level,giver,level.getGameTime());
            check(giver.getInventory().countItem(Items.GLOW_BERRIES)==32,"Local berries not shared");
        }
    }

    static void run(GameTestHelper helper, Function<ServerLevel, LivingEntity> cowFactory) {
        var level = Objects.requireNonNull(helper.getLevel().getServer().getLevel(ScorchedWorld.KEY));
        checkPreview(level);
        dev.riftgun.adventure.structure.EditorChecks.run();
        var root = level.getServer().getCommands().getDispatcher().getRoot().getChild("riftgun");
        var debug = root.getChild("debug");
        for (String action : java.util.List.of("spawn", "export", "bounds", "expand", "loot", "marker"))
            check(debug.getChild(action) != null, "Missing editor command " + action);
        var landing = new BlockPos(0,81,0);
        level.getChunk(0,0);
        // Sample both sides of chunk boundaries across the graded dunes.
        for (int cx = 1; cx <= 12; cx++) {
            var chunk = level.getChunk(cx, 1);
            for (int x = cx * 16; x < cx * 16 + 16; x++) for (int z = 16; z < 32; z++) {
                var top = new BlockPos(x, chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
                var state = chunk.getBlockState(top);
                if (state.is(Blocks.DEAD_BUSH)) check(state.canSurvive(level, top), "Floating bush at " + top);
            }
        }
        check(level.getBiome(landing).unwrapKey().orElseThrow().toString().contains("riftgun:scorched_desert"),"Origin biome");
        check(landing.equals(dev.riftgun.adventure.AdventureLanding.inspectShade(level,0,0)),"Sheltered outpost floor");
        check(!Sunlight.exposed(level,.5,82.62,.5),"Sheltered entry");
        var supplies=new BlockPos(-4,81,-6);
        check(level.getBlockEntity(supplies) instanceof net.minecraft.world.RandomizableContainer cabinet
            && cabinet.getLootTable()!=null,"Outpost supplies");
        var pos = terrain(level);
        long cityStart=System.nanoTime();
        chamber(level);
        declining(level);
        long cityEnd=System.nanoTime();
        reservoir(level);
        System.out.println("Scorched timings city="+(cityEnd-cityStart)/1000000+"ms reservoir="+(System.nanoTime()-cityEnd)/1000000+"ms");
        passage(level);
        new Sharing().verify(level);
        var local = dev.riftgun.scorched.Residents.create(level,false);
        local.getInventory().addItem(new ItemStack(Items.GLOW_BERRIES,11));
        check(!local.canBreed(),"11 berries insufficient");
        local.getInventory().addItem(new ItemStack(Items.GLOW_BERRIES));
        check(local.canBreed(),"12 berries required");
        var child = local.getBreedOffspring(level,dev.riftgun.scorched.Residents.create(level,false));
        check(dev.riftgun.scorched.Residents.local(child),"Local child");
        local.eatAndDigestFood();
        check(!local.canBreed() && local.getInventory().countItem(Items.GLOW_BERRIES)==0,"Single meal");
        var head=dev.riftgun.scorched.CityContent.BED.get().defaultBlockState()
            .setValue(net.minecraft.world.level.block.BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.HEAD);
        check(net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(head).orElseThrow()
            .is(net.minecraft.world.entity.ai.village.poi.PoiTypes.HOME),"Stone bed HOME");
        var table=pos.above(7);
        var farm=dev.riftgun.scorched.CityContent.FARM.get().defaultBlockState();
        level.setBlock(table,farm,2);
        level.setBlock(table.above(2),Blocks.STONE.defaultBlockState(),2);
        for (int i=0;i<3;i++) {
            level.setBlock(table.above(),Blocks.CAVE_VINES.defaultBlockState(),2);
            farm.randomTick(level,table,level.getRandom());
            check(net.minecraft.world.level.block.CaveVines.hasGlowBerries(level.getBlockState(table.above())),"Crop cycle");
        }
        for (int i=0;i<3;i++) level.setBlock(table.above(i),Blocks.AIR.defaultBlockState(),2);
        var roof = pos.above(12);
        var player = AcidTest.survivalPlayer(level);
        player.setPos(pos.getCenter().x, pos.getY(), pos.getCenter().z);
        player.setHealth(20);
        var cow = cowFactory.apply(level);
        cow.setPos(player.getX(), player.getY(), player.getZ());
        float initial = cow.getHealth();
        for (int i = 1; i <= 80; i++) {
            player.baseTick();
            if (i <= 20) cow.baseTick();
            check(player.hasEffect(SUNBURN) && !player.isOnFire(), "Sunburn visual only");
            check(player.getHealth() == (i < 80 ? 20 : 19), "Player HP " + player.getHealth() + " tick " + i);
            check(cow.getHealth() == (i < 20 ? initial : initial - 2), "Cow HP " + cow.getHealth() + " tick " + i);
        }
        for (var cover : new net.minecraft.world.level.block.Block[]{Blocks.STONE, Blocks.OAK_LEAVES,
                Blocks.OAK_SLAB, Blocks.OAK_STAIRS, Blocks.TINTED_GLASS}) {
            level.setBlockAndUpdate(roof, cover.defaultBlockState());
            player.baseTick();
            check(!player.hasEffect(SUNBURN), "No shade from " + cover);
            level.setBlockAndUpdate(roof, Blocks.GLASS.defaultBlockState());
            player.baseTick();
            check(player.hasEffect(SUNBURN), "Glass blocked sunlight");
        }
        long before = ScorchedWorld.time(level);
        try {
            for (long time : new long[]{6000, 18000, 24000+18000, 4*24000+18000}) {
                AcidTest.setSolarTime(level,time);
                check(AcidTest.monstersBurn(level,pos)==(time==6000 || time==18000),
                    "Undead daylight gate at " + time);
            }
            player.baseTick();
            check(!player.hasEffect(SUNBURN), "Total eclipse must clear sunburn");
            level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
            Sunlight.flush(level, Long.MAX_VALUE);
            check(level.isEmptyBlock(pos), "Water survived eclipse");
            AcidTest.setSolarTime(level, 4 * 24000L + 22330);
            player.baseTick();
            check(player.hasEffect(SUNBURN), "Sunrise failed to resume sunburn");
        } finally {
            AcidTest.setSolarTime(level, before);
        }
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
        player.baseTick();
        check(!player.hasEffect(SUNBURN), "Resistance");
        player.removeEffect(MobEffects.FIRE_RESISTANCE);
        cow.igniteForTicks(60);
        level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
        cow.baseTick();
        check(cow.isOnFire() && !cow.hasEffect(SUNBURN), "Natural fire lost");

        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.WATER.defaultBlockState());
        Sunlight.flush(level, Long.MAX_VALUE);
        check(level.getFluidState(pos).isSource(), "Sheltered water lost");
        // Match a reloaded, stationary source with no remembered outlet or scheduled tick.
        level.getFluidTicks().clearArea(net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(pos,pos.above()));
        level.setBlockAndUpdate(roof.east(), Blocks.STONE.defaultBlockState());
        Sunlight.flush(level, Long.MAX_VALUE);
        check(level.getFluidTicks().hasScheduledTick(pos, net.minecraft.world.level.material.Fluids.WATER),
            "New shade failed to wake a stationary water source");
        level.setBlockAndUpdate(roof.east(), Blocks.AIR.defaultBlockState());
        dev.riftgun.scorched.relic.RelicChecks.ignition(level,pos,AcidTest.zombie(level),false);
        level.setBlockAndUpdate(roof, Blocks.GLASS.defaultBlockState());
        Sunlight.flush(level, Long.MAX_VALUE);
        check(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above()), "Exposed water");
        level.setBlockAndUpdate(pos, Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        Sunlight.flush(level, Long.MAX_VALUE);
        check(level.getBlockState(pos).is(Blocks.OAK_SLAB) && level.getFluidState(pos).isEmpty(), "Waterlogging");
        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 3));
        Sunlight.flush(level, Long.MAX_VALUE);
        check(level.isEmptyBlock(pos), "Flowing water");
        level.setBlockAndUpdate(pos, GlowJuice.BLOCK.get().defaultBlockState());
        Sunlight.flush(level, Long.MAX_VALUE);
        check(level.getFluidState(pos).isSource() && level.getFluidState(pos).is(GlowJuice.SOURCE.get())
            && GlowJuice.SOURCE.get().getBucket() == GlowJuice.BUCKET.get(), "Juice source or bucket");
        dev.riftgun.scorched.relic.RelicChecks.ignition(level,pos,AcidTest.zombie(level),true);
        level.setBlockAndUpdate(pos.below(), Blocks.DIRT.defaultBlockState());
        for (var block : new net.minecraft.world.level.block.Block[]{Blocks.OAK_SAPLING,
                Blocks.AZALEA, Blocks.BAMBOO_SAPLING, Blocks.MANGROVE_PROPAGULE}) {
            var state = block.defaultBlockState();
            level.setBlockAndUpdate(pos, state);
            var meal = new ItemStack(Items.BONE_MEAL, 16);
            for (int i = 0; i < 12; i++) {
                check(BoneMealItem.applyBonemeal(meal, level, pos, player), "Failed fertilizing " + block);
            }
            check(meal.getCount() == 4 && level.getBlockState(pos).equals(state), "Growth rule " + block);
        }
        level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.CAVE_VINES.defaultBlockState());
        BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), level, pos, null);
        check(level.getBlockState(pos).getValue(BlockStateProperties.BERRIES), "Berries did not ripen");
        level.setBlockAndUpdate(pos.below(3), GlowJuice.BLOCK.get().defaultBlockState());
        check(!BerryDrips.aboveJuice(level, pos), "Drip through soil");
        level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
        check(BerryDrips.aboveJuice(level, pos), "Missing juice drip");
        level.setBlockAndUpdate(pos.below(), Blocks.GLASS.defaultBlockState());
        check(!BerryDrips.aboveJuice(level, pos), "Drip through transparent bridge");
        level.setBlockAndUpdate(pos.below(), Blocks.WATER.defaultBlockState());
        check(!BerryDrips.aboveJuice(level, pos), "Drip above clear water");
        level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.CAVE_VINES.defaultBlockState());
        check(!BerryDrips.aboveJuice(level, pos), "Drip after picking fruit");
        System.out.println("Scorched exposure, immunity, shade, fire and evaporation passed");
    }

    private static ChamberPiece cityAt(ServerLevel level,Network.Point p) {
        var chunk=level.getChunkAt(new BlockPos(p.x(),0,p.z())).getPos();
        for(var start:level.structureManager().startsForStructure(chunk,s->s instanceof SettlementStructure))
            for(var part:start.getPieces()) if(part instanceof ChamberPiece city
                    && city.origin().getX()==p.x() && city.origin().getZ()==p.z()) return city;
        throw new IllegalStateException("No actual city at "+p);
    }

    private static void checkPreview(ServerLevel level) {
        var chunks = level.getChunkSource();
        var source = chunks.getGenerator().getBiomeSource();
        var full = chunks.randomState().sampler();
        var preview = dev.riftgun.scorched.OriginBiomes.previewSampler(source, full);
        check(preview.depth() != full.depth() && preview.temperature() != full.temperature()
            && preview.erosion() != full.erosion(), "Chart still samples irrelevant climate axes");
        for (int i = 0; i < 4096; i++) {
            int x = i < 128 ? i - 64 : i * 1979 % 300001 - 150000;
            int z = i < 128 ? 0 : i * 6917 % 300001 - 150000;
            check(source.getNoiseBiome(x, 0, z, full).equals(source.getNoiseBiome(x, 0, z, preview)),
                "Chart biome differs from world generation at " + x + "," + z);
        }
    }

    private static void passage(ServerLevel level) {
        int errors=0;
        var network=new Network(level.getSeed());
        for(var pair:new int[][]{{72,-936,264,-504},{2264,264,2632,312},{264,2184,696,2184}}) {
            var from=new Network.Point(pair[0],pair[1]);
            var to=new Network.Point(pair[2],pair[3]);
            var midpoint=new Network.Point((from.x()+to.x())/2,(from.z()+to.z())/2);
            var routes=network.routes(new Network.Point(midpoint.x()-500,midpoint.z()-500),1000);
            check(routes.stream().filter(r->r.from().equals(from) && r.to().equals(to)
                && r.condition()<=1).count()==3,"Missing planned link "+from);
            var first=cityAt(level,from);
            var last=cityAt(level,to);
            var a=first.plan().city;
            var b=last.plan().city;
            int y1=first.origin().getY()+a.deck, y2=last.origin().getY()+b.deck;
            boolean loop=to.x()-from.x()<270;
            int bend=loop ? to.x()+125 : (from.x()+to.x())/2;
            int x1=from.x()+a.ring,x2=to.x()+(loop?1:-1)*b.ring;
            var vertices=new int[][]{{x1,from.z()},{bend,from.z()},{bend,to.z()},{x2,to.z()}};
            int prev=y2,steps=0,failed=0;
            System.out.println("Link "+x1+" "+y1+" "+from.z()+" via "+bend+" to "+x2+" "+y2+" "+to.z());
            for(int i=3;i>0;i--) {
                int[] start=vertices[i],end=vertices[i-1];
                int dx=Integer.signum(end[0]-start[0]),dz=Integer.signum(end[1]-start[1]);
                int len=Math.abs(end[0]-start[0])+Math.abs(end[1]-start[1]);
                for(int j=0;j<=len;j++) {
                    int x=start[0]+dx*j,z=start[1]+dz*j;
                    boolean axis=Math.abs(from.z()-to.z())<270;
                    int run=Math.abs(axis?x-from.x():z-from.z());
                    int delta=Math.abs(axis?to.x()-from.x():to.z()-from.z());
                    int y=y1+(int)Math.round((y2-y1)*Math.clamp((run-110.0)/(delta-220),0,1));
                    var floor=new BlockPos(x,y,z);
                    level.getChunkAt(floor);
                    boolean passage=!(z==from.z() && Math.abs(x-x1)<=a.half
                        || z==to.z() && Math.abs(x-x2)<=b.half);
                    if((passage && !level.getBlockState(floor).is(Blocks.YELLOW_TERRACOTTA))
                            || Math.abs(y-prev)>1 || !level.getBlockState(floor).isSolid()
                            || !level.isEmptyBlock(floor.above()) || !level.isEmptyBlock(floor.above(2))) {
                        if(failed++<6) System.out.println("Break "+floor+" "+level.getBlockState(floor)+" "+level.getBlockState(floor.above())+" "+level.getBlockState(floor.above(2)));
                    }
                    prev=y;
                    steps++;
                }
            }
            for(int side:new int[]{-2,2}) {
                check(level.getBlockState(new BlockPos(x1+a.half+1,y1+2,from.z()+side)).is(Blocks.OCHRE_FROGLIGHT),"Left gate");
                check(level.getBlockState(new BlockPos(x2+(loop?1:-1)*(b.half+1),y2+2,to.z()+side)).is(Blocks.OCHRE_FROGLIGHT),"Right gate");
            }
            System.out.println("Passage steps="+steps+" breaks="+failed);
            errors+=failed;
        }
        check(errors==0,"Disconnected passages "+errors);
    }

    private static void reservoir(ServerLevel level) {
        var placement = new RandomSpreadStructurePlacement(192,64,RandomSpreadType.LINEAR,79135269);
        var t=placement.getPotentialStructureChunk(level.getSeed(),0,0);
        var center=new BlockPos(t.getMiddleBlockX(),0,t.getMiddleBlockZ());
        level.getChunkAt(center);
        var start=level.structureManager().startsForStructure(t,s->s instanceof dev.riftgun.scorched.worldgen.settlement.Excavation)
            .stream().flatMap(s->s.getPieces().stream()).filter(p->p.getBoundingBox().maxX()==center.getX()+28).findFirst().orElseThrow();
        var dig=(dev.riftgun.scorched.worldgen.settlement.DigPiece)start;
        var o=dig.origin();
        check(dig.protects(o.above()) && !dig.protects(o.above(22)) && !dig.protects(o.east(22)),"Reservoir volume");
        int sources=0;
        for(int x=-7;x<=7;x++) for(int z=-7;z<=7;z++) for(int y=-4;y<=0;y++) {
            var at=o.offset(x,y,z);
            level.getChunkAt(at);
            if (level.getFluidState(at).isSource()) {
                check(y==-3 && (level.getBlockState(at).is(Blocks.WATER) || x==0 && z==0 && net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(at).getBlock()).getPath().equals("star_mirror")),"Reservoir leak");
                sources++;
            }
        }
        check(sources>=4 && sources<=9 && level.getBlockState(o.below(4)).is(Blocks.STONE_BRICKS),"Remnant water "+sources);
        System.out.println("Water budget "+sources);
        for(var direction:net.minecraft.core.Direction.Plane.HORIZONTAL) {
            for(int i=0;i<6;i++) {
                var shell=o.relative(direction,22+i).above(3);
                check(level.getBlockState(shell).isSolid(),"Reservoir shell "+shell);
            }
        }
        for(int i=0;i<6;i++) check(level.getBlockState(o.above(20+i)).isSolid(),"Reservoir cap");
        System.out.println("Sealed reservoir "+o);
    }

    private static void quarters(ServerLevel level, ChamberPiece piece,
                                 dev.riftgun.scorched.worldgen.settlement.CityPlan.Shop shop, int floor) {
        int count=piece.plan().city.market.beds(shop);
        if(count==0) return;
        var origin=piece.origin();
        var passage=origin.offset(shop.x(shop.passage(),shop.depth()),floor+1,shop.z(shop.passage(),shop.depth()));
        level.getChunkAt(passage);
        check(level.isEmptyBlock(passage) && level.isEmptyBlock(passage.above()),"Blocked passage "+passage);
        for(int i=0;i<count;i++) {
            int u=i==0 ? -1 : 1;
            for(int v=shop.depth()+2;v<=shop.depth()+3;v++) {
                var at=origin.offset(shop.x(u,v),floor+1,shop.z(u,v));
                level.getChunkAt(at);
                check(level.getBlockState(at).is(dev.riftgun.scorched.CityContent.BED.get()) && piece.protects(at),
                    "Missing residential bed "+at);
            }
        }
    }

    private static void sideShops(ServerLevel level,ChamberPiece piece) {
        var city=piece.plan().city;
        var origin=piece.origin();
        int checked=0;
        for(var shop:city.shops) {
            var ground=shop.groundProfile(piece.plan());
            int floor=ground[ground.length-1];
            quarters(level,piece,shop,floor);
            if(!city.declining && shop.use()==dev.riftgun.scorched.worldgen.settlement.CityPlan.Use.FARM) {
                var press=origin.offset(shop.x(0,shop.depth()/2),floor+1,shop.z(0,shop.depth()/2));
                level.getChunkAt(press);
                check(level.getBlockState(press).is(dev.riftgun.scorched.CityContent.PRESS.get()),"Missing press "+press);
                int vines=0;
                for(int u=-shop.half();u<=shop.half();u++) for(int v=0;v<shop.depth();v++) {
                    var at=origin.offset(shop.x(u,v),floor+1,shop.z(u,v));
                    level.getChunkAt(at);
                    if(!level.getBlockState(at).is(dev.riftgun.scorched.CityContent.FARM.get())) continue;
                    var vine=level.getBlockState(at.above());
                    check(vine.is(Blocks.CAVE_VINES) && vine.getValue(BlockStateProperties.BERRIES)
                        && vine.canSurvive(level,at.above()),"Unusable berry table "+at);
                    vines++;
                }
                check(vines>=4 && vines<=6,"Berry tables "+vines);
            }
            for(var stall:city.stalls) if(stall.onLane(shop)) {
                quarters(level,piece,stall,ground[Math.abs(stall.z())]);
                var entry=origin.offset(stall.x(),ground[Math.abs(stall.z())]+1,stall.z());
                level.getChunkAt(entry);
                check(piece.protects(entry) && level.isEmptyBlock(entry) && level.isEmptyBlock(entry.above()),
                    "Blocked stall "+entry);
                var landing=entry.offset(-stall.dx(),0,0);
                check(!level.isEmptyBlock(landing.below()) && level.isEmptyBlock(landing)
                    && level.isEmptyBlock(landing.above()),"Blocked landing "+landing);
                checked++;
            }
        }
        check(checked==city.stalls.size(),"Detached shop");
        System.out.println("Checked side stalls="+checked);
    }

    private static void declining(ServerLevel level) {
        var placement=new RandomSpreadStructurePlacement(Network.CITY_SPACING,Network.CITY_SEPARATION,
            RandomSpreadType.LINEAR,Network.CITY_SALT);
        for(int i=0;i<64;i++) {
            var target=placement.getPotentialStructureChunk(level.getSeed(),i*Network.CITY_SPACING,0);
            level.getChunkAt(new BlockPos(target.getMiddleBlockX(),0,target.getMiddleBlockZ()));
            var starts=level.structureManager().startsForStructure(target,s->s instanceof SettlementStructure);
            if(starts.isEmpty()) continue;
            var piece=(ChamberPiece)starts.getFirst().getPieces().getFirst();
            var city=piece.plan().city;
            if(!city.declining) continue;
            var o=piece.origin();
            int pool=piece.plan().pool, drop=pool>=5 ? 2 : 1;
            check(level.getFluidState(o).isEmpty() && level.getFluidState(o.below(drop)).isSource(),"Declining pool");
            check(level.getFluidState(o.offset(0,-drop,pool-1)).isSource(),"Waterfall landing");
            check(level.getFluidState(o.offset(-pool-1,0,0)).isEmpty(),"Dry branch");
            check(level.getFluidState(o.offset(pool+1,-drop,0)).isSource(),"Live branch");
            sideShops(level,piece);
            int beds=0;
            for(var a:city.plots) {
                if(a.index()>=city.homes) break;
                for(int u:new int[]{-1,1}) {
                    var bed=o.offset(a.x(u,5),city.roadHeight(a.z())+1,a.z(u,5));
                    level.getChunkAt(bed);
                    boolean furnished=level.getBlockState(bed).is(dev.riftgun.scorched.CityContent.BED.get());
                    check(furnished==(a.index()<city.livedIn),"Vacancy mismatch "+bed);
                    if(furnished) beds++;
                }
            }
            check(beds>=city.people,"Insufficient beds");
            System.out.println("Declining city "+o+" beds="+beds+" people="+city.people);
            return;
        }
        throw new IllegalStateException("No declining city");
    }

    private static void chamber(ServerLevel level) {
        var placement = new RandomSpreadStructurePlacement(Network.CITY_SPACING, Network.CITY_SEPARATION, RandomSpreadType.LINEAR, Network.CITY_SALT);
        for (int i = 0; i < 32; i++) {
            var target = placement.getPotentialStructureChunk(level.getSeed(), i * Network.CITY_SPACING, 0);
            level.getChunkAt(new BlockPos(target.getMiddleBlockX(), 0, target.getMiddleBlockZ()));
            var starts = level.structureManager().startsForStructure(target, s -> s instanceof SettlementStructure);
            if (starts.isEmpty()) continue;
            var piece = (ChamberPiece) starts.getFirst().getPieces().getFirst();
            if (piece.plan().state!=dev.riftgun.scorched.worldgen.settlement.ChamberPlan.State.THRIVING
                    || piece.plan().city.layout==dev.riftgun.scorched.worldgen.settlement.CityPlan.Layout.TERRACES
                    || piece.plan().city.layout==dev.riftgun.scorched.worldgen.settlement.CityPlan.Layout.PILLARS
                    || piece.plan().pool>7) continue;
            var origin = piece.origin();
            var city=piece.plan().city;
            check(piece.plan().seed==new dev.riftgun.scorched.worldgen.settlement.Network(level.getSeed()).layout(
                new dev.riftgun.scorched.worldgen.settlement.Network.Point(origin.getX(),origin.getZ())),"Network seed mismatch");
            System.out.println("City "+piece.plan().size+" "+piece.plan().state+" homes="+city.homes+" people="+city.people);
            sideShops(level,piece);
            check(!city.shops.isEmpty(),"Expected side terraces in test city");
            for(var shop:city.shops) {
                int[] ground=shop.groundProfile(piece.plan());
                int last=0;
                for(int b=2;b<Math.abs(shop.z());b++) {
                    int h=ground[b];
                    var step=origin.offset(shop.x(),h,shop.dz()*b);
                    level.getChunkAt(step);
                    check(!level.isEmptyBlock(step) && level.isEmptyBlock(step.above())
                        && level.isEmptyBlock(step.above(2)),"Blocked terrace approach "+step);
                    check(level.getBlockState(step).is(Blocks.STONE_BRICK_STAIRS)==(h>last),"Unexpected path slope "+step);
                    last=h;
                }
                var door=origin.offset(shop.x(),last+1,shop.z());
                level.getChunkAt(door);
                check(piece.protects(door) && level.isEmptyBlock(door) && level.isEmptyBlock(door.above()),"Pool shop entrance "+door);
                var counter=door.offset(shop.dx()*shop.depth()/2,0,shop.dz()*shop.depth()/2);
                level.getChunkAt(counter);
                if(shop.use()==dev.riftgun.scorched.worldgen.settlement.CityPlan.Use.MINE) {
                    var sorter=city.market.beds(shop)>0 ? counter.offset(-shop.half()*shop.dz(),0,0) : counter;
                    check(level.getBlockState(sorter).is(dev.riftgun.scorched.CityContent.SORTER.get()),"Pool sorter "+sorter);
                }
            }
            check(!piece.protects(origin.below(7)) && piece.protects(origin.above())==city.occupied,"Protection volume");
            if(city.occupied) {
                var a=city.plots.getFirst();
                var bed=origin.offset(a.x(-1,5),city.roadHeight(a.z())+1,a.z(-1,5));
                level.getChunkAt(bed);
                var state=level.getBlockState(bed);
                check(state.is(dev.riftgun.scorched.CityContent.BED.get()) && level.getBlockEntity(bed)!=null,"Missing bed "+bed);
                var click=new net.minecraft.world.phys.BlockHitResult(bed.getCenter(),net.minecraft.core.Direction.UP,bed,false);
                for (int k=0;k<2;k++) {
                    var visitor=AcidTest.survivalPlayer(level);
                    visitor.setPos(bed.getCenter().x,bed.getY(),bed.getCenter().z);
                    state.useWithoutItem(level,visitor,click);
                    check(!visitor.isSleeping() && level.getBlockState(bed).equals(state),"Hot bed changed");
                }
                var sleeper=dev.riftgun.scorched.Residents.create(level,false);
                sleeper.startSleeping(bed);
                check(sleeper.isSleeping() && level.getBlockState(bed).getValue(net.minecraft.world.level.block.BedBlock.OCCUPIED),"Villager sleep");
                sleeper.stopSleeping();
                for (var site:city.plots) {
                    for(int v=-2;v<=1;v++) {
                        var door=origin.offset(site.x(0,v),city.roadHeight(site.z())+1,site.z(0,v));
                        check(level.isEmptyBlock(door) && level.isEmptyBlock(door.above()),"Blocked approach "+door);
                        check(!level.isEmptyBlock(door.below()),"Missing approach "+door);
                    }
                }
                var farm=city.plots.get(city.homes);
                var site=origin.offset(farm.x(2,2),city.roadHeight(farm.z())+1,farm.z(2,2));
                check(level.getBlockState(site).is(dev.riftgun.scorched.CityContent.FARM.get()),"Farm plot");
                check(net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(level.getBlockState(site))
                    .isPresent()==AcidTest.CROP_IS_JOB,"Crop table POI mismatch");
                var press=origin.offset(farm.x(-1,1),city.roadHeight(farm.z())+1,farm.z(-1,1));
                check(level.getBlockState(press).is(dev.riftgun.scorched.CityContent.PRESS.get()),"Missing press");
                AcidTest.checkOffices(level,piece,origin);
                var gate=origin.offset(0,city.deck+1,-city.ring-4);
                check(level.getBlockState(gate).is(Blocks.IRON_DOOR),"Gate lost");
                check(level.getBlockState(gate.above()).is(Blocks.IRON_DOOR)
                    && level.getBlockState(gate.below()).isSolid()
                    && level.getBlockState(gate).canSurvive(level,gate),"Unsupported gate");
                for(var button:java.util.List.of(gate.south().east().above(),gate.north().east().above()))
                    check(level.getBlockState(button).canSurvive(level,button),"Unsupported button "+button);
                check(level.getBlockState(gate.north(2).above(6)).isSolid(),"Missing spiral core");
                check(level.getBlockState(gate.north().east()).is(Blocks.STONE_BRICK_STAIRS),"Missing first step");
                int inner=city.ring-city.half;
                for(int z=-city.ring;z<=city.ring;z++) {
                    var road=origin.offset(city.ring,city.roadHeight(z)+1,z);
                    level.getChunkAt(road);
                    int brightness=level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK,road);
                    check(brightness>=10,"Dark street "+road+" light="+brightness+" floor="+level.getBlockState(road.below()));
                }
                for(int z=city.half+2;z<=inner;z++) {
                    var rail=origin.offset(inner,city.roadHeight(z)+1,z);
                    var wall=level.getBlockState(rail);
                    check(wall.is(Blocks.STONE_BRICK_WALL),"Railing missing "+rail);
                    if(z<inner) check(wall.getValue(BlockStateProperties.SOUTH_WALL)
                        !=net.minecraft.world.level.block.state.properties.WallSide.NONE,"South rail gap "+rail);
                    if(z>city.half+2) check(wall.getValue(BlockStateProperties.NORTH_WALL)
                        !=net.minecraft.world.level.block.state.properties.WallSide.NONE,"North rail gap "+rail);
                }
                check(level.getBlockState(gate.south().east().above()).is(Blocks.STONE_BUTTON),"Cannot enter");
                check(level.getBlockState(gate.north().east().above()).is(Blocks.STONE_BUTTON),"Cannot leave");
            }
            var context = net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext.fromLevel(level);
            var saved = piece.createTag(context);
            var restored = (ChamberPiece) piece.getType().load(context, saved);
            check(origin.equals(restored.origin()) && saved.equals(restored.createTag(context)), "Layout save round trip");
            int vines = 0, fruit = 0, falls = 0;
            for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
                for (int y = 1; y <= piece.getBoundingBox().maxY() - origin.getY(); y++) {
                    var block = level.getBlockState(origin.offset(dx, y, dz));
                    if (block.is(Blocks.CAVE_VINES)) vines++;
                    if (net.minecraft.world.level.block.CaveVines.hasGlowBerries(block)) fruit++;
                    if (block.is(GlowJuice.BLOCK.get()) && !block.getFluidState().isSource()) falls++;
                }
            }
            System.out.println("Chamber sample vines=" + vines + " fruit=" + fruit + " falls=" + falls);
            check(vines > 0, "Bare ceiling at " + origin);
            check(falls > 0, "Missing waterfall in seed 0 fixture");
            check(level.getBlockState(origin).is(GlowJuice.BLOCK.get()), "Missing pool");
            check(fruit > 0, "No glowing berries at " + origin);
            check(level.getFluidState(origin).isSource(), "Missing central source");
            for (int offset : new int[]{-10, -9, 7, 8, 9}) {
                var sample = origin.offset(offset, 0, 0);
                level.getChunkAt(sample);
                check(level.isEmptyBlock(sample.above(2)) || level.getBlockState(sample.above(2)).is(Blocks.CAVE_VINES)
                    || level.getBlockState(sample.above(2)).is(Blocks.CAVE_VINES_PLANT), "Disconnected chamber " + sample);
                check(level.getBlockState(new BlockPos(sample.getX(), -64, sample.getZ())).is(Blocks.BEDROCK), "Bedrock");
            }
            System.out.println("Scorched chamber crossed chunks at " + origin);
            return;
        }
        throw new IllegalStateException("No generated chamber in 32 candidate regions");
    }

    private static BlockPos terrain(ServerLevel level) {
        var source = level.getChunkSource();
        var biomes = source.getGenerator().getBiomeSource();
        var sampler = source.randomState().sampler();
        var columns = new HashMap<String, BlockPos>();
        var counts = new HashMap<String, Integer>();
        var random = new Random(234);
        for (int i = 0; i < 20000; i++) {
            int x = random.nextInt(64000) - 32000, z = random.nextInt(64000) - 32000;
            String key = biomes.getNoiseBiome(x >> 2, 16, z >> 2, sampler).unwrapKey().orElseThrow().toString();
            counts.merge(key, 1, Integer::sum);
            columns.putIfAbsent(key, new BlockPos(x, 0, z));
        }
        System.out.println("Scorched coverage " + counts);
        check(counts.size() == 6, "Missing biomes " + counts);
        BlockPos sample = null;
        for (var entry : columns.entrySet()) {
            var pos = entry.getValue();
            var chunk = level.getChunkAt(pos);
            var starts = level.structureManager().startsForStructure(chunk.getPos(), s -> s instanceof SettlementStructure);
            var top = new HashMap<String, Integer>();
            for (int i = 0; i < 256; i++) {
                int x = chunk.getPos().getMinBlockX() + (i & 15);
                int z = chunk.getPos().getMinBlockZ() + (i >> 4);
                int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                var cursor = new BlockPos.MutableBlockPos(x, y, z);
                var state = chunk.getBlockState(cursor);
                top.merge(state.getBlock().toString(), 1, Integer::sum);
                if (state.is(Blocks.DEAD_BUSH)) {
                    check(state.canSurvive(level, cursor), "Unsupported bush at " + cursor);
                    state = chunk.getBlockState(cursor.setY(--y));
                }
                check(!Sunlight.water(state) && !state.is(BlockTags.BASE_STONE_OVERWORLD)
                        && !state.is(Blocks.GRAVEL) && !state.is(Blocks.CLAY),
                    "Exposed " + state + " at " + x + "," + y + "," + z);
                for (int below = y - 1; below > -64; below--) {
                    var stateBelow = chunk.getBlockState(cursor.setY(below));
                    check(!Sunlight.water(stateBelow), "Aquifer at " + cursor);
                    if (stateBelow.isAir() && starts.stream().noneMatch(s -> s.getBoundingBox().isInside(cursor))) {
                        throw new IllegalStateException("Underground air at " + cursor + " surface " + y);
                    }
                }
                check(chunk.getBlockState(new BlockPos(x, -64, z)).is(Blocks.BEDROCK), "Missing bedrock");
            }
            System.out.println("Scorched surface " + entry.getKey() + " " + pos + " " + top);
            if (entry.getKey().contains("scorched_desert")) sample = pos.above(260);
        }
        return Objects.requireNonNull(sample);
    }

    static void check(boolean ok, String message) {
        if (!ok) throw new IllegalStateException(message);
    }
}
