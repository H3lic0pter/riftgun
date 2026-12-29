package dev.riftgun.scorched.worldgen.settlement;

import dev.riftgun.adventure.structure.BuildTemplate;
import dev.riftgun.adventure.structure.ScorchedLibrary;
import dev.riftgun.core.nbt.Nbt;
import dev.riftgun.scorched.CityContent;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BedPart;

/** Apply a local south-facing template inside one chunk, never reading neighbours. */
final class Decorations {
    private final StoneCity owner;
    private final ScorchedLibrary.Variant variant;
    private final BlockPos center;
    private final Rotation rotation;
    private final int half, depth, height;
    private final RuinDamage ruin;
    private final boolean bare;

    private Decorations(StoneCity owner,ScorchedLibrary.Variant variant,BlockPos center,int dx,int dz,
                        int half,int depth,int height,RuinDamage ruin,boolean bare) {
        this.owner=owner;
        this.variant=variant;
        this.center=center;
        rotation=dx>0 ? Rotation.CLOCKWISE_90 : dx<0 ? Rotation.COUNTERCLOCKWISE_90 :
            dz>0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
        this.half=half;
        this.depth=depth;
        this.height=height;
        this.ruin=ruin;
        this.bare=bare;
    }

    static Decorations plot(StoneCity city,CityPlan.Plot s,boolean vault) {
        boolean home=s.use()==CityPlan.Use.HOUSE;
        int w=home && s.index()%3==0 ? 2 : 3;
        var id=w==2?"narrow_house":s.use().name().toLowerCase(Locale.ROOT);
        var variant=choose(city,id,s.x(),s.z());
        if (variant==null) return null;
        boolean abandoned=city.city.declining && home && city.city.home(s.index())!=CityPlan.Home.LIVED_IN;

        var ruin=city.city.occupied || variant.specific()?null:new RuinDamage(city.p,s.x(),s.z(),w,6,false,vault);
        int height=switch (s.use()) {case FARM,MARKET,SHRINE -> 6; case HOUSE -> 4+s.index()%2; default -> 5;};
        return new Decorations(city,variant,new BlockPos(s.x(0,3),city.city.roadHeight(s.z()),s.z(0,3)),
            s.dx(),s.dz(),w,6,height,ruin,abandoned && !variant.specific());
    }

    static void shop(StoneCity owner,CityPlan.Shop s,int base,RuinDamage damage) {
        var variant=choose(owner,s.dx()==0?"shop":"stall",s.x(),s.z());
        if (variant==null) return;
        boolean end=s.dx()==0;
        var template=variant.template();
        boolean builtin=ScorchedLibrary.isStandard(end?"shop":"stall",template);
        if (builtin) {
            // Keep the generated trade and counter even on a narrow plot.
            if (s.half()==2 && owner.city.occupied && !(s.use()==CityPlan.Use.MASON && s.depth()==2)) for (int u:new int[]{-2,2}) {
                var pot=template.cells().stream().filter(cell->cell.offset().equals(new BlockPos(u,2,1)))
                    .map(cell->cell.state().getBlock()).findFirst().orElse(Blocks.FLOWER_POT);
                if (!owner.city.declining || s.use()==CityPlan.Use.MINE)
                    owner.put(s.x(u,1),base+2,s.z(u,1),pot);
            }
        } else {
            int height=s.half()==1 || s.use()==CityPlan.Use.MARKET || s.use()==CityPlan.Use.STORE ? 4 : 5;
            var center=new BlockPos(s.x(0,s.depth()/2),base,s.z(0,s.depth()/2));
            new Decorations(owner,variant,center,s.dx(),s.dz(),s.half(),s.depth(),height,
                variant.specific()?null:damage,false).apply(null);
        }
        if (owner.p.sample(s.x(),s.z(),936)>=(end ? .35 : .20)) return;
        var rotation=s.dx()>0 ? Rotation.CLOCKWISE_90 : s.dx()<0 ? Rotation.COUNTERCLOCKWISE_90 :
                s.dz()>0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
        for(var mark:template.cells()) {
            if (!marker(mark)) continue;
            var local=mark.offset().rotate(rotation);
            int x=s.x(0,s.depth()/2)+local.getX(), z=s.z(0,s.depth()/2)+local.getZ();
            int y=base+mark.offset().getY();
            var cabinet=mark.state().rotate(rotation);
            if (builtin && owner.city.market.beds(s)>0) {
                // The fruit shop uses the two rear side bays for its crops.
                int v=end && s.use()==CityPlan.Use.FARM ? 1 : s.depth()/2;
                x=s.x(s.half(),v);
                z=s.z(s.half(),v);
                cabinet=cabinet.setValue(BarrelBlock.FACING,PoolMarket.across(s).getOpposite());
            }
            if (!owner.bounds.isInside(owner.origin.offset(x,y,z))) continue;
            owner.put(x,y-1,z,Blocks.SMOOTH_STONE);
            owner.put(x,y,z,cabinet);
            Ruins.stock(owner.level,owner.origin.offset(x,y,z),(end?"shop/":"stall/")+industry(s.use()),owner.p.seed);
        }
    }

