package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.adventure.structure.ScorchedLibrary;
import dev.riftgun.scorched.CityContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Shared fixtures for the inspection world and the headless server suite. */
public final class PlotChecks {
    private PlotChecks() {}

    public static void plot(ServerLevel level, BlockPos center, CityPlan.Use use, Direction front, int mode, long seed) {
        int dx=-front.getStepX(),dz=-front.getStepZ();
        var plan=new ChamberPlan(seed,ChamberPlan.Size.MEDIUM,
            mode==2 ? ChamberPlan.State.DEAD : ChamberPlan.State.THRIVING,CityPlan.Layout.RING);
        var origin=center.below(plan.city.deck);
        var site=new CityPlan.Plot(-3*dx,-3*dz,dx,dz,use,plan.city.homes+2);
        var quota=new CabinetPlan(mode==1 ? List.of(site):List.of(),mode==2 ? List.of(site):List.of());
        // Opposite processing orders, with the footprint split along both axes.
        for(int n=0;n<4;n++) {
            int i=seed%2==0 ? n : 3-n;
            var min=center.offset((i&1)==0?-3:0,-10,(i&2)==0?-3:0);
            var max=center.offset((i&1)==0?-1:3,10,(i&2)==0?-1:3);
            new StoneCity(level,BoundingBox.fromCorners(min,max),origin,plan).plot(site,quota);
        }
        int cabinets=0,copper=0,spawners=0,furnaces=0;
        for(var pos:BlockPos.betweenClosed(center.offset(-2,1,-2),center.offset(2,1,2))) {
            var state=level.getBlockState(pos);
            if (state.is(Blocks.BLAST_FURNACE)) {
                furnaces++;
                if (state.getValue(BlockStateProperties.HORIZONTAL_FACING)!=front) throw new AssertionError("Rotation "+front);
            }
            if (level.getBlockEntity(pos) instanceof BarrelBlockEntity b) {
                cabinets++;
                if (b.getLootTable()==null) throw new AssertionError("Empty marker "+pos);
                if (state.is(CityContent.COPPER_CABINET.get())) {
                    copper++;
                    if (!dev.riftgun.scorched.ScorchedTestApi.path(b.getLootTable()).endsWith(use==CityPlan.Use.WATER?"vault_water":"vault"))
                        throw new AssertionError("Incorrect vault "+use);
                }
            }
            if (state.is(Blocks.SPAWNER)) spawners++;
        }
        int expected=mode==0 ? 0 : use==CityPlan.Use.STORE ? (mode==2?5:6) : use==CityPlan.Use.MINE ? 2 : 1;
        if (cabinets!=expected || copper!=(mode==2?1:0) || spawners!=copper ||
            (mode!=2 && use==CityPlan.Use.FORGE && furnaces!=2))
            throw new AssertionError(use+" "+mode+" "+cabinets+"/"+copper+"/"+spawners+" facing "+front);
    }

    public static void tomb(ServerLevel level, BlockPos center, long seed) {
        for (var kind : DigKind.values()) {
            if (DigKind.saved(kind.savedId) != kind) throw new AssertionError("Duplicate dig ID " + kind);
        }
        for (int state=0; state<7; state++) {
            if (DigKind.route(state).savedId != 5+state) throw new AssertionError("Changed tunnel ID " + state);
        }
        var t=ScorchedLibrary.pick("crypt","default",seed).template();
        for(int side:new int[]{-1,1}) {
            var clip=BoundingBox.fromCorners(center.offset(side<0?-13:0,0,-13),center.offset(side<0?-1:13,7,13));
            ScorchedLibrary.applyDig(level,center,clip,t,seed,DigKind.CRYPT,13);
        }
        int total=0;
        for (int side:new int[]{-1,1}) {
            int count=0;
            for (int z=-12;z<=8;z+=4) {
                var pos=center.offset(side*4,0,z);
                boolean cabinet=level.getBlockEntity(pos) instanceof BarrelBlockEntity b && b.getLootTable()!=null;
                if (cabinet!=level.getBlockState(center.offset(side*3,0,z)).is(Blocks.SHROOMLIGHT))
                    throw new AssertionError("Orphan shroomlight");
                if (cabinet) count++;
            }
            if (count>1) throw new AssertionError("Duplicate side");
            total+=count;
        }
        if (total==0 || !(level.getBlockEntity(center.offset(0,1,-12)) instanceof BarrelBlockEntity b)
                || b.getLootTable()==null) throw new AssertionError("Missing grave rewards");
    }

