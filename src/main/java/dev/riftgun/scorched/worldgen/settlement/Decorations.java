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
        if (abandoned && !variant.specific() && city.city.home(s.index())==CityPlan.Home.COLLAPSED) return null;
        var ruin=city.city.occupied || variant.specific()?null:new RuinDamage(city.p,s.x(),s.z(),w,6,false,vault);
        int height=switch (s.use()) {case FARM,MARKET,SHRINE -> 6; case HOUSE -> 4+s.index()%2; default -> 5;};
        return new Decorations(city,variant,new BlockPos(s.x(0,3),city.city.roadHeight(s.z()),s.z(0,3)),
            s.dx(),s.dz(),w,6,height,ruin,abandoned && !variant.specific());
    }

    static void shop(StoneCity owner,CityPlan.Shop s,int base,RuinDamage damage) {
        var variant=choose(owner,s.dx()==0?"shop":"stall",s.x(),s.z());
        if (variant==null) return;
        int height=s.half()==1 || s.use()==CityPlan.Use.MARKET || s.use()==CityPlan.Use.STORE ? 4 : 5;
        var center=new BlockPos(s.x(0,s.depth()/2),base,s.z(0,s.depth()/2));
        new Decorations(owner,variant,center,s.dx(),s.dz(),s.half(),s.depth(),height,
            variant.specific()?null:damage,false).apply(null);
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

    BlockPos apply(CityPlan.Plot site) {
        var t=variant.template();
        var origin=owner.origin.offset(center);
        BlockPos reward=null;
        for (int x=-half;x<=half;x++) for(int v=0;v<=depth;v++) {
            int z=depth/2-v;
            var at=origin.offset(new BlockPos(x,0,z).rotate(rotation));
            if (!owner.bounds.isInside(at)) continue;
            for (int h=0;h<t.size().getY();h++) if (accepts(x,h,z))
                owner.level.setBlock(at.above(h),Blocks.CAVE_AIR.defaultBlockState(),Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
        if (bare) return null;
        int people=0;
        for(var cell:t.cells()) {
            var d=cell.offset();
            if (!accepts(d.getX(),d.getY(),d.getZ())) continue;
            var local=center.offset(d.rotate(rotation));
            var at=owner.origin.offset(local);
            var state=cell.state();
            if (cell.data()!=null && !Nbt.getString(cell.data(),"LootTable").isEmpty()) {
                reward=local;
                // A placement marker does not grant an extra loot roll.
                cell=new BuildTemplate.Cell(d,state,null);
            }
            if (owner.bounds.isInside(at)) {
                if (!variant.specific() && !owner.city.occupied && state.is(Blocks.OCHRE_FROGLIGHT)) continue;
                ScorchedLibrary.placeCell(owner.level,at,rotation,cell,owner.p.seed);
            }
            if (site!=null && site.use()==CityPlan.Use.HOUSE && owner.city.occupied &&
                    state.is(CityContent.BED.get()) && state.getValue(BedBlock.PART)==BedPart.FOOT) {
                int person=site.index()+people++*owner.city.livedIn;
                if (person>=owner.city.people) continue;
                var foot=d.relative(state.getValue(BedBlock.FACING).getOpposite());
                if (!accepts(foot.getX(),foot.getY(),foot.getZ()) ||
                    t.cells().stream().anyMatch(b->b.offset().equals(foot)||b.offset().equals(foot.above()))) continue;
                var spawn=center.offset(foot.rotate(rotation));
                owner.spawn(spawn.getX(),spawn.getY(),spawn.getZ(),person%7==5?3:2);
            }
        }
        return reward;
    }
}