    private static ScorchedLibrary.Variant choose(StoneCity city,String id,int x,int z) {
        return ScorchedLibrary.pick(id,city.p.state.name().toLowerCase(Locale.ROOT),
            city.p.seed ^ x*341873128712L ^ z*132897987541L);
    }

    private boolean accepts(int x,int y,int z) {
        int v=depth/2-z;
        boolean edge=Math.abs(x)==half || v==0 || v==depth;
        if (Math.abs(x)>half || v<0 || v>depth || y<0) return false;
        if ((!variant.whole() || bare) && (edge || y==0 || y>=height)) return false;
        return ruin==null || ruin.column(-x,v)<0;
    }

    void apply(CityPlan.Plot site) {
        var t=variant.template();
        var origin=owner.origin.offset(center);
        if (bare) return;
        boolean unstaffed=site!=null && owner.city.declining && site.index()>=owner.city.homes+3;
        for (int x=-half;x<=half;x++) for(int v=0;v<=depth;v++) {
            int z=depth/2-v;
            var at=origin.offset(new BlockPos(x,0,z).rotate(rotation));
            if (!owner.bounds.isInside(at)) continue;
            for (int h=0;h<t.size().getY();h++) if (accepts(x,h,z))
                owner.level.setBlock(at.above(h),Blocks.CAVE_AIR.defaultBlockState(),Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }

        int people=0;
        for(var cell:t.cells()) {
            var d=cell.offset();
            if (!accepts(d.getX(),d.getY(),d.getZ())) continue;
            var local=center.offset(d.rotate(rotation));
            var at=owner.origin.offset(local);
            var state=cell.state();
            if (marker(cell)) continue;
            if (site!=null && !variant.specific()) {
                if (unstaffed && workstation(cell)) continue;
                if (state.is(CityContent.WATER_DESK.get()) && owner.p.state!=ChamberPlan.State.THRIVING) continue;
                if (!owner.city.occupied && state.is(CityContent.BED.get()) && owner.p.sample(site.x(),-d.getX(),24)<.6) continue;
                if (state.is(CityContent.PRESS.get()) && !owner.city.occupied &&
                        !(owner.p.state==ChamberPlan.State.DEAD && owner.p.sample(site.x(),site.z(),191)<.45)) continue;
                if (owner.p.state==ChamberPlan.State.DEAD && (state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT))) continue;
            }
            if (owner.bounds.isInside(at)) {
                if (!variant.specific() && !owner.city.occupied && state.is(Blocks.OCHRE_FROGLIGHT)) continue;
                ScorchedLibrary.placeCell(owner.level,at,rotation,cell,owner.p.seed);
                if (state.is(Blocks.IRON_BARS) || state.is(CityContent.BED.get()))
                    owner.track(at,state.rotate(rotation));
            }
            if (site!=null && site.use()==CityPlan.Use.HOUSE && owner.city.occupied &&
                    state.is(CityContent.BED.get()) && state.getValue(BedBlock.PART)==BedPart.FOOT) {
                int person=site.index()+people++*owner.city.livedIn;
                if (person>=owner.city.people || owner.city.market.moved(person)) continue;
                var foot=d.relative(state.getValue(BedBlock.FACING).getOpposite());
                if (!accepts(foot.getX(),foot.getY(),foot.getZ()) ||
                    t.cells().stream().anyMatch(b->b.offset().equals(foot)||b.offset().equals(foot.above()))) continue;
                var spawn=center.offset(foot.rotate(rotation));
                owner.spawn(spawn.getX(),spawn.getY(),spawn.getZ(),person%7==5?3:2);
            }
        }
        if (site!=null && owner.city.occupied && (site.use()==CityPlan.Use.MINE || site.use()==CityPlan.Use.FORGE)) {
            owner.put(site.x(0,5),center.getY(),site.z(0,5),Blocks.SMOOTH_STONE);
            owner.put(center.getX(),center.getY(),center.getZ(),Blocks.OCHRE_FROGLIGHT);
        }
        if (site!=null && site.use()==CityPlan.Use.STORE && owner.city.occupied &&
                (owner.city.declining || owner.p.size==ChamberPlan.Size.SMALL)) {
            // Workstations in compact towns must not compete with the six cabinet markers.
            for (int x:new int[]{-2,2}) {
                var at=center.offset(new BlockPos(x,1,-2).rotate(rotation));
                var block=x<0 ? Blocks.STONECUTTER : Blocks.BLAST_FURNACE;
                owner.put(at.getX(),at.getY(),at.getZ(),block.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,net.minecraft.core.Direction.SOUTH).rotate(rotation));
            }
        }
    }

    private static boolean marker(BuildTemplate.Cell c) {
        return c.state().is(CityContent.CABINET.get()) || c.data()!=null && !Nbt.getString(c.data(),"LootTable").isEmpty();
    }

    static String industry(CityPlan.Use use) {
        return switch (use) {
            case HOUSE -> "household";
            case MINE -> "mining";
            default -> use.name().toLowerCase(Locale.ROOT);
        };
    }

    private static boolean workstation(BuildTemplate.Cell c) {
        var state=c.state();
        if (state.is(CityContent.WATER_DESK.get())) return true;
        return state.is(Blocks.BLAST_FURNACE) || state.is(Blocks.STONECUTTER) || state.is(CityContent.SORTER.get());
    }

    // Choose from the entire template before clipping to this chunk. Never use
    // world reads to decide the winner, even if the other half is unloaded.
    void rewards(CityPlan.Plot site,CabinetPlan plan,boolean vault) {
        var cells=variant.template().cells();
        var marks=cells.stream().filter(Decorations::marker).toList();
        if (marks.isEmpty()) return;
        var rng=new java.util.Random(owner.p.seed ^ site.x()*341873128712L ^ site.z()*132897987541L);
        var primary=marks.get(rng.nextInt(marks.size()));
        BuildTemplate.Cell cage=null;
        if (vault) {
            var sockets=cells.stream().filter(Decorations::workstation).toList();
            if (site.use()==CityPlan.Use.STORE) {
                sockets=marks.stream().filter(c->c.offset().getX()*primary.offset().getX()<0).toList();
                if (sockets.isEmpty()) sockets=marks.stream().filter(c->c!=primary).toList();
            }
            if (!sockets.isEmpty()) cage=sockets.get(rng.nextInt(sockets.size()));
            var d=cage==null ? new BlockPos(primary.offset().getX()==1 ? -1 : 1,1,0) : cage.offset();
            var pos=center.offset(d.rotate(rotation));
            if (owner.bounds.isInside(owner.origin.offset(pos))) {
                owner.put(pos.getX(),pos.getY()-1,pos.getZ(),Blocks.SMOOTH_STONE);
                owner.cage(pos.getX(),pos.getY(),pos.getZ());
            }
        }
        String use=industry(site.use());
        for (var mark:marks) {
            if (mark==cage) continue;
            var pos=center.offset(mark.offset().rotate(rotation));
            var world=owner.origin.offset(pos);
            if (!owner.bounds.isInside(world)) continue;
            boolean copper=vault && mark==primary;
            String table=use;
            if (copper) table=site.use()==CityPlan.Use.WATER && site.equals(plan.vaults().getFirst()) ? "vault_water" : "vault";
            else if (mark!=primary && (site.use()==CityPlan.Use.MINE || site.use()==CityPlan.Use.STORE)) table+="_stock";
            else if (mark==primary && !owner.city.occupied) {
                String overlay=owner.p.state==ChamberPlan.State.DEAD ? "foundry" :
                    site.equals(plan.ordinary().getFirst()) ? "overgrown_cache" : "overgrown";
                table=overlay+"/"+use;
            }
            var state=CityContent.cabinet(copper).defaultBlockState();
            if (mark.state().hasProperty(BarrelBlock.FACING))
                state=state.setValue(BarrelBlock.FACING,mark.state().getValue(BarrelBlock.FACING));
            owner.put(pos.getX(),pos.getY()-1,pos.getZ(),Blocks.SMOOTH_STONE);
            owner.put(pos.getX(),pos.getY(),pos.getZ(),state.rotate(rotation));
            Ruins.stock(owner.level,world,table,owner.p.seed);
        }
    }

}