    private static void market(ServerLevel level) {
        var plan=new ChamberPlan(21,ChamberPlan.Size.LARGE,ChamberPlan.State.THRIVING,CityPlan.Layout.RING);
        var origin=new BlockPos(48,210,160);
        var finishes=new CityFinishes();
        var shops=new java.util.ArrayList<>(plan.city.shops);
        shops.addAll(plan.city.stalls);
        int beds=0;
        for(var s:shops) {
            if (plan.city.market.beds(s)==0) continue;
            // Use solid ground and split directly between the two halves of the bed.
            int split=s.depth()+2;
            for(int v=0;v<=s.depth()+MarketPlan.DEPTH;v++) for(int u=-2;u<=2;u++)
                level.setBlock(origin.offset(s.x(u,v),1,s.z(u,v)),Blocks.STONE.defaultBlockState(),2);
            for(int i=0;i<2;i++) {
                int first=i==0?0:split+1, last=i==0?split:s.depth()+MarketPlan.DEPTH;
                var min=origin.offset(s.x(-2,first),-10,s.z(-2,first));
                var max=origin.offset(s.x(2,last),10,s.z(2,last));
                var city=new StoneCity(level,BoundingBox.fromCorners(min,max),origin,plan);
                city.finishes=finishes;
                new PoolMarket(city).buildShop(s,0);
            }
        }
        finishes.finish(level);
        for(var s:shops) {
            int count=plan.city.market.beds(s);
            if(count==0) continue;
            var entry=origin.offset(s.x(s.passage(),s.depth()),1,s.z(s.passage(),s.depth()));
            if(!level.isEmptyBlock(entry) || !level.isEmptyBlock(entry.above())) throw new AssertionError("Blocked "+entry);
            for(int i=0;i<count;i++) {
                int u=i==0?-1:1;
                var pos=origin.offset(s.x(u,s.depth()+2),1,s.z(u,s.depth()+2));
                var foot=level.getBlockState(pos);
                var head=level.getBlockState(pos.relative(PoolMarket.back(s)));
                if(!foot.is(CityContent.BED.get()) || !head.is(CityContent.BED.get()) ||
                        foot.getValue(BlockStateProperties.BED_PART)!=net.minecraft.world.level.block.state.properties.BedPart.FOOT ||
                        head.getValue(BlockStateProperties.BED_PART)!=net.minecraft.world.level.block.state.properties.BedPart.HEAD ||
                        foot.getValue(BlockStateProperties.HORIZONTAL_FACING)!=PoolMarket.back(s) ||
                        head.getValue(BlockStateProperties.HORIZONTAL_FACING)!=PoolMarket.back(s))
                    throw new AssertionError("Incomplete stone bed "+pos);
                beds++;
            }
            for(int v=0;v<=s.depth()+MarketPlan.DEPTH;v++) for(int u=-2;u<=2;u++) for(int h=1;h<=3;h++) {
                var at=origin.offset(s.x(u,v),h,s.z(u,v));
                var state=level.getBlockState(at);
                if(state.is(net.minecraft.tags.BlockTags.WOODEN_DOORS)) throw new AssertionError("Wooden door "+at);
                if(state.is(Blocks.IRON_BARS) && state!=net.minecraft.world.level.block.Block.updateFromNeighbourShapes(state,level,at))
                    throw new AssertionError("Disconnected iron bars "+at);
            }
        }
        if(beds!=10) throw new AssertionError("Ring beds "+beds);
    }

    public static void run(ServerLevel level) {
        market(level);
        int i=0;
        for (var direction:Direction.Plane.HORIZONTAL) for (int mode=0;mode<=2;mode++)
            for (var use:List.of(CityPlan.Use.STORE,CityPlan.Use.WATER,CityPlan.Use.MASON,CityPlan.Use.FORGE,CityPlan.Use.MINE)) {
                plot(level,new BlockPos(8*i%80,200,8*(i/10)),use,direction,mode,1000+i);
                i++;
            }
        for(int k=0;k<4;k++) tomb(level,new BlockPos(32*k,190,80),12345+k);
        System.out.println("Scorched rotation, split plots and burial checks passed");
    }
}
